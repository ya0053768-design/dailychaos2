package ru.dailychaos.events;

import ru.dailychaos.Ctx;
import ru.dailychaos.EventDef;
import ru.dailychaos.Pools;

import java.util.List;

/** Ивенты, которые чаще помогают, чем мешают, и "Чистый фарт". */
public final class EventsGood {
	private EventsGood() {
	}

	public static void register(List<EventDef> out) {
		out.add(EventDef.of("gods_gifts", "Божьи подачки",
						"С неба над тобой падает большое количество предметов.")
				.minutes(2)
				.every(20, c -> {
					for (int i = 0; i < c.n(3); i++) {
						String[] gift = Pools.pick(Pools.GIFTS);
						int count = 1 + Ctx.rnd(Integer.parseInt(gift[1]));
						c.sky(0, 8, 30, "summon minecraft:item ~ ~ ~ {Item:{id:\"minecraft:" + gift[0]
								+ "\",count:" + count + "}}");
					}
				}));

		out.add(EventDef.of("pure_luck", "Чистый фарт",
						"До рассвета дроп с блоков и мобов полностью случайный.")
				.untilDawn()
				.every(1, c -> {
					// Свежевыпавшие предметы (Age 0) заменяем на случайные; PickupDelay отличает дроп от брошенных игроком.
					for (int i = 0; i < 4; i++) {
						String sel = "@e[type=minecraft:item,tag=!chaos_rolled,nbt={Age:0s,PickupDelay:10s},limit=1]";
						c.run("execute as " + sel + " run data modify entity @s Item set value {id:\""
								+ Pools.randomItemId() + "\",count:1}");
						c.run("tag " + sel + " add chaos_rolled");
					}
					for (int i = 0; i < 4; i++) {
						String sel = "@e[type=minecraft:item,tag=!chaos_rolled,nbt={Age:1s,PickupDelay:9s},limit=1]";
						c.run("execute as " + sel + " run data modify entity @s Item set value {id:\""
								+ Pools.randomItemId() + "\",count:1}");
						c.run("tag " + sel + " add chaos_rolled");
					}
				}));

		out.add(EventDef.of("magnet", "Магнит",
						"Все предметы вокруг притягиваются к тебе.")
				.untilDawn()
				.every(5, c -> c.each("tp @e[type=minecraft:item,distance=..24] @s")));

		out.add(EventDef.of("gold_rush", "Золотая лихорадка",
						"В камне вокруг тебя появляется множество руд.")
				.minutes(10)
				.every(20, c -> {
					for (int i = 0; i < c.n(6); i++) {
						c.near(2, 12, -Ctx.rnd(6), "execute if block ~ ~ ~ #minecraft:base_stone_overworld run setblock ~ ~ ~ minecraft:"
								+ Pools.pick(Pools.ORES));
					}
				}));

		out.add(EventDef.of("harvest", "Жатва",
						"До рассвета дроп с блоков и мобов втрое больше.")
				.untilDawn()
				.every(1, c -> {
					String sel = "@e[type=minecraft:item,tag=!chaos_x3,nbt={Age:0s,PickupDelay:10s}]";
					c.run("execute as " + sel + " run execute store result entity @s Item.count int "
							+ (2 + c.intensity) + " run data get entity @s Item.count");
					c.run("tag " + sel + " add chaos_x3");
					String sel2 = "@e[type=minecraft:item,tag=!chaos_x3,nbt={Age:1s,PickupDelay:9s}]";
					c.run("execute as " + sel2 + " run execute store result entity @s Item.count int "
							+ (2 + c.intensity) + " run data get entity @s Item.count");
					c.run("tag " + sel2 + " add chaos_x3");
				}));

		out.add(EventDef.of("instant_mine", "Мгновенная добыча",
						"Все блоки ломаются почти мгновенно.")
				.untilDawn()
				.every(40, c -> c.run("effect give @a minecraft:haste 5 100 true"))
				.onEnd(c -> c.run("effect clear @a minecraft:haste")));
	}
}

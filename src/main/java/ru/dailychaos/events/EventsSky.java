package ru.dailychaos.events;

import ru.dailychaos.Ctx;
import ru.dailychaos.EventDef;
import ru.dailychaos.Mobs;

import java.util.List;

/** Погода, небо и падающие с него неприятности. */
public final class EventsSky {
	private EventsSky() {
	}

	private static final String FIREBALL = "summon minecraft:fireball ~ ~ ~ "
			+ "{Motion:[0.0d,-1.0d,0.0d],power:[0.0d,-0.1d,0.0d],ExplosionPower:1b}";
	private static final String METEOR = "summon minecraft:fireball ~ ~ ~ "
			+ "{Motion:[0.2d,-1.5d,0.1d],power:[0.0d,-0.15d,0.0d],ExplosionPower:4b}";

	public static void register(List<EventDef> out) {
		out.add(EventDef.of("tsunami", "Цунами",
						"Уровень моря поднимается на 1 блок каждые 10 секунд, а потом отступает. Забирайся повыше!")
				.minutes(16.5)
				.every(200, c -> {
					int step = c.t / 200;
					if (step <= 48) {
						int level = 63 + step;
						c.each("fill ~-48 " + level + " ~-48 ~48 " + level + " ~48 minecraft:water replace minecraft:air");
					} else {
						int level = Math.max(63, 63 + (97 - step));
						c.each("fill ~-48 " + level + " ~-48 ~48 " + level + " ~48 minecraft:air replace minecraft:water");
					}
				}));

		out.add(EventDef.of("fireball_rain", "Кажется, дождь собирается",
						"Начинается дождь из файерболов.")
				.minutes(3)
				.every(20, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.sky(3, 25, 30, FIREBALL);
					}
				}));

		out.add(EventDef.of("balloon", "Воздушный шарик?",
						"В небе появляются гасты.")
				.minutes(5)
				.onStart(c -> {
					for (int i = 0; i < c.n(4); i++) {
						c.sky(15, 40, 35, "summon minecraft:ghast ~ ~ ~ {Tags:[\"chaos_spawn\"]}");
					}
				})
				.every(400, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.sky(15, 40, 35, "summon minecraft:ghast ~ ~ ~ {Tags:[\"chaos_spawn\"]}");
					}
				})
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("thunderstorm", "Гроза",
						"Бушует гроза: молнии бьют вокруг тебя.")
				.minutes(5)
				.onStart(c -> c.run("weather thunder 6000"))
				.every(30, c -> {
					for (int i = 0; i < c.n(1); i++) {
						c.around(3, 25, "summon minecraft:lightning_bolt ~ ~ ~");
					}
				})
				.onEnd(c -> c.run("weather clear")));

		out.add(EventDef.of("meteors", "Метеориты",
						"Огромные метеориты падают с неба и взрываются, оставляя кратеры.")
				.minutes(3)
				.every(60, c -> {
					for (int i = 0; i < c.n(1); i++) {
						c.sky(10, 35, 45, METEOR);
					}
				}));

		out.add(EventDef.of("ice_age", "Ледниковый период",
						"Вода замерзает, а ты мёрзнешь. Грейся у костра или огня.")
				.minutes(5)
				.every(20, c -> c.each("fill ~-12 ~-4 ~-12 ~12 ~ ~12 minecraft:ice replace minecraft:water"))
				.every(80, c -> c.each("execute unless block ~ ~ ~ minecraft:fire"
						+ " unless block ~ ~-1 ~ minecraft:campfire unless block ~ ~-1 ~ minecraft:magma_block"
						+ " run damage @s " + c.n(1) + " minecraft:freeze")));

		out.add(EventDef.of("drought", "Засуха",
						"Вода вокруг тебя испаряется. Море превращается в пустыню.")
				.minutes(4)
				.every(60, c -> c.each("fill ~-20 ~-8 ~-20 ~20 ~3 ~20 minecraft:air replace minecraft:water")));

		out.add(EventDef.of("acid_rain", "Кислотный дождь",
						"Дождь наносит урон всем, над кем нет крыши.")
				.minutes(5)
				.onStart(c -> c.run("weather rain 6000"))
				.every(20, c -> c.each("execute positioned over motion_blocking"
						+ " if entity @s[distance=..1.5] run damage @s " + (2 * c.intensity) + " minecraft:magic"))
				.onEnd(c -> c.run("weather clear")));

		out.add(EventDef.of("sunstroke", "Солнечный удар",
						"Днём без шлема под открытым небом ты горишь. Найди тень или надень шлем.")
				.untilDawn()
				.every(40, c -> {
					if (c.isDay()) {
						c.each("execute positioned over motion_blocking if entity @s[distance=..1.5]"
								+ " unless entity @s[nbt={Inventory:[{Slot:103b}]}]"
								+ " run damage @s " + (2 * c.intensity) + " minecraft:on_fire");
					}
				}));

		out.add(EventDef.of("fog", "Туман войны",
						"Видимость почти нулевая: мобов не разглядеть, пока не подойдут вплотную.")
				.untilDawn()
				.onStart(c -> c.run("effect give @a minecraft:darkness 25 0 true"))
				.every(400, c -> c.run("effect give @a minecraft:darkness 25 0 true"))
				.onEnd(c -> c.run("effect clear @a minecraft:darkness")));
	}
}

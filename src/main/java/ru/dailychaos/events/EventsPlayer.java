package ru.dailychaos.events;

import ru.dailychaos.Ctx;
import ru.dailychaos.EventDef;
import ru.dailychaos.Mobs;
import ru.dailychaos.Pools;

import java.util.List;

/** Ивенты, которые меняют самого игрока. Характеристики переприменяются раз в 5 секунд, чтобы пережить смерть. */
public final class EventsPlayer {
	private EventsPlayer() {
	}

	public static void register(List<EventDef> out) {
		out.add(EventDef.of("angel", "Ангелочек",
						"Ты теряешь гравитацию и летишь вверх. Потом медленно падаешь.")
				.minutes(3)
				.every(700, c -> {
					c.run("effect give @a minecraft:levitation 15 0 true");
					c.run("effect give @a minecraft:slow_falling 40 0 true");
				})
				.onEnd(c -> c.run("effect clear @a minecraft:levitation")));

		out.add(EventDef.of("barely_alive", "Еле живой",
						"До рассвета у тебя всего половина сердца.")
				.untilDawn()
				.onStart(c -> Mobs.attr(c, "max_health", "1"))
				.every(100, c -> Mobs.attr(c, "max_health", "1"))
				.onEnd(c -> {
					Mobs.attr(c, "max_health", "20");
					c.run("effect give @a minecraft:instant_health 1 5 true");
				}));

		out.add(EventDef.of("giant_player", "Великан",
						"Ты стал огромным: видишь дальше и ломаешь всё на пути, но в узкие проходы не пролезть.")
				.minutes(5)
				.onStart(c -> Mobs.attr(c, "scale", "3"))
				.every(100, c -> Mobs.attr(c, "scale", "3"))
				.onEnd(c -> Mobs.attr(c, "scale", "1")));

		out.add(EventDef.of("tiny_player", "Малыш",
						"Ты крошечный и юркий, но любая мелочь теперь опасна.")
				.minutes(5)
				.onStart(c -> Mobs.attr(c, "scale", "0.35"))
				.every(100, c -> Mobs.attr(c, "scale", "0.35"))
				.onEnd(c -> Mobs.attr(c, "scale", "1")));

		out.add(EventDef.of("heavy_load", "Тяжёлый груз",
						"Чем больше у тебя занято слотов инвентаря, тем медленнее ты идёшь.")
				.untilDawn()
				.every(20, c -> {
					c.each("execute if data entity @s Inventory[8] run effect give @s minecraft:slowness 2 0 true");
					c.each("execute if data entity @s Inventory[16] run effect give @s minecraft:slowness 2 1 true");
					c.each("execute if data entity @s Inventory[24] run effect give @s minecraft:slowness 2 2 true");
					c.each("execute if data entity @s Inventory[30] run effect give @s minecraft:slowness 2 3 true");
				}));

		out.add(EventDef.of("sleepwalker", "Лунатик",
						"Время от времени тебя разворачивает в случайную сторону.")
				.minutes(3)
				.every(400, c -> {
					int deg = 60 + Ctx.rnd(240);
					c.each("tp @s ~ ~ ~ ~" + deg + " ~");
				}));

		out.add(EventDef.of("hungry", "Ненасытный",
						"Голод растёт в разы быстрее. Ищи еду.")
				.untilDawn()
				.every(20, c -> c.run("effect give @a minecraft:hunger 3 " + (3 + c.intensity) + " true"))
				.onEnd(c -> c.run("effect clear @a minecraft:hunger")));

		out.add(EventDef.of("leaky_pockets", "Дырявые карманы",
						"Раз в 45 секунд из твоего инвентаря исчезает случайный предмет.")
				.untilDawn()
				.every(900, c -> {
					boolean hotbar = Ctx.rnd(3) == 0;
					String slot = hotbar ? "hotbar." + Ctx.rnd(9) : "inventory." + Ctx.rnd(27);
					c.each("item replace entity @s " + slot + " with minecraft:air");
					c.say("Что-то выпало из твоего кармана...", "gray");
				}));

		out.add(EventDef.of("fragile_world", "Хрупкий мир",
						"Здоровье вдвое меньше, а все враждебные мобы бьют вдвое сильнее.")
				.untilDawn()
				.onStart(c -> Mobs.attr(c, "max_health", "10"))
				.every(100, c -> Mobs.attr(c, "max_health", "10"))
				.every(20, c -> Mobs.buff(c, Pools.HOSTILES, 0.0, 1.0, 0))
				.onEnd(c -> Mobs.attr(c, "max_health", "20")));

		out.add(EventDef.of("low_gravity", "Луна",
						"Гравитация слабая: огромные прыжки и мягкие падения.")
				.minutes(5)
				.onStart(EventsPlayer::moon)
				.every(100, EventsPlayer::moon)
				.onEnd(c -> {
					Mobs.attr(c, "gravity", "0.08");
					Mobs.attr(c, "safe_fall_distance", "3");
				}));

		out.add(EventDef.of("teleport_hop", "Прыжки по миру",
						"Каждую минуту тебя телепортирует в случайное место неподалёку.")
				.minutes(5)
				.every(1200, c -> {
					c.say("Прыжок!", "aqua");
					c.each("spreadplayers ~ ~ 100 " + (400 * c.intensity) + " false @s");
				}));
	}

	private static void moon(Ctx c) {
		Mobs.attr(c, "gravity", "0.02");
		Mobs.attr(c, "safe_fall_distance", "40");
	}
}

package ru.dailychaos.events;

import ru.dailychaos.Ctx;
import ru.dailychaos.EventDef;
import ru.dailychaos.Pools;

import java.util.List;

/** Ивенты, которые ломают, меняют и бомбардируют сам мир вокруг игрока. */
public final class EventsWorld {
	private EventsWorld() {
	}

	private static final List<String> TREES = List.of("oak", "birch", "spruce", "jungle_tree", "acacia", "dark_oak");

	public static void register(List<EventDef> out) {
		out.add(EventDef.of("floor_lava", "Рассыпающийся пол",
						"Земля под ногами рассыпается каждые 3 секунды. Не стой на месте!")
				.minutes(3)
				.every(60, c -> c.each("fill ~-1 ~-1 ~-1 ~1 ~-1 ~1 minecraft:air")));

		out.add(EventDef.of("earthquake", "Землетрясение",
						"Экран трясётся, а земля вокруг проваливается в случайных местах.")
				.minutes(2)
				.every(4, c -> c.each("tp @s ~ ~ ~ ~" + (Ctx.rnd(7) - 3) + " ~" + (Ctx.rnd(5) - 2)))
				.every(40, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.near(4, 14, -1, "fill ~ ~ ~ ~2 ~-5 ~2 minecraft:air");
					}
				}));

		out.add(EventDef.of("overgrowth", "Буйная растительность",
						"Вокруг стремительно вырастают деревья и всё зарастает.")
				.minutes(3)
				.onStart(c -> c.run("gamerule random_tick_speed 300"))
				.every(40, c -> {
					for (int i = 0; i < c.n(3); i++) {
						c.around(5, 18, "place feature minecraft:" + Pools.pick(TREES) + " ~ ~ ~");
					}
				})
				.onEnd(c -> c.run("gamerule random_tick_speed 3")));

		out.add(EventDef.of("alchemist", "Алхимик",
						"Блоки вокруг тебя случайно превращаются в другие.")
				.minutes(3)
				.every(10, c -> {
					for (int i = 0; i < c.n(8); i++) {
						c.near(1, 10, Ctx.rnd(7) - 3, "execute unless block ~ ~ ~ minecraft:air"
								+ " unless block ~ ~ ~ minecraft:bedrock run setblock ~ ~ ~ minecraft:"
								+ Pools.pick(Pools.TRANSFORM_BLOCKS));
					}
				}));

		out.add(EventDef.of("tnt_rain", "TNT-дождь",
						"С неба падает динамит.")
				.minutes(2)
				.every(30, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.sky(2, 22, 30, "summon minecraft:tnt ~ ~ ~ {fuse:70}");
					}
				}));

		out.add(EventDef.of("anvil_rain", "Анвилопад",
						"Над головой падают наковальни.")
				.minutes(2)
				.every(30, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.sky(0, 14, 25, "summon minecraft:falling_block ~ ~ ~ "
								+ "{BlockState:{Name:\"minecraft:anvil\"},HurtEntities:1b,FallHurtAmount:2.0f,FallHurtMax:40,Time:1}");
					}
				}));

		out.add(EventDef.of("cow_rain", "Дождь из коров",
						"С неба падают коровы, свиньи, овцы и куры. Шумно, зато будет еда.")
				.minutes(2)
				.every(20, c -> {
					for (int i = 0; i < c.n(1); i++) {
						c.sky(0, 16, 30, "summon minecraft:" + Pools.pick(Pools.PASSIVE_REPLACEMENT) + " ~ ~ ~");
					}
				}));
	}
}

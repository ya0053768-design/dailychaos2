package ru.dailychaos.events;

import ru.dailychaos.Ctx;
import ru.dailychaos.EventDef;
import ru.dailychaos.Mobs;
import ru.dailychaos.Pools;

import java.util.List;

/** Ивенты, где главные - мобы. */
public final class EventsMobs {
	private EventsMobs() {
	}

	private static final List<String> NEUTRALS = List.of(
			"bee", "wolf", "iron_golem", "polar_bear", "llama", "panda", "zombified_piglin", "enderman");

	private static final List<String> ZOMBIES = List.of("zombie", "husk", "drowned");

	/** Типы, которые не считаются "мобами-живностью" для ивента "Режим улитки". */
	private static final String SNAIL_FILTER =
			"@e[type=!minecraft:player,type=!minecraft:item,type=!minecraft:experience_orb,"
					+ "type=!minecraft:arrow,type=!minecraft:area_effect_cloud,tag=!chaos_snail]";

	public static void register(List<EventDef> out) {
		// ---------------- ночные ивенты ----------------
		out.add(EventDef.of("zombie_apocalypse", "Зомби-апокалипсис",
						"10 минут ночи. Зомби умнее, быстрее, сильнее и бронированнее, ломают блоки и двери.")
				.night().minutes(10)
				.every(20, c -> {
					Mobs.buff(c, ZOMBIES, 0.5, 1.0, 6);
					Mobs.gear(c);
				})
				.every(10, Mobs::breakBlocks)
				.every(100, c -> Mobs.spawnAround(c, "zombie", c.n(3), 12, 28))
				.onEnd(Mobs::cleanup));

		out.add(EventDef.of("doomsday", "Судная ночь",
						"10 минут ночи. Вокруг появляется огромное количество враждебных мобов, усиленных как зомби в апокалипсисе.")
				.night().minutes(10)
				.every(20, c -> {
					Mobs.buff(c, Pools.HOSTILES, 0.5, 1.0, 6);
					Mobs.gear(c);
				})
				.every(10, Mobs::breakBlocks)
				.every(60, c -> {
					for (int i = 0; i < c.n(8); i++) {
						Mobs.spawnPlain(c, Pools.pick(Pools.DOOMSDAY_SPAWN), 1, 10, 30);
					}
				})
				.onEnd(Mobs::cleanup));

		out.add(EventDef.of("phantoms", "Стая фантомов",
						"5 минут ночи, и над тобой кружат фантомы.")
				.night().minutes(5)
				.every(100, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.sky(5, 15, 15, "summon minecraft:phantom ~ ~ ~ {Tags:[\"chaos_spawn\"]}");
					}
				})
				.onEnd(Mobs::killSpawned));

		// ---------------- поведение мобов ----------------
		out.add(EventDef.of("blind_rage", "Слепая ярость",
						"Все нейтральные мобы (пчёлы, големы, волки...) без причины нападают на тебя.")
				.untilDawn()
				.every(40, c -> {
					for (String t : NEUTRALS) {
						String ctx = "execute as @e[type=minecraft:" + t + "] at @s if entity @p[distance=..48] run ";
						c.run(ctx + "data modify entity @s AngryAt set from entity @p UUID");
						c.run(ctx + "data modify entity @s AngerTime set value 1200");
					}
				}));

		out.add(EventDef.of("snail", "Режим улитки",
						"Все мобы двигаются в 15 раз быстрее, растения растут быстрее, а ты как прежде.")
				.minutes(5)
				.onStart(c -> c.run("gamerule random_tick_speed 45"))
				.every(20, c -> {
					c.run("execute as " + SNAIL_FILTER + " run attribute @s minecraft:movement_speed"
							+ " modifier add dailychaos:snail 14 add_multiplied_base");
					c.run("tag " + SNAIL_FILTER + " add chaos_snail");
				})
				.onEnd(c -> {
					c.run("execute as @e[tag=chaos_snail] run attribute @s minecraft:movement_speed"
							+ " modifier remove dailychaos:snail");
					c.run("tag @e[tag=chaos_snail] remove chaos_snail");
					c.run("gamerule random_tick_speed 3");
				}));

		out.add(EventDef.of("mob_revolt", "Бунт скотины",
						"Коровы, свиньи, овцы и куры становятся враждебными.")
				.minutes(5)
				.every(60, c -> {
					String near = " at @s if entity @p[distance=..48] run ";
					c.run("execute as @e[type=minecraft:cow]" + near + "summon minecraft:vindicator");
					c.run("execute as @e[type=minecraft:cow]" + near + "kill @s");
					c.run("execute as @e[type=minecraft:sheep]" + near + "summon minecraft:pillager");
					c.run("execute as @e[type=minecraft:sheep]" + near + "kill @s");
					c.run("execute as @e[type=minecraft:pig]" + near
							+ "summon minecraft:hoglin ~ ~ ~ {IsImmuneToZombification:1b,Tags:[\"chaos_spawn\"]}");
					c.run("execute as @e[type=minecraft:pig]" + near + "kill @s");
					c.run("execute as @e[type=minecraft:chicken]" + near + "summon minecraft:silverfish");
					c.run("execute as @e[type=minecraft:chicken]" + near + "kill @s");
				})
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("hydra", "Гидра",
						"Каждый убитый враждебный моб воскресает дважды.")
				.untilDawn());

		out.add(EventDef.of("invisible_mobs", "Невидимки",
						"Все враждебные мобы невидимы. Видно только броню и оружие.")
				.untilDawn()
				.every(20, c -> {
					for (String t : Pools.HOSTILES) {
						c.run("effect give @e[type=minecraft:" + t + "] minecraft:invisibility 5 0 true");
					}
				}));

		out.add(EventDef.of("giants", "Гиганты",
						"Враждебные мобы вырастают втрое и становятся втрое крепче.")
				.minutes(5)
				.every(20, c -> {
					for (String t : Pools.HOSTILES) {
						String sel = "@e[type=minecraft:" + t + ",tag=!chaos_giant]";
						c.run("execute as " + sel + " run attribute @s minecraft:scale base set 3");
						c.run("execute as " + sel + " run attribute @s minecraft:max_health"
								+ " modifier add dailychaos:giant 2.0 add_multiplied_base");
						c.run("tag " + sel + " add chaos_giant");
					}
				})
				.every(200, c -> Mobs.spawnPlain(c, "zombie", c.n(2), 12, 28))
				.onEnd(c -> c.run("kill @e[tag=chaos_giant]")));

		out.add(EventDef.of("small_mobs", "Мелкота",
						"Враждебные мобы маленькие, быстрые и их много.")
				.minutes(5)
				.every(20, c -> {
					for (String t : Pools.HOSTILES) {
						String sel = "@e[type=minecraft:" + t + ",tag=!chaos_small]";
						c.run("execute as " + sel + " run attribute @s minecraft:scale base set 0.5");
						c.run("execute as " + sel + " run attribute @s minecraft:movement_speed"
								+ " modifier add dailychaos:small 0.5 add_multiplied_base");
						c.run("tag " + sel + " add chaos_small");
					}
				})
				.every(100, c -> {
					Mobs.spawnPlain(c, "zombie", c.n(4), 8, 22);
					Mobs.spawnPlain(c, "spider", c.n(2), 8, 22);
				})
				.onEnd(c -> c.run("kill @e[tag=chaos_small]")));

		// ---------------- толпы ----------------
		out.add(EventDef.of("creeper_parade", "Крипер-парад",
						"Десятки криперов, часть из них заряженные.")
				.minutes(2)
				.every(200, c -> {
					for (int i = 0; i < c.n(6); i++) {
						c.around(10, 24, "summon minecraft:creeper ~ ~ ~ {Tags:[\"chaos_spawn\"]}");
					}
					for (int i = 0; i < c.n(2); i++) {
						c.around(10, 24, "summon minecraft:creeper ~ ~ ~ {powered:1b,Tags:[\"chaos_spawn\"]}");
					}
				})
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("skeleton_sniper", "Скелетный снайпер",
						"Скелеты видят далеко и стреляют из усиленных луков.")
				.minutes(5)
				.onStart(c -> Mobs.spawnPlain(c, "skeleton", c.n(5), 15, 30))
				.every(20, c -> {
					Mobs.buff(c, List.of("skeleton", "stray"), 0.1, 0.0, 0);
					for (String t : List.of("skeleton", "stray")) {
						String sel = "@e[type=minecraft:" + t + ",tag=!chaos_bow,sort=random,limit=3]";
						c.run("execute as " + sel + " run item replace entity @s weapon.mainhand with "
								+ "minecraft:bow[enchantments={\"minecraft:power\":5,\"minecraft:punch\":2}]");
						c.run("tag " + sel + " add chaos_bow");
					}
				})
				.every(400, c -> Mobs.spawnPlain(c, "skeleton", c.n(4), 15, 30))
				.onEnd(Mobs::cleanup));

		out.add(EventDef.of("spider_nest", "Паучье гнездо",
						"Пауки, пещерные пауки и паутина повсюду.")
				.minutes(3)
				.every(100, c -> {
					Mobs.spawnAround(c, "spider", c.n(4), 8, 22);
					Mobs.spawnAround(c, "cave_spider", c.n(4), 8, 22);
					for (int i = 0; i < 12; i++) {
						c.near(2, 9, Ctx.rnd(3), "setblock ~ ~ ~ minecraft:cobweb keep");
					}
				})
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("enderman_party", "Эндермен-вечеринка",
						"Толпа эндерменов. Не смотри им в глаза!")
				.minutes(3)
				.every(200, c -> Mobs.spawnAround(c, "enderman", c.n(3), 10, 24))
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("raid", "Рейд",
						"Разбойники нападают на тебя без всякого предупреждения.")
				.minutes(5)
				.onStart(EventsMobs::raidWave)
				.every(1200, EventsMobs::raidWave));

		out.add(EventDef.of("slime_party", "Слизневая вечеринка",
						"Огромные слаймы прыгают повсюду.")
				.minutes(3)
				.every(200, c -> {
					for (int i = 0; i < c.n(2); i++) {
						c.around(8, 20, "summon minecraft:slime ~ ~ ~ {Size:4,Tags:[\"chaos_spawn\"]}");
					}
				})
				.onEnd(Mobs::killSpawned));

		out.add(EventDef.of("mini_boss", "Мини-босс",
						"За тобой охотится один очень сильный моб - Страж Хаоса. Убей его.")
				.minutes(5)
				.onStart(c -> c.around(18, 26, "summon minecraft:wither_skeleton ~ ~ ~ "
						+ "{PersistenceRequired:1b,Tags:[\"chaos_spawn\",\"chaos_boss\"],"
						+ "CustomName:'{\"text\":\"Страж Хаоса\",\"color\":\"dark_red\"}'}"))
				.every(20, c -> {
					String sel = "@e[tag=chaos_boss,tag=!boss_set]";
					c.run("execute as " + sel + " run attribute @s minecraft:max_health base set " + (150 * c.intensity));
					c.run("execute as " + sel + " run attribute @s minecraft:attack_damage base set " + (10 * c.intensity));
					c.run("execute as " + sel + " run attribute @s minecraft:armor base set 15");
					c.run("execute as " + sel + " run attribute @s minecraft:movement_speed base set 0.32");
					c.run("execute as " + sel + " run attribute @s minecraft:follow_range base set 64");
					c.run("execute as " + sel + " run data modify entity @s Health set value " + (150 * c.intensity) + "f");
					c.run("effect give " + sel + " minecraft:glowing 9999 0 true");
					c.run("tag " + sel + " add boss_set");
				})
				.onEnd(Mobs::killSpawned));
	}

	private static void raidWave(Ctx c) {
		Mobs.spawnPlain(c, "pillager", c.n(4), 14, 24);
		Mobs.spawnPlain(c, "vindicator", c.n(2), 14, 24);
		Mobs.spawnPlain(c, "evoker", c.n(1), 14, 24);
		Mobs.spawnPlain(c, "ravager", c.n(1), 14, 24);
	}
}

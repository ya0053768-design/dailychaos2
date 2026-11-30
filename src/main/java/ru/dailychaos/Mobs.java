package ru.dailychaos;

/** Общие приёмы работы с мобами через команды. */
public final class Mobs {
	private Mobs() {
	}

	public static final String BUFF_TAG = "chaos_b";
	public static final String SPAWN_TAG = "chaos_spawn";

	/**
	 * Усиливает всех ещё не усиленных мобов указанных типов: скорость, урон, броня, дальность обзора.
	 * Вызывать раз в секунду. Усиленные помечаются тегом, поэтому повторно эффект не накладывается.
	 */
	public static void buff(Ctx c, Iterable<String> types, double speed, double damage, int armor) {
		for (String t : types) {
			String sel = "@e[type=minecraft:" + t + ",tag=!" + BUFF_TAG + "]";
			c.run("execute as " + sel + " run attribute @s minecraft:movement_speed modifier add dailychaos:fast "
					+ speed + " add_multiplied_base");
			c.run("execute as " + sel + " run attribute @s minecraft:attack_damage modifier add dailychaos:strong "
					+ damage + " add_multiplied_base");
			c.run("execute as " + sel + " run attribute @s minecraft:armor modifier add dailychaos:tough "
					+ armor + " add_value");
			c.run("execute as " + sel + " run attribute @s minecraft:follow_range base set 64");
			c.run("tag " + sel + " add " + BUFF_TAG);
		}
	}

	/** Иногда выдаёт зомби мечи и железную броню (по несколько штук за проход). */
	public static void gear(Ctx c) {
		for (String t : new String[]{"zombie", "husk"}) {
			String sel = "@e[type=minecraft:" + t + ",tag=!chaos_geared,sort=random,limit=2]";
			c.run("execute as " + sel + " run item replace entity @s weapon.mainhand with minecraft:iron_sword");
			c.run("execute as " + sel + " run item replace entity @s armor.head with minecraft:iron_helmet");
			c.run("execute as " + sel + " run item replace entity @s armor.chest with minecraft:iron_chestplate");
			c.run("tag " + sel + " add chaos_geared");
			// остальным - тоже пометка, чтобы очередь не росла бесконечно
			c.run("tag @e[type=minecraft:" + t + ",tag=!chaos_geared,sort=random,limit=3] add chaos_geared");
		}
	}

	/** Зомби "ломают блоки": всё на пути к игроку (двери, стены) разрушается. Вызывать раз в 10 тиков. */
	public static void breakBlocks(Ctx c) {
		for (String t : new String[]{"zombie", "husk"}) {
			c.run("execute as @e[type=minecraft:" + t + ",tag=" + BUFF_TAG + "] at @s if entity @p[distance=..16]"
					+ " facing entity @p feet positioned ^ ^ ^1"
					+ " unless block ~ ~ ~ minecraft:bedrock run fill ~ ~ ~ ~ ~1 ~ minecraft:air destroy");
		}
	}

	/** Спавнит count мобов type вокруг каждого игрока с тегом chaos_spawn. */
	public static void spawnAround(Ctx c, String type, int count, int minDist, int maxDist) {
		for (int i = 0; i < count; i++) {
			c.around(minDist, maxDist, "summon minecraft:" + type + " ~ ~ ~ {Tags:[\"" + SPAWN_TAG + "\"]}");
		}
	}

	/**
	 * Спавн БЕЗ NBT: игра сама выдаёт мобу оружие и броню (скелету - лук, разбойнику - арбалет).
	 * Такие мобы без тега, они исчезнут сами, когда игрок отойдёт (обычные правила despawn).
	 */
	public static void spawnPlain(Ctx c, String type, int count, int minDist, int maxDist) {
		for (int i = 0; i < count; i++) {
			c.around(minDist, maxDist, "summon minecraft:" + type);
		}
	}

	public static void killSpawned(Ctx c) {
		c.run("kill @e[tag=" + SPAWN_TAG + "]");
	}

	/** Убрать всё, что наспавнили с тегом, и всех усиленных мобов. */
	public static void cleanup(Ctx c) {
		c.run("kill @e[tag=" + SPAWN_TAG + "]");
		c.run("kill @e[tag=" + BUFF_TAG + "]");
	}

	/** Задать характеристику всем игрокам. */
	public static void attr(Ctx c, String attribute, String value) {
		c.run("attribute @a minecraft:" + attribute + " base set " + value);
	}
}

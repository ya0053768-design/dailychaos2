package ru.dailychaos;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** Наборы случайных значений для ивентов. */
public final class Pools {
	private Pools() {
	}

	/** Враждебные мобы Верхнего мира: их усиливают и ими же "населяют" ночные ивенты. */
	public static final List<String> HOSTILES = List.of(
			"zombie", "husk", "drowned", "skeleton", "stray", "spider", "cave_spider",
			"creeper", "witch", "slime");

	/** Кого спавним в "Судной ночи". */
	public static final List<String> DOOMSDAY_SPAWN = List.of(
			"zombie", "zombie", "zombie", "husk", "skeleton", "skeleton", "spider", "creeper",
			"witch", "cave_spider", "stray", "drowned");

	public static final List<String> TRANSFORM_BLOCKS = List.of(
			"stone", "dirt", "sand", "gravel", "gold_block", "pumpkin", "glowstone", "slime_block",
			"honey_block", "ice", "packed_ice", "cobweb", "obsidian", "netherrack", "oak_planks",
			"tnt", "glass", "bookshelf", "melon", "hay_block", "magma_block", "lava", "water",
			"bone_block", "sea_lantern", "crying_obsidian", "mud");

	public static final List<String> ORES = List.of(
			"coal_ore", "iron_ore", "iron_ore", "copper_ore", "gold_ore", "redstone_ore",
			"lapis_ore", "diamond_ore", "emerald_ore");

	/** [id, максимальное количество] для "Божьих подачек". */
	public static final List<String[]> GIFTS = List.of(
			new String[]{"diamond", "4"}, new String[]{"iron_ingot", "12"}, new String[]{"gold_ingot", "10"},
			new String[]{"cooked_beef", "16"}, new String[]{"golden_apple", "3"}, new String[]{"oak_log", "32"},
			new String[]{"cobblestone", "48"}, new String[]{"torch", "32"}, new String[]{"bread", "16"},
			new String[]{"arrow", "32"}, new String[]{"ender_pearl", "3"}, new String[]{"emerald", "8"},
			new String[]{"netherite_scrap", "2"}, new String[]{"experience_bottle", "8"}, new String[]{"shield", "1"},
			new String[]{"iron_pickaxe", "1"}, new String[]{"diamond_sword", "1"}, new String[]{"bow", "1"},
			new String[]{"totem_of_undying", "1"}, new String[]{"water_bucket", "1"}, new String[]{"lava_bucket", "1"},
			new String[]{"tnt", "6"}, new String[]{"enchanted_golden_apple", "1"}, new String[]{"elytra", "1"});

	public static final List<String> PASSIVE_REPLACEMENT = List.of("cow", "pig", "sheep", "chicken");

	private static final Set<String> RANDOM_ITEM_DENY = Set.of(
			"air", "bedrock", "barrier", "light", "structure_void", "structure_block", "jigsaw",
			"command_block", "chain_command_block", "repeating_command_block", "command_block_minecart",
			"debug_stick", "knowledge_book", "end_portal_frame", "reinforced_deepslate", "spawner",
			"trial_spawner", "vault", "budding_amethyst", "petrified_oak_slab", "chorus_plant", "farmland",
			"frogspawn", "suspicious_sand", "suspicious_gravel", "player_head", "test_block", "test_instance_block");

	private static List<String> itemIds;

	/** Случайный id предмета для "Чистого фарта". */
	public static synchronized String randomItemId() {
		if (itemIds == null) {
			itemIds = new ArrayList<>();
			for (Item item : BuiltInRegistries.ITEM) {
				var key = BuiltInRegistries.ITEM.getKey(item);
				if (!"minecraft".equals(key.getNamespace())) {
					continue;
				}
				String path = key.getPath();
				if (RANDOM_ITEM_DENY.contains(path) || path.startsWith("infested_") || path.endsWith("_spawn_egg")) {
					continue;
				}
				itemIds.add("minecraft:" + path);
			}
		}
		return itemIds.get(ThreadLocalRandom.current().nextInt(itemIds.size()));
	}

	public static <T> T pick(List<T> list) {
		return list.get(ThreadLocalRandom.current().nextInt(list.size()));
	}
}

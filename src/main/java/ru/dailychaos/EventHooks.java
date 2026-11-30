package ru.dailychaos;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.monster.Enemy;

import java.util.Locale;
import java.util.Set;

/** Ивенты, которым нужна реакция на событие игры (а не только команды по таймеру). */
public final class EventHooks {
	private EventHooks() {
	}

	/** Боссов не клонируем. */
	private static final Set<String> NO_CLONE = Set.of(
			"minecraft:wither", "minecraft:ender_dragon", "minecraft:warden", "minecraft:elder_guardian");

	public static void init() {
		// "Гидра": убитый враждебный моб воскресает дважды (клоны сами уже не размножаются)
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!EventManager.isActive("hydra")) {
				return;
			}
			if (!(entity instanceof Enemy) || entity.getCommandTags().contains("chaos_clone")) {
				return;
			}
			if (!(entity.level() instanceof ServerLevel level)) {
				return;
			}
			String type = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
			if (NO_CLONE.contains(type)) {
				return;
			}
			String pos = String.format(Locale.ROOT, "%.2f %.2f %.2f", entity.getX(), entity.getY(), entity.getZ());
			for (int i = 0; i < 2; i++) {
				Cmd.exec(level.getServer(), "execute in minecraft:overworld run summon " + type + " " + pos
						+ " {Tags:[\"chaos_clone\"]}");
			}
		});
	}
}

package ru.dailychaos;

import net.fabricmc.api.ModInitializer;

public class DailyChaosMod implements ModInitializer {
	public static final String MOD_ID = "dailychaos";

	@Override
	public void onInitialize() {
		Events.init();
		EventManager.init();
		EventHooks.init();
	}
}

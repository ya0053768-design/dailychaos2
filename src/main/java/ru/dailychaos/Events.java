package ru.dailychaos;

import net.minecraft.server.MinecraftServer;
import ru.dailychaos.events.EventsGood;
import ru.dailychaos.events.EventsMobs;
import ru.dailychaos.events.EventsPlayer;
import ru.dailychaos.events.EventsSky;
import ru.dailychaos.events.EventsSpecial;
import ru.dailychaos.events.EventsWorld;

import java.util.ArrayList;
import java.util.List;

/** Реестр всех ивентов. Чтобы добавить свой - допиши EventDef.of(...) в один из файлов пакета events. */
public final class Events {
	private Events() {
	}

	public static final List<EventDef> ALL = new ArrayList<>();

	public static void init() {
		ALL.clear();
		EventsSky.register(ALL);
		EventsMobs.register(ALL);
		EventsPlayer.register(ALL);
		EventsWorld.register(ALL);
		EventsGood.register(ALL);
		EventsSpecial.register(ALL);
		Cmd.LOG.info("[dailychaos] загружено ивентов: {}", ALL.size());
	}

	public static EventDef byId(String id) {
		for (EventDef d : ALL) {
			if (d.id.equalsIgnoreCase(id)) {
				return d;
			}
		}
		return null;
	}

	/** Вернуть игроку обычные характеристики (на случай, если игра закрылась посреди ивента). */
	public static void resetPlayer(MinecraftServer server, String name) {
		String[][] defaults = {
				{"scale", "1"}, {"max_health", "20"}, {"gravity", "0.08"}, {"jump_strength", "0.42"},
				{"safe_fall_distance", "3"}, {"block_break_speed", "1"}
		};
		for (String[] d : defaults) {
			Cmd.exec(server, "attribute " + name + " minecraft:" + d[0] + " base set " + d[1]);
		}
	}
}

package ru.dailychaos;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Расписание: на каждом рассвете (кроме первого дня) выбирает ивент, даёт 1:30 на подготовку и запускает его. */
public final class EventManager {
	private EventManager() {
	}

	public static final int PREP_TICKS = 90 * 20;
	private static final String BAR = "dailychaos:main";

	private static final class Active {
		final EventDef def;
		final Ctx ctx;

		Active(EventDef def, Ctx ctx) {
			this.def = def;
			this.ctx = ctx;
		}
	}

	private static final List<Active> ACTIVE = new ArrayList<>();
	private static final ArrayDeque<String> RECENT = new ArrayDeque<>();

	private static boolean enabled = true;
	private static int tickCounter;

	private static int daytime = -1;
	private static int prevDaytime = -1;
	private static boolean queryWorks = true;
	private static int queryFailures;

	private static EventDef pending;
	private static int pendingIntensity = 1;
	private static int prepLeft = -1;

	private static EventDef last;
	private static boolean nightHeld;
	private static boolean barVisible;

	/** Время суток 0..23999 (0 = рассвет), -1 - пока неизвестно. */
	public static int daytime() {
		return daytime;
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(EventManager::tick);

		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			// на случай, если прошлая сессия оборвалась посреди ивента
			Cmd.any(server, "gamerule random_tick_speed 3", "gamerule randomTickSpeed 3");
			Cmd.any(server, "gamerule advance_time true", "gamerule doDaylightCycle true");
			Cmd.exec(server, "bossbar add " + BAR + " " + Cmd.json("Daily Chaos", "white"));
			prevDaytime = -1;
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			stopAll(server);
			Cmd.exec(server, "bossbar remove " + BAR);
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			ACTIVE.clear();
			pending = null;
			prepLeft = -1;
			nightHeld = false;
			barVisible = false;
			prevDaytime = -1;
			daytime = -1;
		});

		ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
			if (ACTIVE.isEmpty()) {
				Events.resetPlayer(server, handler.getPlayer().getName().getString());
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
				dispatcher.register(Commands.literal("dailychaos")
						.then(Commands.literal("list").executes(ctx -> list(ctx.getSource())))
						.then(Commands.literal("next").executes(ctx -> {
							newDay(ctx.getSource().getServer());
							return 1;
						}))
						.then(Commands.literal("stop").executes(ctx -> {
							stopAll(ctx.getSource().getServer());
							reply(ctx.getSource(), "Все ивенты остановлены.");
							return 1;
						}))
						.then(Commands.literal("on").executes(ctx -> {
							enabled = true;
							reply(ctx.getSource(), "Ивенты по дням включены.");
							return 1;
						}))
						.then(Commands.literal("off").executes(ctx -> {
							enabled = false;
							reply(ctx.getSource(), "Ивенты по дням выключены (текущие продолжаются).");
							return 1;
						}))
						.then(Commands.literal("start")
								.then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
									String id = StringArgumentType.getString(ctx, "id");
									EventDef def = Events.byId(id);
									if (def == null) {
										reply(ctx.getSource(), "Нет такого ивента. Список: /dailychaos list");
										return 0;
									}
									startEvent(ctx.getSource().getServer(), def, 1);
									return 1;
								})))
				));
	}

	// ------------------------------------------------------------------ тик

	private static void tick(MinecraftServer server) {
		tickCounter++;
		if (tickCounter % 4 == 0) {
			updateDaytime(server);
		}
		if (server.getPlayerList().getPlayers().isEmpty()) {
			return;
		}

		if (prepLeft > 0) {
			prepLeft--;
			if (prepLeft % 20 == 0) {
				showPrepBar(server);
			}
			if (prepLeft == 0) {
				EventDef def = pending;
				int k = pendingIntensity;
				pending = null;
				pendingIntensity = 1;
				if (def != null) {
					startEvent(server, def, k);
				}
			}
		}

		if (!ACTIVE.isEmpty()) {
			for (Active a : new ArrayList<>(ACTIVE)) {
				a.ctx.t++;
				for (EventDef.Periodic p : a.def.periodic) {
					if (a.ctx.t % p.every() == 0) {
						safe(() -> p.fn().accept(a.ctx));
					}
				}
				if (a.def.durationTicks > 0 && a.ctx.t >= a.def.durationTicks) {
					endActive(server, a);
				}
			}
			if (tickCounter % 20 == 0 && prepLeft <= 0) {
				showActiveBar(server);
			}
		} else if (prepLeft <= 0 && barVisible) {
			hideBar(server);
		}
	}

	private static void updateDaytime(MinecraftServer server) {
		int d = -1;
		if (queryWorks) {
			int r = Cmd.exec(server, "time query daytime");
			if (r >= 0) {
				d = r % 24000;
				queryFailures = 0;
			} else if (++queryFailures >= 5) {
				queryWorks = false; // команда в этой версии не работает - считаем по игровому времени
			}
		}
		if (d < 0 && !queryWorks) {
			d = (int) (server.overworld().getGameTime() % 24000L);
		}
		if (d < 0) {
			return;
		}
		daytime = d;
		// рассвет = время суток "перепрыгнуло" с большого значения на маленькое
		if (prevDaytime >= 0 && d < prevDaytime && prevDaytime - d > 12000 && enabled) {
			newDay(server);
		}
		prevDaytime = d;
	}

	/** Вызывать после любого нашего изменения времени, чтобы это не приняли за рассвет. */
	static void resync() {
		prevDaytime = -1;
	}

	// ------------------------------------------------------------------ день и подготовка

	private static void newDay(MinecraftServer server) {
		// ивенты "до рассвета" заканчиваются, подготовка прошлого (если не успела) отменяется
		for (Active a : new ArrayList<>(ACTIVE)) {
			endActive(server, a);
		}
		pending = null;
		prepLeft = -1;

		EventDef def = pickNext();
		if (def == null) {
			return;
		}
		pending = def;
		pendingIntensity = 1;
		prepLeft = PREP_TICKS;

		Cmd.exec(server, "title @a times 10 100 30");
		Cmd.exec(server, "title @a subtitle " + Cmd.json(def.desc, "yellow"));
		Cmd.exec(server, "title @a title " + Cmd.json("Ивент дня: " + def.name, "gold"));
		Cmd.exec(server, "tellraw @a " + Cmd.json("=== Новый день! Ивент: " + def.name + " ===", "gold"));
		Cmd.exec(server, "tellraw @a " + Cmd.json(def.desc, "yellow"));
		Cmd.exec(server, "tellraw @a " + Cmd.json("На подготовку 1:30.", "gray"));
		showPrepBar(server);
	}

	private static EventDef pickNext() {
		List<EventDef> pool = new ArrayList<>();
		int total = 0;
		for (EventDef d : Events.ALL) {
			if (RECENT.contains(d.id) || isActive(d.id)) {
				continue;
			}
			pool.add(d);
			total += d.weight;
		}
		if (pool.isEmpty()) {
			RECENT.clear();
			pool.addAll(Events.ALL);
			total = 0;
			for (EventDef d : pool) {
				total += d.weight;
			}
		}
		int roll = ThreadLocalRandom.current().nextInt(Math.max(1, total));
		for (EventDef d : pool) {
			roll -= d.weight;
			if (roll < 0) {
				return d;
			}
		}
		return pool.get(0);
	}

	public static boolean isActive(String id) {
		for (Active a : ACTIVE) {
			if (a.def.id.equals(id)) {
				return true;
			}
		}
		return false;
	}

	// ------------------------------------------------------------------ запуск и завершение

	static void startEvent(MinecraftServer server, EventDef def, int intensity) {
		RECENT.addLast(def.id);
		while (RECENT.size() > Math.max(3, Events.ALL.size() / 3)) {
			RECENT.pollFirst();
		}

		if (def.meta) {
			startMeta(server, def);
			return;
		}
		last = def;

		Active a = new Active(def, new Ctx(server, intensity));
		ACTIVE.add(a);
		if (def.night) {
			nightOn(server);
		}

		Cmd.exec(server, "title @a times 10 70 20");
		Cmd.exec(server, "title @a subtitle " + Cmd.json(def.desc, "yellow"));
		Cmd.exec(server, "title @a title " + Cmd.json(def.name + (intensity > 1 ? " x2" : ""), "red"));
		Cmd.exec(server, "tellraw @a " + Cmd.json("Ивент начался: " + def.name + (intensity > 1 ? " (усиленный)" : ""), "red"));
		Cmd.exec(server, "playsound minecraft:entity.wither.spawn master @a ~ ~ ~ 0.6 1.2");
		safe(() -> def.start.accept(a.ctx));
		showActiveBar(server);
	}

	private static void startMeta(MinecraftServer server, EventDef def) {
		switch (def.id) {
			case "chaos" -> {
				List<EventDef> pool = new ArrayList<>();
				for (EventDef d : Events.ALL) {
					if (!d.meta && !isActive(d.id)) {
						pool.add(d);
					}
				}
				Cmd.exec(server, "tellraw @a " + Cmd.json("ХАОС! Сразу два ивента одновременно!", "dark_red"));
				for (int i = 0; i < 2 && !pool.isEmpty(); i++) {
					EventDef d = pool.remove(ThreadLocalRandom.current().nextInt(pool.size()));
					startEvent(server, d, 1);
				}
			}
			case "deja_vu" -> {
				if (last == null) {
					Cmd.exec(server, "tellraw @a " + Cmd.json("Дежавю... но вчера ничего не было. Сегодня тихо.", "aqua"));
				} else {
					Cmd.exec(server, "tellraw @a " + Cmd.json("Дежавю! Вчерашний ивент возвращается сильнее: " + last.name, "aqua"));
					startEvent(server, last, 2);
				}
			}
			default -> {
				Cmd.exec(server, "title @a title " + Cmd.json("Выходной", "green"));
				Cmd.exec(server, "title @a subtitle " + Cmd.json("Сегодня тихо. Наслаждайся.", "gray"));
				Cmd.exec(server, "tellraw @a " + Cmd.json("Выходной: сегодня никаких ивентов.", "green"));
			}
		}
	}

	private static void endActive(MinecraftServer server, Active a) {
		ACTIVE.remove(a);
		safe(() -> a.def.end.accept(a.ctx));
		if (a.def.night && nightCount() == 0) {
			nightOff(server);
		}
		Cmd.exec(server, "tellraw @a " + Cmd.json("Ивент закончился: " + a.def.name, "green"));
	}

	private static void stopAll(MinecraftServer server) {
		pending = null;
		prepLeft = -1;
		for (Active a : new ArrayList<>(ACTIVE)) {
			ACTIVE.remove(a);
			safe(() -> a.def.end.accept(a.ctx));
		}
		if (nightHeld) {
			nightOff(server);
		}
		hideBar(server);
	}

	private static int nightCount() {
		int n = 0;
		for (Active a : ACTIVE) {
			if (a.def.night) {
				n++;
			}
		}
		return n;
	}

	private static void nightOn(MinecraftServer server) {
		if (nightHeld) {
			return;
		}
		nightHeld = true;
		Cmd.any(server, "time set midnight", "time set 18000");
		Cmd.any(server, "gamerule advance_time false", "gamerule doDaylightCycle false");
		resync();
	}

	private static void nightOff(MinecraftServer server) {
		nightHeld = false;
		Cmd.any(server, "gamerule advance_time true", "gamerule doDaylightCycle true");
		Cmd.any(server, "time set day", "time set 1000");
		resync();
	}

	// ------------------------------------------------------------------ боссбар

	private static void showPrepBar(MinecraftServer server) {
		if (pending == null) {
			return;
		}
		int sec = Math.max(0, prepLeft / 20);
		String text = "До ивента " + (sec / 60) + ":" + String.format("%02d", sec % 60) + " - " + pending.name;
		bar(server, text, "yellow", PREP_TICKS, prepLeft);
		Cmd.exec(server, "title @a actionbar " + Cmd.json(text, "gold"));
	}

	private static void showActiveBar(MinecraftServer server) {
		if (ACTIVE.isEmpty()) {
			return;
		}
		StringBuilder names = new StringBuilder();
		int remaining = Integer.MAX_VALUE;
		int max = 24000;
		for (Active a : ACTIVE) {
			if (names.length() > 0) {
				names.append(" + ");
			}
			names.append(a.def.name);
			int rem = a.def.durationTicks > 0
					? a.def.durationTicks - a.ctx.t
					: (daytime >= 0 ? 24000 - daytime : 12000);
			if (rem < remaining) {
				remaining = rem;
				max = a.def.durationTicks > 0 ? a.def.durationTicks : 24000;
			}
		}
		int sec = Math.max(0, remaining / 20);
		String text = names + " - " + (sec / 60) + ":" + String.format("%02d", sec % 60);
		bar(server, text, "red", max, Math.max(0, remaining));
	}

	private static void bar(MinecraftServer server, String text, String color, int max, int value) {
		Cmd.exec(server, "bossbar set " + BAR + " name " + Cmd.json(text, "white"));
		Cmd.exec(server, "bossbar set " + BAR + " color " + color);
		Cmd.exec(server, "bossbar set " + BAR + " max " + Math.max(1, max));
		Cmd.exec(server, "bossbar set " + BAR + " value " + Math.max(0, Math.min(value, max)));
		Cmd.exec(server, "bossbar set " + BAR + " players @a");
		barVisible = true;
	}

	private static void hideBar(MinecraftServer server) {
		Cmd.exec(server, "bossbar set " + BAR + " players");
		barVisible = false;
	}

	// ------------------------------------------------------------------ прочее

	private static int list(CommandSourceStack source) {
		reply(source, "Ивенты (/dailychaos start <id>, /dailychaos next - новый день сейчас):");
		for (EventDef d : Events.ALL) {
			reply(source, d.id + " - " + d.name);
		}
		return 1;
	}

	private static void reply(CommandSourceStack source, String text) {
		source.sendSystemMessage(Component.literal(text));
	}

	private static void safe(Runnable r) {
		try {
			r.run();
		} catch (Exception e) {
			Cmd.LOG.warn("[dailychaos] ошибка в ивенте", e);
		}
	}
}

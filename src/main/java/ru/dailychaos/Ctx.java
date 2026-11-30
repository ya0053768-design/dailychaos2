package ru.dailychaos;

import net.minecraft.server.MinecraftServer;

import java.util.concurrent.ThreadLocalRandom;

/** Контекст работающего ивента: удобные обёртки над командами. */
public final class Ctx {
	public final MinecraftServer server;
	/** 1 - обычный ивент, 2 - "Дежавю" (всё вдвое сильнее). */
	public final int intensity;
	/** Тиков прошло с начала ивента. */
	public int t;

	public Ctx(MinecraftServer server, int intensity) {
		this.server = server;
		this.intensity = intensity;
	}

	/** Умножает количество на силу ивента. */
	public int n(int base) {
		return base * intensity;
	}

	/** Обычная команда от имени сервера (в Верхнем мире). */
	public int run(String cmd) {
		return Cmd.exec(server, cmd);
	}

	/** Команда от имени каждого игрока, в его позиции. */
	public int each(String cmd) {
		return Cmd.exec(server, "execute as @a at @s run " + cmd);
	}

	/** Команда в случайной точке на поверхности рядом с каждым игроком (minDist..maxDist блоков). */
	public int around(int minDist, int maxDist, String cmd) {
		int[] o = offset(minDist, maxDist);
		return Cmd.exec(server, "execute as @a at @s positioned ~" + o[0] + " ~ ~" + o[1]
				+ " positioned over motion_blocking run " + cmd);
	}

	/** Команда в случайной точке в небе на заданной высоте над каждым игроком. */
	public int sky(int minDist, int maxDist, int height, String cmd) {
		int[] o = offset(minDist, maxDist);
		return Cmd.exec(server, "execute as @a at @s positioned ~" + o[0] + " ~" + height + " ~" + o[1]
				+ " run " + cmd);
	}

	/** Случайная точка относительно игрока без привязки к поверхности. */
	public int near(int minDist, int maxDist, int dy, String cmd) {
		int[] o = offset(minDist, maxDist);
		return Cmd.exec(server, "execute as @a at @s positioned ~" + o[0] + " ~" + dy + " ~" + o[1]
				+ " run " + cmd);
	}

	public void say(String text, String color) {
		Cmd.exec(server, "tellraw @a " + Cmd.json(text, color));
	}

	public void actionbar(String text, String color) {
		Cmd.exec(server, "title @a actionbar " + Cmd.json(text, color));
	}

	/** Идёт ли сейчас светлое время суток (до заката). */
	public boolean isDay() {
		int d = EventManager.daytime();
		return d >= 0 && d < 12500;
	}

	public static int[] offset(int minDist, int maxDist) {
		ThreadLocalRandom r = ThreadLocalRandom.current();
		double angle = r.nextDouble(Math.PI * 2);
		double dist = minDist + r.nextDouble() * Math.max(1, maxDist - minDist);
		return new int[]{(int) Math.round(Math.cos(angle) * dist), (int) Math.round(Math.sin(angle) * dist)};
	}

	public static int rnd(int bound) {
		return ThreadLocalRandom.current().nextInt(bound);
	}
}

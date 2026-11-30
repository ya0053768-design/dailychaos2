package ru.dailychaos;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Описание ивента. Собирается цепочкой вызовов, см. файлы в пакете events. */
public final class EventDef {
	public record Periodic(int every, Consumer<Ctx> fn) {
	}

	public final String id;
	public final String name;
	public final String desc;

	/** Длительность в тиках; -1 - до следующего рассвета. */
	public int durationTicks = -1;
	/** Вес при случайном выборе. */
	public int weight = 10;
	/** Ночной ивент: на время действия наступает ночь и время замирает. */
	public boolean night;
	/** Мета-ивент: сам ничего не делает, а запускает другие ("Хаос", "Дежавю", "Выходной"). */
	public boolean meta;

	public Consumer<Ctx> start = c -> {
	};
	public Consumer<Ctx> end = c -> {
	};
	public final List<Periodic> periodic = new ArrayList<>();

	private EventDef(String id, String name, String desc) {
		this.id = id;
		this.name = name;
		this.desc = desc;
	}

	public static EventDef of(String id, String name, String desc) {
		return new EventDef(id, name, desc);
	}

	public EventDef untilDawn() {
		this.durationTicks = -1;
		return this;
	}

	public EventDef minutes(double m) {
		this.durationTicks = (int) Math.round(m * 60 * 20);
		return this;
	}

	public EventDef weight(int w) {
		this.weight = w;
		return this;
	}

	public EventDef night() {
		this.night = true;
		return this;
	}

	public EventDef meta() {
		this.meta = true;
		return this;
	}

	public EventDef onStart(Consumer<Ctx> fn) {
		this.start = fn;
		return this;
	}

	public EventDef onEnd(Consumer<Ctx> fn) {
		this.end = fn;
		return this;
	}

	/** Выполнять fn каждые "ticks" тиков (20 тиков = 1 секунда). */
	public EventDef every(int ticks, Consumer<Ctx> fn) {
		this.periodic.add(new Periodic(ticks, fn));
		return this;
	}
}

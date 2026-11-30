package ru.dailychaos.events;

import ru.dailychaos.EventDef;

import java.util.List;

/** Мета-ивенты: их логика живёт в EventManager.startMeta. */
public final class EventsSpecial {
	private EventsSpecial() {
	}

	public static void register(List<EventDef> out) {
		out.add(EventDef.of("chaos", "Хаос",
						"Сразу два случайных ивента одновременно.")
				.meta().weight(4));

		out.add(EventDef.of("deja_vu", "Дежавю",
						"Вчерашний ивент возвращается, но вдвое сильнее.")
				.meta().weight(4));

		out.add(EventDef.of("day_off", "Выходной",
						"Сегодня никаких ивентов.")
				.meta().weight(3));
	}
}

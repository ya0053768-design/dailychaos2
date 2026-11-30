package ru.dailychaos;

import net.minecraft.server.MinecraftServer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Запуск обычных команд игры от имени сервера (без вывода в чат админам).
 * Почти все ивенты построены на командах: они переживают переименования внутренних классов между версиями.
 * Если какая-то команда в этой версии игры не сработала - это пишется в лог, игра не падает.
 */
public final class Cmd {
	private Cmd() {
	}

	public static final Logger LOG = LoggerFactory.getLogger("dailychaos");
	private static int reported;

	/**
	 * Выполнить команду (без слэша). Возвращает результат команды или -1 при ошибке.
	 * Для "execute ..." результат узнать нельзя (такие команды в новых версиях требуют контекста выполнения),
	 * поэтому они идут через performPrefixedCommand и возвращают 0.
	 */
	public static int exec(MinecraftServer server, String command) {
		try {
			if (command.startsWith("execute ")) {
				server.getCommands().performPrefixedCommand(
						server.createCommandSourceStack().withSuppressedOutput(), command);
				return 0;
			}
			return server.getCommands().getDispatcher()
					.execute(command, server.createCommandSourceStack().withSuppressedOutput());
		} catch (Exception e) {
			if (reported < 40) {
				reported++;
				LOG.warn("[dailychaos] команда не сработала: /{}  ({})", shorten(command), e.getMessage());
			}
			return -1;
		}
	}

	/** Пробует команды по очереди, пока одна не сработает (на случай разных названий в разных версиях). */
	public static boolean any(MinecraftServer server, String... commands) {
		for (String c : commands) {
			try {
				server.getCommands().getDispatcher()
						.execute(c, server.createCommandSourceStack().withSuppressedOutput());
				return true;
			} catch (Exception ignored) {
				// пробуем следующий вариант
			}
		}
		if (reported < 40) {
			reported++;
			LOG.warn("[dailychaos] ни один вариант команды не сработал: /{}", shorten(commands[0]));
		}
		return false;
	}

	/** Экранирование строки для JSON-текста в командах tellraw/title/bossbar. */
	public static String json(String text, String color) {
		String esc = text.replace("\\", "\\\\").replace("\"", "\\\"");
		return "{\"text\":\"" + esc + "\",\"color\":\"" + color + "\"}";
	}

	private static String shorten(String s) {
		return s.length() > 160 ? s.substring(0, 160) + "..." : s;
	}
}

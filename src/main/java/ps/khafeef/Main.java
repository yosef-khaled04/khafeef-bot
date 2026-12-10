package ps.khafeef;

import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;

public class Main {
    public static void main(String[] args) throws Exception {
        // The token is read from an environment variable, never written in the code.
        String token = System.getenv("BOT_TOKEN");
        if (token == null || token.isBlank()) {
            System.out.println("BOT_TOKEN is missing. Set it first, then run again.");
            return;
        }

        try (TelegramBotsLongPollingApplication app = new TelegramBotsLongPollingApplication()) {
            app.registerBot(token, new KhafeefBot(token));
            System.out.println("Khafeef bot is running... (press Ctrl + C to stop)");
            Thread.currentThread().join();
        }
    }
}

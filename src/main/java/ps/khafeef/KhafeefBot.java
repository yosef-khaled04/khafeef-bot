package ps.khafeef;

import okhttp3.OkHttpClient;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.GetFile;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.methods.send.SendVideo;
import org.telegram.telegrambots.meta.api.objects.InputFile;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.api.objects.message.Message;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.meta.generics.TelegramClient;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

public class KhafeefBot implements LongPollingSingleThreadUpdateConsumer {

    private static final long MAX_BYTES = 20L * 1024 * 1024; // Bot API download limit
    private static final int ATTEMPTS = 3;                    // retries for weak internet
    private final TelegramClient client;

    public KhafeefBot(String token) {
        // Be patient with weak internet: long timeouts + retry on lost connection.
        OkHttpClient http = new OkHttpClient.Builder()
                .connectTimeout(60, TimeUnit.SECONDS)
                .readTimeout(10, TimeUnit.MINUTES)
                .writeTimeout(10, TimeUnit.MINUTES)
                .retryOnConnectionFailure(true)
                .build();
        this.client = new OkHttpTelegramClient(http, token);
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage()) return;
        Message msg = update.getMessage();
        long chatId = msg.getChatId();

        // 1) A video sent as a video
        if (msg.hasVideo()) {
            handleVideo(chatId, msg.getVideo().getFileId(), msg.getVideo().getFileSize());
            return;
        }
        // 2) A video sent as a file
        if (msg.hasDocument() && msg.getDocument().getMimeType() != null
                && msg.getDocument().getMimeType().startsWith("video/")) {
            handleVideo(chatId, msg.getDocument().getFileId(), msg.getDocument().getFileSize());
            return;
        }
        // 3) Text
        if (msg.hasText()) {
            if (msg.getText().equals("/start")) {
                reply(chatId, "أهلاً بك في خفيف ⚡\nابعتلي فيديو المحاضرة، وبرجّعلك نسخة خفيفة.");
            } else {
                reply(chatId, "ابعتلي فيديو المحاضرة 🎥 وبصغّرلك إياه.");
            }
        }
    }

    private void handleVideo(long chatId, String fileId, Long size) {
        if (size != null && size > MAX_BYTES) {
            reply(chatId, "الفيديو أكبر من 20 ميجا، وهاد الحد المؤقت للتجربة. جرّب فيديو أصغر 🙏");
            return;
        }
        reply(chatId, "⏳ وصل الفيديو، جاري التصغير...");

        // Run in the background so the bot keeps answering other people.
        new Thread(() -> {
            File original = null;
            Path light = null;
            try {
                // 1) Download the original from Telegram (with retries)
                org.telegram.telegrambots.meta.api.objects.File tgFile = client.execute(new GetFile(fileId));
                for (int attempt = 1; attempt <= ATTEMPTS && original == null; attempt++) {
                    try {
                        original = client.downloadFile(tgFile);
                    } catch (TelegramApiException e) {
                        System.out.println("Download attempt " + attempt + " failed: " + describe(e));
                        if (attempt == ATTEMPTS) throw e;
                        Thread.sleep(3000);
                    }
                }

                // 2) Make the light version with FFmpeg (same settings as our test)
                light = Files.createTempFile("khafeef-", ".mp4");
                Process p = new ProcessBuilder(
                        "ffmpeg", "-y", "-hide_banner", "-loglevel", "error",
                        "-i", original.getAbsolutePath(),
                        "-vf", "fps=1,scale=-2:720",
                        "-c:v", "libx264", "-preset", "slow", "-crf", "40",
                        "-pix_fmt", "yuv420p", "-g", "120",
                        "-c:a", "aac", "-b:a", "24k", "-ar", "22050", "-ac", "1",
                        "-movflags", "+faststart",
                        light.toString())
                        .redirectErrorStream(true)
                        .start();
                String log = new String(p.getInputStream().readAllBytes());
                if (p.waitFor() != 0) {
                    System.out.println("FFmpeg failed: " + log);
                    reply(chatId, "❌ صار خطأ بالتصغير. جرّب فيديو ثاني.");
                    return;
                }

                double before = original.length() / 1048576.0;
                double after = Files.size(light) / 1048576.0;
                int saved = (int) Math.round((1 - after / before) * 100);

                // 3) Send the light version back (with retries)
                SendVideo video = SendVideo.builder()
                        .chatId(chatId)
                        .video(new InputFile(light.toFile(), "khafeef.mp4"))
                        .supportsStreaming(true)
                        .caption(String.format("✅ النسخة الخفيفة جاهزة\nقبل: %.1f ميجا ← بعد: %.1f ميجا (وفّرنا %d%%)\nاعملها forward لجروب الشعبة 📚",
                                before, after, saved))
                        .build();
                for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
                    try {
                        client.execute(video);
                        System.out.printf("Done: %.1f MB -> %.1f MB (%d%% saved)%n", before, after, saved);
                        break;
                    } catch (TelegramApiException e) {
                        System.out.println("Send attempt " + attempt + " failed: " + describe(e));
                        if (attempt == ATTEMPTS) throw e;
                        Thread.sleep(3000);
                    }
                }
            } catch (Exception e) {
                System.out.println("Error: " + describe(e));
                reply(chatId, "❌ صار خطأ. جرّب مرة ثانية.");
            } finally {
                // Clean up temp files
                try { if (light != null) Files.deleteIfExists(light); } catch (Exception ignored) { }
                if (original != null) original.delete();
            }
        }).start();
    }

    private void reply(long chatId, String text) {
        for (int attempt = 1; attempt <= ATTEMPTS; attempt++) {
            try {
                client.execute(SendMessage.builder().chatId(chatId).text(text).build());
                return;
            } catch (TelegramApiException e) {
                System.out.println("Could not send message (attempt " + attempt + "): " + describe(e));
                try { Thread.sleep(2000); } catch (InterruptedException ignored) { return; }
            }
        }
    }

    // Shows the real reason behind an error (e.g. timeout, connection reset).
    private static String describe(Exception e) {
        Throwable cause = e.getCause();
        return e.getMessage() + (cause != null ? " | cause: " + cause : "");
    }
}
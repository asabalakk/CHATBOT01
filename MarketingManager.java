import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.concurrent.*;

public class MarketingManager {
    private static boolean schedulerStarted = false;
    private static final String BEST_IMG = "marketing_best.png";
    private static final String BEST_CAP = "marketing_caption.txt";
    private static final String CHANNEL_CFG = "marketing_channel.txt";

    // Lưu lại ảnh đẹp nhất vừa vẽ trong ngày để 10h sáng mai tự đăng
    public static void saveBestArtwork(File imgFile, String subjectVi) {
        try {
            if (imgFile != null && imgFile.exists()) {
                Files.copy(imgFile.toPath(), Paths.get(BEST_IMG), StandardCopyOption.REPLACE_EXISTING);
                String title = (subjectVi == null || subjectVi.isEmpty()) ? "Mắt thánh 12 thiên thần" : subjectVi;
                title = title.substring(0, 1).toUpperCase() + title.substring(1);
                String caption = "✨ " + title + ", đặt làm ib em ❤️\n🎨 Thiết kế độc quyền theo yêu cầu — Nhận làm nhanh gọn, chỉnh sửa tận tâm!";
                Files.write(Paths.get(BEST_CAP), caption.getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {}
    }

    // Tự trả lời bình luận trên kênh/nhóm
    public static String checkCommentReply(String chatId, String rawText) {
        // Nếu là tin nhắn trong nhóm/kênh (chatId âm) và khách hỏi giá/khen/xin đặt
        if (chatId != null && chatId.startsWith("-")) {
            String norm = VietnameseNormalizer.normalize(rawText);
            if (norm.contains("bao nhiêu") || norm.contains("giá") || norm.contains("đặt")
                    || norm.contains("đẹp") || norm.contains("ib") || norm.contains("làm")) {
                return "Dạ ib em ạ";
            }
        }
        return null;
    }

    // Lệnh /dangbai hoặc tự động đăng lúc 10h sáng
    public static String publishPostNow(String botToken, String adminChatId) {
        try {
            File img = new File(BEST_IMG);
            String caption = Files.exists(Paths.get(BEST_CAP))
                    ? Files.readString(Paths.get(BEST_CAP), StandardCharsets.UTF_8)
                    : "✨ Mắt thánh 12 thiên thần, đặt làm ib em ❤️";

            // Kiểm tra xem Sếp có cấu hình ID Kênh trong marketing_channel.txt không, nếu chưa thì đăng thẳng cho Sếp
            String targetChat = adminChatId;
            if (Files.exists(Paths.get(CHANNEL_CFG))) {
                String ch = Files.readString(Paths.get(CHANNEL_CFG), StandardCharsets.UTF_8).trim();
                if (!ch.isEmpty()) targetChat = ch;
            }

            if (img.exists()) {
                PostcardMaker.sendTelegramPhoto(botToken, targetChat, img, caption);
                return "📣 *ĐÃ ĐĂNG BÀI MARKETING THÀNH CÔNG!* (Đích đến: `" + targetChat + "`)";
            } else {
                ChatBot.sendTelegramMessage(botToken, targetChat, caption);
                return "📣 Đã đăng bài viết mẫu (chưa có ảnh lưu sẵn hôm qua, Sếp vẽ 1 tấm là mai tự có ảnh kèm theo!).";
            }
        } catch (Exception e) {
            return "❌ Lỗi đăng bài Marketing: " + e.getMessage();
        }
    }

    public static synchronized void start10AMScheduler(String botToken, String adminChatId) {
        if (schedulerStarted) return;
        schedulerStarted = true;

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Marketing-10AM-Scheduler");
            t.setDaemon(true);
            return t;
        });

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next10AM = now.withHour(10).withMinute(0).withSecond(0).withNano(0);
        if (!now.isBefore(next10AM)) next10AM = next10AM.plusDays(1);
        long initialDelaySec = Duration.between(now, next10AM).getSeconds();
        long oneDaySec = TimeUnit.DAYS.toSeconds(1);

        scheduler.scheduleAtFixedRate(() -> {
            try {
                publishPostNow(botToken, adminChatId);
            } catch (Exception e) {
                System.err.println("Lỗi Marketing 10AM: " + e.getMessage());
            }
        }, initialDelaySec, oneDaySec, TimeUnit.SECONDS);

        System.out.println("✅ Đã bật lịch Marketing tự động lúc 10:00 sáng mỗi ngày!");
    }
}

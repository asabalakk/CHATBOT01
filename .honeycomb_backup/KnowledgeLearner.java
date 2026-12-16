import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public class KnowledgeLearner {
    private static boolean schedulerStarted = false;

    // Lệnh /hoc [nội dung hoặc tên file]: Tự động học kiến thức mới vào kienthuc.txt
    public static String learnNewKnowledge(String inputTopicOrText) {
        String clean = inputTopicOrText.trim();
        if (clean.isEmpty()) {
            return "⚠️ Cú pháp: `/hoc [kiến thức mới]` hoặc `/hoc ten_file.txt`\nVí dụ: `/hoc Khách hỏi ship: Miễn phí gửi file gốc chất lượng cao qua Telegram.`";
        }

        if ("BLOCK_BAD".equals(ForgetFilter.validateBeforeLearn(clean, ""))) {
            return "🛡️ Bộ lọc ForgetFilter đã từ chối học nội dung không phù hợp.";
        }

        try {
            // Nếu Sếp truyền tên 1 file .txt có sẵn trên Termux -> Đọc toàn bộ file đó nạp vào thư viện
            File maybeFile = new File(clean.replace(" ", "_") + (clean.endsWith(".txt") ? "" : ".txt"));
            File exactFile = new File(clean);
            File targetFile = exactFile.exists() ? exactFile : (maybeFile.exists() ? maybeFile : null);

            if (targetFile != null) {
                List<String> lines = Files.readAllLines(targetFile.toPath(), StandardCharsets.UTF_8);
                int added = 0;
                String currentKt = Files.exists(Paths.get(KnowledgeBase.KNOWLEDGE_FILE))
                        ? Files.readString(Paths.get(KnowledgeBase.KNOWLEDGE_FILE), StandardCharsets.UTF_8) : "";
                StringBuilder sb = new StringBuilder("\n[BAN_HANG]\n");
                for (String l : lines) {
                    if (!l.trim().isEmpty() && !currentKt.contains(l.trim())) {
                        sb.append(l.trim()).append("\n");
                        added++;
                    }
                }
                Files.write(Paths.get(KnowledgeBase.KNOWLEDGE_FILE), sb.toString().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
                return "📖 Đã đọc xong sách *" + targetFile.getName() + "* và nạp thêm *" + added + " kiến thức mới* vào Thư Viện!";
            }

            // Nếu Sếp gõ trực tiếp kiến thức -> Phân loại ngăn tự động và lưu vào kienthuc.txt
            String norm = VietnameseNormalizer.normalize(clean);
            String compartment = "[BAN_HANG]";
            if (norm.contains("mắt thánh") || norm.contains("vẽ") || norm.contains("thiên thần") || norm.contains("laser")) {
                compartment = "[VE_ANH]";
            } else if (norm.contains("bot") || norm.contains("test") || norm.contains("sao lưu") || norm.contains("từ điển")) {
                compartment = "[CHATBOT]";
            } else if (norm.contains("giờ") || norm.contains("đăng bài") || norm.contains("khách cũ") || norm.contains("caption")) {
                compartment = "[DOI_SONG]";
            }

            String entry = "\n" + compartment + "\n" + clean + "\n";
            Files.write(Paths.get(KnowledgeBase.KNOWLEDGE_FILE), entry.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            LearningMemory.recordLearnedWord(clean.length() > 25 ? clean.substring(0, 25) + "..." : clean, "Kiến thức ngăn " + compartment, "Sếp_Dạy");
            return "✅ *Não Mẹ đã học thuộc & xếp vào ngăn " + compartment + ":*\n_\"" + clean + "\"_";
        } catch (Exception e) {
            return "❌ Lỗi khi học kiến thức: " + e.getMessage();
        }
    }

    // Lịch tự động đọc lại sách & tự học mỗi tối lúc 22:30 (trước giờ sao lưu 23:00)
    public static synchronized void startNightlyLearningScheduler(String botToken, String adminChatId) {
        if (schedulerStarted) return;
        schedulerStarted = true;

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Nightly-Knowledge-Learner");
            t.setDaemon(true);
            return t;
        });

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime nextRun = now.withHour(22).withMinute(30).withSecond(0).withNano(0);
        if (!now.isBefore(nextRun)) nextRun = nextRun.plusDays(1);
        long initialDelaySec = Duration.between(now, nextRun).getSeconds();

        scheduler.scheduleAtFixedRate(() -> {
            try {
                AutoLearn.runNightlyAutoLearnFromLogs();
            } catch (Exception ignored) {}
        }, initialDelaySec, TimeUnit.DAYS.toSeconds(1), TimeUnit.SECONDS);
    }
}

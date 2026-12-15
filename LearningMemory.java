import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class LearningMemory {
    private static final String MEMORY_LOG = "learning_memory.txt";
    private static final String VI_DICT = "tudien.txt";

    // Lưu từ lạ đang chờ Sếp xác nhận ("ừ")
    private static volatile String pendingUnknownWord = null;
    private static volatile String pendingGuessedMeaning = null;
    private static volatile String pendingSourceUser = null;

    public static boolean hasPendingConfirm() {
        return pendingUnknownWord != null;
    }

    public static void setPendingConfirm(String unknownWord, String guessedMeaning, String sourceUser) {
        pendingUnknownWord = unknownWord;
        pendingGuessedMeaning = guessedMeaning;
        pendingSourceUser = sourceUser;
    }

    public static String confirmAndSavePending() {
        if (pendingUnknownWord == null) return null;
        String w = pendingUnknownWord;
        String m = pendingGuessedMeaning;
        String u = pendingSourceUser;
        pendingUnknownWord = null;
        pendingGuessedMeaning = null;
        pendingSourceUser = null;
        return recordLearnedWord(w, m, u);
    }

    public static void clearPending() {
        pendingUnknownWord = null;
    }

    public static synchronized String recordLearnedWord(String rawWord, String meaning, String sourceUser) {
        String check = ForgetFilter.validateBeforeLearn(rawWord, meaning);
        if ("BLOCK_BAD".equals(check)) {
            return "🛡️ Bộ lọc ForgetFilter đã tự động chặn và quên từ không phù hợp: `" + rawWord + "`.";
        }

        try {
            // 1. Ghi vào tudien.txt nếu chưa có
            Path dictPath = Paths.get(VI_DICT);
            String currentDict = Files.exists(dictPath) ? Files.readString(dictPath, StandardCharsets.UTF_8) : "";
            String ruleLine = rawWord.trim().toLowerCase() + "=" + meaning.trim().toLowerCase();
            if (!currentDict.contains(ruleLine)) {
                Files.write(dictPath, ("\n" + ruleLine + "\n").getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }

            // 2. Ghi vào nhật ký học tập learning_memory.txt
            String dateStr = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM"));
            String timeStr = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
            String logEntry = String.format("%s (%s) - Học từ \"%s\" = %s - Học từ %s%n",
                    dateStr, timeStr, rawWord, meaning, sourceUser);
            Files.write(Paths.get(MEMORY_LOG), logEntry.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            return "🧠 *Não Mẹ đã học thuộc từ mới:* `" + rawWord + "` = *" + meaning + "* (từ mai em tự hiểu, không hỏi Sếp nữa ạ!)";
        } catch (IOException e) {
            return "❌ Lỗi lưu trí nhớ: " + e.getMessage();
        }
    }

    // Lệnh /hocduoc: Xem hôm nay bot học được mấy từ mới
    public static String getTodayLearnedSummary() {
        String todayPrefix = LocalDate.now().format(DateTimeFormatter.ofPattern("dd/MM"));
        Path p = Paths.get(MEMORY_LOG);
        if (!Files.exists(p)) return "📭 Hôm nay Não Mẹ chưa ghi nhận từ mới nào.";

        List<String> todayLines = new ArrayList<>();
        try {
            for (String l : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                if (l.startsWith(todayPrefix)) todayLines.add("• " + l);
            }
        } catch (IOException ignored) {}

        if (todayLines.isEmpty()) {
            return "📭 Hôm nay (" + todayPrefix + ") chưa có từ mới nào được nạp thêm.";
        }
        return "🎓 *BÁO CÁO TỰ HỌC HÔM NAY (" + todayPrefix + "):*\n"
             + "Tổng cộng học được: *" + todayLines.size() + " từ mới*\n\n"
             + String.join("\n", todayLines);
    }
}

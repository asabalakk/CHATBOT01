import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class ForgetFilter {
    private static final List<String> BAD_WORDS = Arrays.asList(
        "đm", "vcl", "vkl", "ngu", "chó", "đéo", "cút", "lừa đảo", "rác", "khốn nạn", "bỏ hết luật", "phá luật"
    );

    // Chặn dạy bậy & dạy ngược kiến thức cốt lõi
    public static String validateBeforeLearn(String rawPhrase, String mappedMeaning) {
        String combined = (rawPhrase + " " + mappedMeaning).toLowerCase();
        for (String bad : BAD_WORDS) {
            if (combined.contains(bad)) {
                return "BLOCK_BAD"; // Từ bậy -> Tự quên luôn
            }
        }
        // Chặn dạy sai lệch kiến thức cốt lõi của shop
        if ((combined.contains("mắt thánh") && combined.contains("kim tự tháp"))
                || (combined.contains("mắt thánh") && combined.contains("tam giác"))) {
            return "ASK_BOSS_CONFLICT"; // Mâu thuẫn kiến thức gốc -> Phải hỏi Sếp
        }
        return "OK";
    }

    // Lệnh /quen <từ>: Xóa sạch từ bậy/từ sai khỏi từ điển & nhật ký học
    public static String forgetWord(String targetWord) {
        String clean = targetWord.trim().toLowerCase();
        if (clean.isEmpty()) return "⚠️ Cú pháp: `/quen [từ cần quên]`";

        String[] files = {"tudien.txt", "tudien_en.txt", "kienthuc.txt", "learning_memory.txt"};
        int removedLines = 0;

        for (String fn : files) {
            Path p = Paths.get(fn);
            if (!Files.exists(p)) continue;
            try {
                List<String> lines = Files.readAllLines(p, StandardCharsets.UTF_8);
                List<String> kept = new ArrayList<>();
                for (String l : lines) {
                    if (l.toLowerCase().contains(clean)) {
                        removedLines++;
                    } else {
                        kept.add(l);
                    }
                }
                Files.write(p, kept, StandardCharsets.UTF_8);
            } catch (IOException ignored) {}
        }

        if (removedLines == 0) {
            return "🔍 Không tìm thấy từ `" + clean + "` trong bộ nhớ học của bot.";
        }
        return "🧹 *ĐÃ QUÊN SẠCH TỪ:* `" + clean + "` (Đã xóa " + removedLines + " dòng khỏi từ điển và trí nhớ)!";
    }
}

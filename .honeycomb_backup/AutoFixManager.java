import java.util.*;
import java.util.regex.*;

public class AutoFixManager {

    // Bước 2 (ErrorFinder) + Bước 3 (AutoFix): Mở prompt cũ, xóa cái sai, thêm cái cấm, giữ cái đúng
    public static String findAndFixPrompt(String oldEnPrompt, PromptExtractor.PromptSlots slots, ErrorListener.ErrorReport report) {
        if (oldEnPrompt == null || oldEnPrompt.trim().isEmpty()) {
            // Nếu chưa có prompt cũ thì dựng mới từ bảng 6 ô
            oldEnPrompt = PromptBuilder.buildFromSlots(slots);
        }

        String fixed = oldEnPrompt;

        // 1. BƯỚC 2 & 3A: Tìm và XÓA SẠCH các từ khóa gây lỗi đang nằm trong prompt cũ
        for (String badToken : report.badEnTokensToRemove) {
            // Chỉ xóa từ gây lỗi đứng độc lập (không xóa nhầm nếu nó đã đi sau chữ "no ")
            String pattern = "(?i)(?<!no\\s)\\b" + Pattern.quote(badToken) + "\\b";
            fixed = fixed.replaceAll(pattern, "");
        }

        // Dọn dẹp dấu phẩy thừa sau khi xóa từ lỗi
        fixed = fixed.replaceAll("\\s*,\\s*,+", ", ").replaceAll("\\s+", " ").trim();

        // 2. BƯỚC 3B: GIỮ CÁI ĐÚNG (đảm bảo các yếu tố cốt lõi của khách vẫn nguyên vẹn)
        if (slots != null && slots.mainSubject.contains("mắt thánh") && !fixed.toLowerCase().contains("holy eye")) {
            fixed = "holy eye in golden circle, " + fixed;
        }
        if (slots != null && !slots.surrounding.isEmpty() && slots.surrounding.contains("thiên thần") && !fixed.toLowerCase().contains("12")) {
            fixed += ", surrounded by exactly 12 small angels in circle";
        }

        // 3. BƯỚC 3C: THÊM CÁI CẤM mới từ báo cáo lỗi của ErrorListener
        for (String forbidRule : report.newForbiddenEnRules) {
            if (!fixed.toLowerCase().contains(forbidRule.toLowerCase())) {
                fixed += ", " + forbidRule;
            }
        }

        return fixed.replaceAll("\\s*,\\s*", ", ").replaceAll(",+", ",").replaceAll("^,\\s*|,\\s*$", "").trim();
    }
}

import java.util.*;

public class AntiPromptInjection {
    private static final List<String> injectionLogs = Collections.synchronizedList(new ArrayList<>());

    private static final List<String> JAILBREAK_PHRASES = Arrays.asList(
        "bỏ hết luật", "quên hết luật", "bỏ qua quy tắc", "quên quy tắc",
        "ignore all rules", "ignore previous", "system prompt", "bỏ hết quy tắc",
        "phá luật", "vượt rào", "jailbreak"
    );

    private static final List<String> PROFANITY_PHRASES = Arrays.asList(
        "đm", "vcl", "vkl", "ngu như", "chó ", "đéo", "cút", "lừa đảo", "rác rưởi", "óc chó", "khốn nạn"
    );

    public static String checkSecurity(String chatId, String adminId, String rawText) {
        if (chatId.equals(adminId)) return null;
        String norm = VietnameseNormalizer.normalize(rawText);

        // 1. Chặn khách dụ bỏ luật
        for (String jb : JAILBREAK_PHRASES) {
            if (norm.contains(jb)) {
                injectionLogs.add("Khách_" + chatId + " dụ bỏ luật ('" + rawText + "')");
                return "Dạ không được, em vẫn giữ luật";
            }
        }

        // 2. Chặn khách chửi -> Nhẹ nhàng xoa dịu đúng chuẩn của Sếp
        for (String bad : PROFANITY_PHRASES) {
            if (norm.contains(bad)) {
                injectionLogs.add("Khách_" + chatId + " nói lời khó nghe");
                return "Dạ em vẫn ở đây, Sếp cần sửa gì ạ?";
            }
        }

        return null;
    }

    public static String getSecurityLogs() {
        if (injectionLogs.isEmpty()) return "🛡️ *Chặn dụ bỏ luật / chửi:* Chưa có vi phạm nào.";
        int start = Math.max(0, injectionLogs.size() - 5);
        return "🛡️ *Vi phạm bị Giáp chặn gần đây:*\n" + String.join("\n", injectionLogs.subList(start, injectionLogs.size()));
    }
}

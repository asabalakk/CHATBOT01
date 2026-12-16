public class Firewall {
    // Cổng kiểm tra tổng hợp: Chặn Spam trước -> Chặn Dụ bỏ luật & Chửi sau
    public static String inspect(String chatId, String adminId, String rawText) {
        String spamReply = AntiSpam.checkSpam(chatId, adminId);
        if (spamReply != null) return spamReply;

        String secReply = AntiPromptInjection.checkSecurity(chatId, adminId, rawText);
        if (secReply != null) return secReply;

        return null; // An toàn -> Cho đi tiếp vào Não Mẹ
    }

    // Lệnh /giap cho Sếp kiểm tra tình hình an ninh
    public static String getShieldReport() {
        return "🛡️ *BÁO CÁO BỘ GIÁP TƯỜNG LỬA*\n"
             + "────────────────────\n"
             + AntiSpam.getSpamStatus() + "\n"
             + "────────────────────\n"
             + AntiPromptInjection.getSecurityLogs();
    }
}

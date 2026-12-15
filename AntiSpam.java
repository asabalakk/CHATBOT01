import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class AntiSpam {
    private static final Map<String, List<Long>> msgTimestamps = new ConcurrentHashMap<>();
    private static final Map<String, Long> blockedUntilMap = new ConcurrentHashMap<>();
    private static final List<String> spamLogs = Collections.synchronizedList(new ArrayList<>());

    // Kiểm tra spam: 10 tin / 1 phút -> Khóa 5 phút, tự mở lại
    public static String checkSpam(String chatId, String adminId) {
        if (chatId.equals(adminId)) return null; // Không bao giờ khóa Sếp

        long now = System.currentTimeMillis();
        Long blockedUntil = blockedUntilMap.get(chatId);
        if (blockedUntil != null) {
            if (now < blockedUntil) {
                long remainSec = (blockedUntil - now) / 1000;
                return "⏳ Bạn đang gửi tin quá nhanh. Hệ thống tạm khóa chống spam, vui lòng thử lại sau " + remainSec + " giây nữa nhé!";
            } else {
                blockedUntilMap.remove(chatId); // Hết 5 phút -> Tự mở lại
            }
        }

        List<Long> times = msgTimestamps.computeIfAbsent(chatId, k -> Collections.synchronizedList(new ArrayList<>()));
        synchronized (times) {
            times.removeIf(t -> (now - t) > 60_000L); // Chỉ giữ các tin trong 60 giây gần nhất
            times.add(now);
            if (times.size() >= 10) {
                blockedUntilMap.put(chatId, now + 5 * 60_000L); // Khóa 5 phút
                times.clear();
                spamLogs.add("Khách_" + chatId + " (bị khóa 5 phút do gửi >= 10 tin/phút)");
                return "🛡️ Hệ thống tạm khóa 5 phút do bạn gửi 10 tin liên tục trong 1 phút. Sau 5 phút sẽ tự mở lại ạ!";
            }
        }
        return null;
    }

    public static String getSpamStatus() {
        long now = System.currentTimeMillis();
        List<String> activeBlocks = new ArrayList<>();
        for (Map.Entry<String, Long> e : blockedUntilMap.entrySet()) {
            if (now < e.getValue()) {
                activeBlocks.add("• Khách_" + e.getKey() + " (còn " + ((e.getValue() - now) / 1000) + "s)");
            }
        }
        StringBuilder sb = new StringBuilder();
        sb.append("🚫 *Đang bị khóa tạm thời (5p):* ").append(activeBlocks.isEmpty() ? "Không có ai" : "\n" + String.join("\n", activeBlocks)).append("\n");
        if (!spamLogs.isEmpty()) {
            int start = Math.max(0, spamLogs.size() - 5);
            sb.append("📜 *Lịch sử spam gần đây:*\n").append(String.join("\n", spamLogs.subList(start, spamLogs.size())));
        }
        return sb.toString();
    }
}

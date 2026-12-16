import java.util.concurrent.ConcurrentHashMap;

public class QualitySelector {
    // Mặc định mức 2 (Nét căng) cho mỗi chatId
    private static final ConcurrentHashMap<Long, Integer> userQuality = new ConcurrentHashMap<>();
    private static boolean adminAutoRetouch = true;

    public static void setQuality(long chatId, int level) {
        if (level >= 1 && level <= 3) {
            userQuality.put(chatId, level);
        }
    }

    public static int getQuality(long chatId) {
        return userQuality.getOrDefault(chatId, 2);
    }

    public static String getQualityLabelVi(long chatId) {
        int q = getQuality(chatId);
        switch (q) {
            case 1: return "Mức 1 - Nét vừa";
            case 3: return "Mức 3 - Siêu nét 8K";
            default: return "Mức 2 - Nét căng (Mặc định)";
        }
    }

    public static String getQualityLabelEn(long chatId) {
        int q = getQuality(chatId);
        switch (q) {
            case 1: return "Level 1 - Standard Sharp";
            case 3: return "Level 3 - 8K Ultra Sharp";
            default: return "Level 2 - High Sharp (Default)";
        }
    }

    public static boolean isAdminAutoRetouch() {
        return adminAutoRetouch;
    }

    public static boolean toggleAdminAutoRetouch() {
        adminAutoRetouch = !adminAutoRetouch;
        return adminAutoRetouch;
    }
}

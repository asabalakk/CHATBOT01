import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class KnowledgeBase {
    public static final String KNOWLEDGE_FILE = "kienthuc.txt";

    // Đọc toàn bộ 4 ngăn kiến thức từ kienthuc.txt
    public static Map<String, List<String>> load4Compartments() {
        Map<String, List<String>> compartments = new LinkedHashMap<>();
        compartments.put("VE_ANH", new ArrayList<>());
        compartments.put("BAN_HANG", new ArrayList<>());
        compartments.put("CHATBOT", new ArrayList<>());
        compartments.put("DOI_SONG", new ArrayList<>());

        Path p = Paths.get(KNOWLEDGE_FILE);
        if (!Files.exists(p)) return compartments;

        String currentSection = "BAN_HANG";
        try {
            for (String rawLine : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                String line = rawLine.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                if (line.startsWith("[") && line.endsWith("]")) {
                    String sec = line.substring(1, line.length() - 1).toUpperCase();
                    compartments.putIfAbsent(sec, new ArrayList<>());
                    currentSection = sec;
                } else {
                    compartments.get(currentSection).add(line);
                }
            }
        } catch (IOException ignored) {}
        return compartments;
    }

    public static String getStatsSummary() {
        Map<String, List<String>> map = load4Compartments();
        int total = 0;
        for (List<String> l : map.values()) total += l.size();

        return "📚 *THƯ VIỆN KIẾN THỨC NÃO MẸ (4 NGĂN)*\n"
             + "• 🎨 Ngăn Vẽ Ảnh: *" + map.getOrDefault("VE_ANH", Collections.emptyList()).size() + " mục*\n"
             + "• 💰 Ngăn Bán Hàng: *" + map.getOrDefault("BAN_HANG", Collections.emptyList()).size() + " mục*\n"
             + "• 🤖 Ngăn Chatbot: *" + map.getOrDefault("CHATBOT", Collections.emptyList()).size() + " mục*\n"
             + "• 🌟 Ngăn Đời Sống: *" + map.getOrDefault("DOI_SONG", Collections.emptyList()).size() + " mục*\n"
             + "────────────────────\n"
             + "🧠 *Tổng cộng đã thuộc:* *" + total + " kiến thức*\n"
             + "💡 Sếp gõ `/hoi [câu hỏi]` để hỏi bất cứ điều gì, hoặc `/hoc [kiến thức mới]` để nạp thêm!";
    }
}

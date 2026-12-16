import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MemoryManager {
    private static final String FEEDBACK_LOG = "feedback_log.txt";
    private static final String EN_DICT_FILE = "tudien_en.txt";

    // Lưu lịch sử prompt Anh gần nhất theo chatId để AutoFixManager mở ra soi lỗi
    private static final Map<String, String> lastFixedEnPromptMap = new ConcurrentHashMap<>();

    public static String getAutoFixClosingQuestion() {
        return "Sếp coi đỡ chưa?";
    }

    public static void updateLastEnPrompt(String chatId, String enPrompt) {
        if (chatId != null && enPrompt != null) {
            lastFixedEnPromptMap.put(chatId, enPrompt);
        }
    }

    public static String getLastEnPrompt(String chatId) {
        return lastFixedEnPromptMap.get(chatId);
    }

    // Tự động ghi log & cập nhật luật cấm vĩnh viễn vào tudien_en.txt
    public static void rememberAndLearn(PromptExtractor.PromptSlots slots, ErrorListener.ErrorReport report, String newFixedEnPrompt) {
        try {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String subject = (slots != null && !slots.mainSubject.isEmpty()) ? slots.mainSubject : "ảnh trước đó";
            String issuesStr = String.join(", ", report.detectedIssues);
            String rulesStr = String.join(", ", report.newForbiddenEnRules);

            // 1. Ghi vô feedback_log.txt theo đúng format Sếp muốn
            String logEntry = String.format("[%s] Chủ đề: %s | Khách chê: '%s' (%s) -> Đã tự sửa thành: %s%n",
                    time, subject, report.rawComplaintVi, issuesStr, rulesStr);
            Files.write(Paths.get(FEEDBACK_LOG), logEntry.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            // 2. Tự động ghi vô tudien_en.txt để lần sau tự cấm luôn, không cần khách chê nữa
            Path dictPath = Paths.get(EN_DICT_FILE);
            String currentDict = Files.exists(dictPath) ? Files.readString(dictPath, StandardCharsets.UTF_8) : "";
            StringBuilder newRulesToAppend = new StringBuilder();

            if (slots != null) {
                // Nếu khách có bố cục vòng tròn và từng bị lỗi tam giác/kim tự tháp -> gắn chặt vào từ khóa "vòng tròn"
                if ("vòng tròn".equals(slots.layout) && rulesStr.contains("no pyramid")) {
                    String circleRule = "NE:vòng tròn=no triangle, no pyramid";
                    if (!currentDict.contains(circleRule)) {
                        newRulesToAppend.append(circleRule).append("\n");
                    }
                }
                // Gắn luật cấm trực tiếp vào chủ thể chính (VD: NE:mắt thánh=no laser beams)
                if (!slots.mainSubject.isEmpty() && !rulesStr.isEmpty()) {
                    String[] words = slots.mainSubject.split("\\s+");
                    String keySubj = words.length >= 2 ? words[0] + " " + words[1] : slots.mainSubject;
                    String subjRule = "NE:" + keySubj + "=" + rulesStr;
                    if (!currentDict.contains(subjRule)) {
                        newRulesToAppend.append(subjRule).append("\n");
                    }
                }
            }

            if (newRulesToAppend.length() > 0) {
                Files.write(dictPath, newRulesToAppend.toString().getBytes(StandardCharsets.UTF_8),
                        StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            }
        } catch (IOException ignored) {}
    }
}

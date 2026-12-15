import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class CustomerFeedbackManager {
    private static final String FEEDBACK_LOG = "feedback_log.txt";
    private static final String EN_DICT_FILE = "tudien_en.txt";

    // Lưu lịch sử prompt gần nhất theo từng chatId của khách
    private static final Map<String, String> lastViSubjectMap = new ConcurrentHashMap<>();
    private static final Map<String, String> lastEnPromptMap = new ConcurrentHashMap<>();

    // Câu chốt chuẩn sau khi gửi ảnh
    public static String getClosingQuestion() {
        return "Sếp thấy được chưa, sửa chỗ nào?";
    }

    // Lưu lại thông tin bức ảnh vừa vẽ cho khách
    public static void saveSession(String chatId, String cleanViSubject, String finalEnPrompt) {
        lastViSubjectMap.put(chatId, cleanViSubject);
        lastEnPromptMap.put(chatId, finalEnPrompt);
    }

    public static boolean hasPreviousImage(String chatId) {
        return lastEnPromptMap.containsKey(chatId);
    }

    // Xử lý khi khách yêu cầu SỬA LẠI (GĐ 2 -> EDIT_IMAGE)
    public static String buildEditedPrompt(String chatId, String rawEditRequest) {
        String normEdit = VietnameseNormalizer.normalize(rawEditRequest);
        String prevEn = lastEnPromptMap.get(chatId);
        String prevSubject = lastViSubjectMap.getOrDefault(chatId, "");

        // Tự động ghi nhận câu chê để học cho lần sau
        learnFromComplaint(prevSubject, normEdit);

        if (prevEn == null || prevEn.isEmpty()) {
            // Nếu khách chưa có ảnh cũ thì chuyển sang vẽ mới
            return PromptTranslator.translateAndBuild(rawEditRequest);
        }

        // Dịch phần yêu cầu chỉnh sửa sang tiếng Anh và ghép vào prompt cũ
        String cleanEditVi = normEdit.replaceAll("^(chỉnh lại|sửa lại|làm lại|vẽ lại|lại đi)[,\\s]*", "")
                .replaceAll("[,\\s]*(đi|quá|nhé|nha)$", "").trim();
        String editInstructionEn = PromptTranslator.translateAndBuild(cleanEditVi)
                .replaceAll(",\\s*(epic wide-angle|wearing modest|wildlife photography|botanical photography|product photography).*$", "").trim();

        String updatedEn = prevEn + ", adjustment: " + editInstructionEn;
        lastEnPromptMap.put(chatId, updatedEn);
        return updatedEn;
    }

    // Ghi log câu khách chê & tự động cập nhật luật né lỗi vào tudien_en.txt
    public static void learnFromComplaint(String subjectVi, String complaintVi) {
        try {
            String time = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
            String logLine = String.format("[%s] Chủ đề: '%s' | Khách góp ý/chê: '%s'%n", time, subjectVi, complaintVi);
            Files.write(Paths.get(FEEDBACK_LOG), logLine.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);

            // Tự động ánh xạ một số lỗi phổ biến vào từ điển né lỗi
            if (!subjectVi.isEmpty() && Files.exists(Paths.get(EN_DICT_FILE))) {
                String autoNeg = "";
                if (complaintVi.contains("kim tự tháp")) autoNeg = "no pyramid, no triangle";
                else if (complaintVi.contains("tia laser")) autoNeg = "no laser beams";
                else if (complaintVi.contains("chọc") || complaintVi.contains("nhọn")) autoNeg = "soft rounded edges, no sharp spikes";

                if (!autoNeg.isEmpty()) {
                    // Lấy 2 từ đầu của chủ đề làm từ khóa nhận diện
                    String[] words = subjectVi.split("\\s+");
                    String keyTopic = words.length >= 2 ? words[0] + " " + words[1] : subjectVi;
                    String newRule = "NE:" + keyTopic + "=" + autoNeg + "\n";
                    String currentDict = Files.readString(Paths.get(EN_DICT_FILE), StandardCharsets.UTF_8);
                    if (!currentDict.contains(newRule.trim())) {
                        Files.write(Paths.get(EN_DICT_FILE), newRule.getBytes(StandardCharsets.UTF_8), StandardOpenOption.APPEND);
                    }
                }
            }
        } catch (IOException ignored) {}
    }

    // Chạy test toàn bộ luồng từ GĐ 1 -> GĐ 5
    public static void main(String[] args) {
        String testUser = "khach_001";

        System.out.println("=== BƯỚC 1: KHÁCH ĐẶT VẼ MỚI (KHÔNG DẤU) ===");
        String req1 = "tao anh mat thanh 12 thien than xung quanh";
        if (IntentParser.parse(req1) == IntentParser.Intent.NEW_IMAGE) {
            String norm1 = VietnameseNormalizer.normalize(req1);
            String en1 = PromptTranslator.translateAndBuild(req1);
            saveSession(testUser, "mắt thánh 12 thiên thần", en1);
            System.out.println("Prompt gửi vẽ : " + en1);
            System.out.println("Bot chốt khách: " + getClosingQuestion());
        }

        System.out.println("\n=== BƯỚC 2: KHÁCH CHÊ & YÊU CẦU SỬA LẠI ===");
        String req2 = "chinh lai di, giong kim tu thap qua, bo tia laze di";
        if (IntentParser.parse(req2) == IntentParser.Intent.EDIT_IMAGE) {
            String en2 = buildEditedPrompt(testUser, req2);
            System.out.println("Prompt sửa ảnh: " + en2);
            System.out.println("Bot chốt khách: " + getClosingQuestion());
        }
    }
}

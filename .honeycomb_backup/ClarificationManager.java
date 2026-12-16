import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class ClarificationManager {
    // Lưu trạng thái khách đang được bot hỏi lại để chờ câu trả lời
    private static final Set<String> waitingClarificationUsers = ConcurrentHashMap.newKeySet();

    public static boolean isWaitingForAnswer(String chatId) {
        return waitingClarificationUsers.contains(chatId);
    }

    public static void clearWaiting(String chatId) {
        waitingClarificationUsers.remove(chatId);
    }

    // Kiểm tra bảng 6 ô, nếu thiếu thông tin cốt lõi thì trả về 1 câu hỏi (trả về null nếu đã đủ)
    public static String checkAndGetQuestion(String chatId, PromptExtractor.PromptSlots slots) {
        // Nếu đã hỏi 1 lần rồi thì không hỏi lần 2 (tránh làm khách quạo)
        if (waitingClarificationUsers.contains(chatId)) {
            waitingClarificationUsers.remove(chatId);
            return null;
        }

        // Trường hợp 1: Có số lượng xung quanh nhưng chưa rõ là vật gì (VD: "mắt thánh 12 xung quanh")
        if (!slots.quantity.isEmpty() && slots.surrounding.isEmpty()) {
            waitingClarificationUsers.add(chatId);
            return "❓ " + slots.quantity + " xung quanh là " + slots.quantity + " thiên thần hay " + slots.quantity + " cái cánh vậy Sếp?";
        }

        // Trường hợp 2: Chưa xác định được chủ thể chính
        if (slots.mainSubject.isEmpty() || slots.mainSubject.length() < 2) {
            waitingClarificationUsers.add(chatId);
            return "❓ Sếp muốn vẽ chủ thể chính là gì (VD: mắt thánh, cô gái, phong cảnh...) và theo phong cách hiền hòa hay uy nghiêm ạ?";
        }

        return null; // Đã đủ thông tin để ráp prompt!
    }
}

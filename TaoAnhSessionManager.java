import java.util.concurrent.ConcurrentHashMap;

public class TaoAnhSessionManager {

    public static class Session {
        public PromptRouter.ParsedRequest parsed;
        public int step; // 1 = chờ chọn Góc, 2 = chờ chọn Thế
        public String chosenAngle;
        public String chosenPose;

        public Session(PromptRouter.ParsedRequest parsed) {
            this.parsed = parsed;
            this.step = 1;
        }
    }

    // Lưu phiên tạm theo chatId, vẽ xong là remove ngay để không bao giờ dính ảnh cũ
    private static final ConcurrentHashMap<String, Session> ACTIVE_SESSIONS = new ConcurrentHashMap<>();

    public static boolean hasActiveSession(String chatId) {
        return ACTIVE_SESSIONS.containsKey(chatId);
    }

    public static void clearSession(String chatId) {
        ACTIVE_SESSIONS.remove(chatId);
    }

    // Khởi tạo phiên mới hoàn toàn khi khách gõ /taoanh
    public static String startNewSession(String chatId, String rawPrompt) {
        ACTIVE_SESSIONS.remove(chatId);

        if (rawPrompt == null || rawPrompt.trim().isEmpty()) {
            return "Sếp vui lòng nhập nội dung sau lệnh.\nVí dụ: `/taoanh phong cảnh núi tuyết buổi sáng`";
        }

        PromptRouter.ParsedRequest parsed = PromptRouter.analyzeIntent(rawPrompt);
        Session session = new Session(parsed);
        ACTIVE_SESSIONS.put(chatId, session);

        return "🔍 *Phân tích yêu cầu:*\n"
             + "• Thể loại: *" + parsed.categoryVi + "*\n"
             + "• Vật chính: *" + parsed.subject + "*\n"
             + "• Thời gian: *" + parsed.timeOfDay + "* | Phong cách: *" + parsed.style + "*\n\n"
             + "📸 *Sếp muốn góc vẽ nào?* (Bấm số 1-4):\n"
             + "1. Toàn cảnh\n"
             + "2. Cận cảnh\n"
             + "3. Từ trên cao\n"
             + "4. Từ dưới lên";
    }

    public static class StepResult {
        public boolean isReadyToDraw;
        public String messageToUser;
        public String finalEnglishPrompt;

        public StepResult(boolean ready, String msg, String prompt) {
            this.isReadyToDraw = ready;
            this.messageToUser = msg;
            this.finalEnglishPrompt = prompt;
        }
    }

    public static StepResult handleUserChoice(String chatId, String input) {
        Session session = ACTIVE_SESSIONS.get(chatId);
        if (session == null) return null;

        String choice = input.trim();
        if (!choice.matches("[1-4]")) {
            return new StepResult(false, "⚠️ Sếp vui lòng chỉ bấm số *1, 2, 3 hoặc 4* (hoặc gõ `/taoanh` mới để hủy).", null);
        }

        if (session.step == 1) {
            session.chosenAngle = choice;
            if (session.parsed.needsPose) {
                session.step = 2;
                return new StepResult(false,
                    "🧍 *Sếp muốn nhân vật/vật thể ở tư thế nào?* (Bấm số 1-4):\n"
                    + "1. Đang ngồi\n"
                    + "2. Đang đứng\n"
                    + "3. Đang bay\n"
                    + "4. Đang thiền", null);
            } else {
                // Ngăn Phong cảnh / Thực vật / Đồ vật không cần hỏi thế -> Chốt prompt và XÓA PHIÊN NGAY
                String finalPrompt = PromptRouter.buildIsolatedPrompt(session.parsed, session.parsed.subject, session.chosenAngle, "0");
                ACTIVE_SESSIONS.remove(chatId);
                return new StepResult(true, "🎨 Đang khởi tạo phiên vẽ độc lập ngăn *" + session.parsed.categoryVi + "*...", finalPrompt);
            }
        } else {
            session.chosenPose = choice;
            String finalPrompt = PromptRouter.buildIsolatedPrompt(session.parsed, session.parsed.subject, session.chosenAngle, session.chosenPose);
            // XÓA PHIÊN NGAY LẬP TỨC để ảnh sau không bao giờ bị dính context cũ
            ACTIVE_SESSIONS.remove(chatId);
            return new StepResult(true, "🎨 Đang khởi tạo phiên vẽ độc lập ngăn *" + session.parsed.categoryVi + "*...", finalPrompt);
        }
    }
}

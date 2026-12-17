import java.util.*;

public class PromptRouter {

    public static class ParsedRequest {
        public String category;      // PHONG_CANH, THUC_VAT, DONG_VAT, CON_NGUOI, DO_VAT, THIEN_SU
        public String categoryVi;
        public String subject;
        public String timeOfDay;
        public String style;
        public boolean needsPose;    // Con người, Thiên sứ, Động vật mới cần hỏi Thế

        public ParsedRequest(String category, String categoryVi, String subject, String timeOfDay, String style, boolean needsPose) {
            this.category = category;
            this.categoryVi = categoryVi;
            this.subject = subject;
            this.timeOfDay = timeOfDay;
            this.style = style;
            this.needsPose = needsPose;
        }
    }

    // Bước 1: Phân tích ý khách và chia vào 6 ngăn riêng biệt
    public static ParsedRequest analyzeIntent(String rawInput) {
        String lower = rawInput.toLowerCase().trim();

        // 1. Xác định thời gian
        String timeVi = "tự nhiên";
        if (lower.contains("buổi sáng") || lower.contains("bình minh")) timeVi = "buổi sáng";
        else if (lower.contains("buổi trưa") || lower.contains("nắng gắt")) timeVi = "buổi trưa";
        else if (lower.contains("hoàng hôn") || lower.contains("buổi chiều")) timeVi = "hoàng hôn";
        else if (lower.contains("buổi tối") || lower.contains("ban đêm") || lower.contains("đêm")) timeVi = "ban đêm";

        // 2. Xác định phong cách (mặc định 3D nếu không nói 2D)
        String style = lower.contains("2d") || lower.contains("anime") || lower.contains("hoạt hình") ? "2D" : "3D";

        // 3. Phân loại 6 ngăn (Ưu tiên từ khóa xuất hiện sau cùng nếu khách đổi ý)
        String cat = "DO_VAT";
        String catVi = "Đồ vật";
        boolean needsPose = false;

        int posThienSu = lastIndexOfAny(lower, "thiên sứ", "thiên thần", "angel", "cánh trắng");
        int posPhongCanh = lastIndexOfAny(lower, "phong cảnh", "núi", "biển", "rừng", "mây", "sông", "suối", "nhà", "thác", "bầu trời");
        int posThucVat = lastIndexOfAny(lower, "thực vật", "hoa", "cây", "lá", "cỏ", "rừng hoa", "sen", "hồng");
        int posDongVat = lastIndexOfAny(lower, "động vật", "con ", "mèo", "chó", "chim", "rồng", "hổ", "sư tử", "ngựa", "cá", "bướm");
        int posConNguoi = lastIndexOfAny(lower, "con người", "người", "cô gái", "chàng trai", "chân dung", "em bé", "phụ nữ", "đàn ông", "chiến binh");
        int posDoVat = lastIndexOfAny(lower, "đồ vật", "ngai vàng", "điện thoại", "xe", "ly", "cốc", "bàn", "ghế", "kiếm", "vương miện", "đồng hồ");

        int maxPos = -1;
        if (posThienSu > maxPos) { maxPos = posThienSu; cat = "THIEN_SU"; catVi = "Thiên sứ"; needsPose = true; }
        if (posPhongCanh > maxPos) { maxPos = posPhongCanh; cat = "PHONG_CANH"; catVi = "Phong cảnh"; needsPose = false; }
        if (posThucVat > maxPos) { maxPos = posThucVat; cat = "THUC_VAT"; catVi = "Thực vật"; needsPose = false; }
        if (posDongVat > maxPos) { maxPos = posDongVat; cat = "DONG_VAT"; catVi = "Động vật"; needsPose = true; }
        if (posConNguoi > maxPos) { maxPos = posConNguoi; cat = "CON_NGUOI"; catVi = "Con người"; needsPose = true; }
        if (posDoVat > maxPos) { maxPos = posDoVat; cat = "DO_VAT"; catVi = "Đồ vật"; needsPose = false; }

        // Lọc bỏ các từ khóa thể loại để lấy vật chính gọn gàng
        String subject = rawInput.replaceAll("(?i)(phong cảnh|thực vật|động vật|con người|đồ vật|vẽ|tạo ảnh|cho tôi|hình)", "").trim();
        if (subject.isEmpty()) subject = catVi;

        return new ParsedRequest(cat, catVi, subject, timeVi, style, needsPose);
    }

    // Bước 2: Build prompt riêng cho từng ngăn (tuyệt đối không xài chung)
    public static String buildIsolatedPrompt(ParsedRequest req, String translatedSubjectEn, String angleChoice, String poseChoice) {
        String angleEn = mapAngle(angleChoice);
        String poseEn = mapPose(poseChoice);
        String timeEn = mapTime(req.timeOfDay);
        String styleEn = req.style.equals("2D")
                ? "2D digital illustration, clean lineart, vibrant colors, flat shading"
                : "3D Unreal Engine 5 render, Octane render, ultra detailed, volumetric lighting, 8k";

        switch (req.category) {
            case "PHONG_CANH":
                return "Pure landscape scenery of " + translatedSubjectEn + ", " + timeEn + ", " + angleEn + ", " + styleEn
                        + ", majestic nature, architecture only, strictly NO people, NO person, NO human, NO character, NO animals, empty scenery";

            case "THUC_VAT":
                return "Botanical close-up photography of " + translatedSubjectEn + ", " + timeEn + ", " + angleEn + ", " + styleEn
                        + ", delicate petals, fresh leaves, morning dew, blurred natural bokeh background, strictly NO people, NO human, NO animals";

            case "DONG_VAT":
                return "Single animal focus: one " + translatedSubjectEn + " " + poseEn + ", " + timeEn + ", " + angleEn + ", " + styleEn
                        + ", detailed fur or feathers, expressive eyes, strictly ONE animal only, NO humans, NO people, NO person";

            case "CON_NGUOI":
                return "Character portrait of " + translatedSubjectEn + " " + poseEn + ", " + timeEn + ", " + angleEn + ", " + styleEn
                        + ", expressive face, detailed outfit, cinematic composition, single subject, no extra random people";

            case "DO_VAT":
                return "Studio product photography of isolated object: " + translatedSubjectEn + ", " + timeEn + ", " + angleEn + ", " + styleEn
                        + ", centered object, clean luxury background, sharp focus, strictly NO people, NO hands, NO human, NO animals";

            case "THIEN_SU":
            default:
                String cleanAngelSub = translatedSubjectEn.replaceAll("(?i)\\b3d\\b", "").trim();
                return "Masterpiece photorealistic fine art photography portrait of a graceful realistic young woman angel " + cleanAngelSub + " " + poseEn
                        + ", long wavy golden blonde hair, delicate golden laurel wreath, glowing thin golden halo, "
                        + "massive majestic pure white feathered wings, wearing flowing ivory cream silk Grecian gown with gold embroidery, "
                        + "surrounded by blooming white roses, marble colonnade and heavenly white marble palace in the clouds, "
                        + "floating white feathers, soft warm morning sunlight rays, " + timeEn + ", " + angleEn
                        + ", dreamy romantic fine art photography, ultra detailed skin and feathers, 8k, no text, no watermark";
        }
    }

    private static int lastIndexOfAny(String text, String... keywords) {
        int max = -1;
        for (String kw : keywords) {
            int idx = text.lastIndexOf(kw);
            if (idx > max) max = idx;
        }
        return max;
    }

    private static String mapAngle(String choice) {
        if (choice == null) return "wide cinematic angle";
        switch (choice.trim()) {
            case "1": return "wide panoramic view, full scene";
            case "2": return "macro close-up shot, high detail";
            case "3": return "bird's-eye view, top-down aerial angle";
            case "4": return "low-angle shot looking up, epic scale";
            default: return "cinematic balanced camera angle";
        }
    }

    private static String mapPose(String choice) {
        if (choice == null || choice.equals("0")) return "";
        switch (choice.trim()) {
            case "1": return "sitting gracefully";
            case "2": return "standing heroically";
            case "3": return "flying high in the air";
            case "4": return "meditating peacefully in mid-air";
            default: return "";
        }
    }

    private static String mapTime(String timeVi) {
        switch (timeVi) {
            case "buổi sáng": return "bright morning sunlight, fresh dawn atmosphere";
            case "buổi trưa": return "clear midday daylight, bright blue sky";
            case "hoàng hôn": return "warm golden sunset, dramatic orange sky";
            case "ban đêm": return "starry night, moonlight glow, deep blue atmosphere";
            default: return "cinematic natural lighting";
        }
    }

    // Hàm tương thích ngược cho PostcardMaker, PromptBuilder, PromptTranslator
    public static String buildEnPrompt(String viInput, String translatedEn) {
        String safeVi = (viInput != null) ? viInput : "";
        String safeEn = (translatedEn != null && !translatedEn.trim().isEmpty()) ? translatedEn.trim() : safeVi;
        ParsedRequest req = analyzeIntent(safeVi);
        return buildIsolatedPrompt(req, safeEn, "0", "0");
    }

}

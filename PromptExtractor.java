import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.*;

public class PromptExtractor {

    public static class PromptSlots {
        public String mainSubject = "";   // Ô 1: Chủ thể chính (VD: mắt thánh, cô gái)
        public String quantity = "";      // Ô 2: Số lượng (VD: 12)
        public String surrounding = "";   // Ô 3: Xung quanh là gì (VD: thiên thần)
        public String layout = "";        // Ô 4: Bố cục (VD: vòng tròn)
        public List<String> forbidden = new ArrayList<>(); // Ô 5: Cấm (VD: tia laser, kim tự tháp)
        public String style = "";         // Ô 6: Phong cách (VD: thiêng liêng, hiền)

        public PromptSlots copy() {
            PromptSlots c = new PromptSlots();
            c.mainSubject = this.mainSubject;
            c.quantity = this.quantity;
            c.surrounding = this.surrounding;
            c.layout = this.layout;
            c.forbidden = new ArrayList<>(this.forbidden);
            c.style = this.style;
            return c;
        }

        public String toSummaryVi() {
            return String.format("[Chủ thể: %s | SL: %s | Xung quanh: %s | Bố cục: %s | Cấm: %s | Style: %s]",
                mainSubject.isEmpty() ? "?" : mainSubject,
                quantity.isEmpty() ? "mặc định" : quantity,
                surrounding.isEmpty() ? "không" : surrounding,
                layout.isEmpty() ? "tự nhiên" : layout,
                forbidden.isEmpty() ? "không" : String.join(", ", forbidden),
                style.isEmpty() ? "đẹp, hài hòa" : style);
        }
    }

    // Lưu bảng 6 ô gần nhất của từng khách hàng
    private static final Map<String, PromptSlots> userSlotsMap = new ConcurrentHashMap<>();

    public static PromptSlots getSavedSlots(String chatId) {
        return userSlotsMap.get(chatId);
    }

    public static void saveSlots(String chatId, PromptSlots slots) {
        userSlotsMap.put(chatId, slots.copy());
    }

    // Bóc tách câu tiếng Việt thành 6 ô (hỗ trợ cả tạo mới và cập nhật bảng cũ)
    public static PromptSlots extract(String chatId, String rawVi, boolean isEdit) {
        String norm = VietnameseNormalizer.normalize(rawVi);
        // Loại bỏ từ thừa ("tấm", "cái", "bức", "tạo ảnh", "vẽ"...) tránh dịch nhầm "tấm" -> "plate"
        String clean = norm.replaceAll("^(tạo ảnh|làm ảnh|vẽ ảnh|vẽ|chỉnh lại|sửa lại|làm lại|vẽ lại)\\s*", "")
                           .replaceAll("(?<![\\p{L}\\p{N}])(tấm|bức|cái|hình|ảnh)(?![\\p{L}\\p{N}])", " ")
                           .replaceAll("\\s+", " ").trim();

        PromptSlots slots = (isEdit && userSlotsMap.containsKey(chatId))
                ? userSlotsMap.get(chatId).copy()
                : new PromptSlots();

        // 1. Bóc tách Ô CẤM ("không ...", "bỏ ...", "đừng ...", "tránh ...", "giống ... quá")
        Matcher mForbid = Pattern.compile("(?:không có|không|bỏ|xóa|xoá|đừng|tránh)\\s+([^,.;]+)").matcher(clean);
        while (mForbid.find()) {
            String item = mForbid.group(1).replaceAll("\\s*(đi|nhé|nha|nữa|ra)$", "").trim();
            if (!item.isEmpty() && !slots.forbidden.contains(item)) {
                slots.forbidden.add(item);
            }
        }
        // Nếu khách chê "giống kim tự tháp quá" -> đưa kim tự tháp vào ô Cấm
        Matcher mSim = Pattern.compile("giống\\s+([^,.;]+?)\\s*(?:quá|rồi|$)").matcher(clean);
        while (mSim.find()) {
            String item = mSim.group(1).trim();
            if (!item.isEmpty() && !slots.forbidden.contains(item)) {
                slots.forbidden.add(item);
            }
        }

        // 2. Bóc tách Ô BỐ CỤC
        if (clean.contains("vòng tròn") || clean.contains("hình tròn")) slots.layout = "vòng tròn";
        else if (clean.contains("đối xứng")) slots.layout = "đối xứng";
        else if (clean.contains("toàn thân")) slots.layout = "toàn thân";
        else if (clean.contains("chân dung")) slots.layout = "chân dung";

        // 3. Bóc tách Ô PHONG CÁCH
        List<String> styles = new ArrayList<>();
        if (clean.contains("thiêng liêng") || clean.contains("huyền ảo")) styles.add("thiêng liêng");
        if (clean.contains("hiền") || clean.contains("dịu dàng") || clean.contains("nhẹ nhàng")) styles.add("hiền hòa");
        if (clean.contains("ngầu") || clean.contains("mạnh mẽ") || clean.contains("uy nghiêm")) styles.add("uy nghiêm");
        if (clean.contains("rực rỡ") || clean.contains("ánh vàng")) styles.add("ánh vàng rực rỡ");
        if (!styles.isEmpty()) slots.style = String.join(", ", styles);

        // 4. Bóc tách Ô SỐ LƯỢNG & XUNG QUANH (VD: "12 thiên thần xung quanh" hoặc "12 xung quanh")
        Matcher mQtySurround = Pattern.compile("(\\d+)\\s*([\\p{L}\\s]{0,20}?)\\s*xung quanh").matcher(clean);
        if (mQtySurround.find()) {
            slots.quantity = mQtySurround.group(1).trim();
            String what = mQtySurround.group(2).trim();
            if (!what.isEmpty()) slots.surrounding = what;
        } else {
            Matcher mQty = Pattern.compile("(\\d+)\\s+([\\p{L}]+(?:\\s+[\\p{L}]+)?)").matcher(clean);
            if (mQty.find()) {
                slots.quantity = mQty.group(1).trim();
                String obj = mQty.group(2).trim();
                if (clean.contains("xung quanh")) slots.surrounding = obj;
                else if (slots.mainSubject.isEmpty()) slots.mainSubject = obj;
            }
        }

        // 5. Bóc tách Ô CHỦ THỂ CHÍNH (nếu chưa có hoặc đang tạo mới)
        String subjectCandidate = clean
                .replaceAll("(?:không có|không|bỏ|xóa|xoá|đừng|tránh|giống)\\s+[^,.;]+", "")
                .replaceAll("\\d+\\s*[\\p{L}\\s]{0,20}?xung quanh", "")
                .replaceAll("(vòng tròn|hình tròn|đối xứng|toàn thân|chân dung|thiêng liêng|hiền|ngầu|đẹp hơn|chỉnh lại|lại đi|đi)", "")
                .replaceAll("[,.;]+", " ").replaceAll("\\s+", " ").trim();

        if (!isEdit && !subjectCandidate.isEmpty()) {
            slots.mainSubject = subjectCandidate;
        } else if (isEdit && slots.mainSubject.isEmpty() && !subjectCandidate.isEmpty()) {
            // Trường hợp đang trả lời câu hỏi làm rõ của bot
            if (!slots.quantity.isEmpty() && slots.surrounding.isEmpty()) {
                slots.surrounding = subjectCandidate;
            } else {
                slots.mainSubject = subjectCandidate;
            }
        }

        userSlotsMap.put(chatId, slots);
        return slots;
    }
}

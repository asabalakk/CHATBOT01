import java.util.regex.*;

public class BannerBrain {

    public static class BannerSlots {
        public String brand = "THƯƠNG HIỆU";
        public String offer = "ƯU ĐÃI ĐẶC BIỆT";
        public String color = "đen trắng vàng";
        public String visual = "";
    }

    // Bước 1: Bóc tách 4 ô riêng biệt (hiểu cả khi khách gõ liền 1 câu không dấu phẩy)
    public static BannerSlots parse4Slots(String rawInput) {
        BannerSlots slots = new BannerSlots();
        if (rawInput == null || rawInput.trim().isEmpty()) return slots;

        // Chuẩn hóa lỗi gõ phím phổ biến của khách ("tên quá " -> "tên quán ")
        String text = rawInput.trim()
                .replaceAll("(?i)\\btên quá\\b", "tên quán")
                .replaceAll("[\\r\\n]+", " | ");

        // Chèn dấu phân cách '|' trước các từ khóa mốc của 4 ô nếu khách gõ liền 1 mạch
        text = text.replaceAll("(?i)(?<!\\|)\\s+(ưu đãi|khuyến mãi|giảm giá|nội dung|chương trình|sđt|hotline)", " | $1");
        text = text.replaceAll("(?i)(?<!\\|)\\s+(tông màu|màu sắc|màu\\s+(?:đen|trắng|vàng|đỏ|xanh|hồng|tím|nâu|kem|pastel|sang|tối|sáng))", " | $1");
        text = text.replaceAll("(?i)(?<!\\|)\\s+(thêm hình|hình minh họa|minh họa|vẽ thêm|có hình|hình\\s+)", " | $1");

        String[] parts = text.split("\\s*[,;|]\\s*");
        for (String p : parts) {
            String item = p.replaceAll("^[1-4][\\.)\\-:\\s]+", "").trim();
            if (item.isEmpty()) continue;
            String low = item.toLowerCase();

            if (low.startsWith("tên quán") || low.startsWith("tên shop") || low.startsWith("tên ") || low.startsWith("thương hiệu") || low.startsWith("quán ")) {
                item = item.replaceAll("(?i)^tên quán\\s+", "");
                String val = item.replaceAll("(?i)^(tên quán|tên shop|thương hiệu|tên)\\s*[:\\-]?\\s*", "").trim();
                if (!val.isEmpty()) slots.brand = val;
            } else if (low.startsWith("ưu đãi") || low.startsWith("khuyến mãi") || low.startsWith("giảm") || low.startsWith("nội dung") || low.startsWith("chương trình") || low.startsWith("sđt") || low.startsWith("hotline")) {
                String val = item.replaceAll("(?i)^(ưu đãi là|ưu đãi|khuyến mãi|nội dung|chương trình)\\s*[:\\-]?\\s*", "").trim();
                if (!val.isEmpty()) slots.offer = val;
            } else if (low.startsWith("tông màu") || low.startsWith("màu")) {
                String val = item.replaceAll("(?i)^(tông màu|màu sắc|màu)\\s*[:\\-]?\\s*", "").trim();
                if (!val.isEmpty()) slots.color = val;
            } else if (low.startsWith("thêm hình") || low.startsWith("hình") || low.startsWith("minh họa") || low.startsWith("vẽ thêm") || low.startsWith("có hình")) {
                String val = item.replaceAll("(?i)^(thêm hình|hình minh họa|minh họa|vẽ thêm|có hình|hình)\\s*[:\\-]?\\s*", "").trim();
                if (!val.isEmpty()) slots.visual = (slots.visual.isEmpty() ? "" : slots.visual + ", ") + val;
            } else {
                // Nếu khách không ghi nhãn, phân loại theo từ khóa bên trong
                if (low.contains("giảm") || low.contains("%") || low.contains("tặng") || low.contains("combo") || low.contains("sinh viên")) {
                    slots.offer = item;
                } else if (low.contains("mèo") || low.contains("chó") || low.contains("gấu") || low.contains("cầm") || low.contains("ly ") || low.contains("cốc")) {
                    slots.visual = (slots.visual.isEmpty() ? "" : slots.visual + ", ") + item;
                } else if (slots.brand.equals("THƯƠNG HIỆU")) {
                    slots.brand = item;
                }
            }
        }
        return slots;
    }

    // Bước 2: Build prompt CHỈ VẼ HÌNH NỀN SẠCH (không một chữ cái nào) và giữ đúng nhân vật (mèo cute cầm ly cafe...)
    public static String buildCleanBackgroundPrompt(BannerSlots slots) {
        String colorEn = translateColor(slots.color);
        String visualEn = translateVisual(slots.visual, slots.brand);

        return "[SLOT_PROMPT] Commercial advertising poster background, 8k studio photography, "
                + "color palette: " + colorEn + ", "
                + "main hero subject on the right side: " + visualEn + ", "
                + "clean minimalist empty negative space on the left side reserved for typography, "
                + "cinematic studio lighting, rich textures, high contrast, "
                + "strictly NO text, NO letters, NO words, NO numbers, NO typography, NO watermark, NO logo";
    }

    private static String translateColor(String colorVi) {
        String c = colorVi.toLowerCase();
        StringBuilder sb = new StringBuilder();
        if (c.contains("đen")) sb.append("matte black, ");
        if (c.contains("trắng")) sb.append("crisp white, ");
        if (c.contains("vàng")) sb.append("luxury warm gold, ");
        if (c.contains("đỏ")) sb.append("vibrant crimson red, ");
        if (c.contains("xanh dương") || c.contains("xanh biển")) sb.append("royal blue, ");
        if (c.contains("xanh")) sb.append("emerald green, ");
        if (c.contains("hồng")) sb.append("soft pastel pink, ");
        if (c.contains("tím")) sb.append("royal purple, ");
        if (c.contains("nâu") || c.contains("cafe")) sb.append("warm coffee brown, ");
        if (sb.length() == 0) return "luxury black, white and warm golden accents";
        return sb.toString() + "harmonious luxury aesthetic";
    }

    private static String translateVisual(String visualVi, String brandVi) {
        String v = (visualVi + " " + brandVi).toLowerCase();
        StringBuilder subject = new StringBuilder();

        if (v.contains("mèo")) {
            subject.append("an adorable cute fluffy cat mascot");
            if (v.contains("cầm ly") || v.contains("cafe") || v.contains("cà phê") || v.contains("trà sữa")) {
                subject.append(" holding a steaming aesthetic cup of coffee with latte art");
            }
        } else if (v.contains("chó") || v.contains("cún")) {
            subject.append("an adorable cute puppy mascot");
            if (v.contains("cầm ly") || v.contains("cafe") || v.contains("cà phê")) {
                subject.append(" holding a cup of coffee");
            }
        } else if (v.contains("gấu")) {
            subject.append("an adorable cute teddy bear barista mascot holding a cup of coffee");
        } else if (v.contains("trà sữa")) {
            subject.append("two aesthetic iced bubble milk tea cups with tapioca pearls and splash");
        } else if (v.contains("cafe") || v.contains("cà phê")) {
            subject.append("artisan latte art coffee cup with roasted coffee beans and warm steam");
        } else {
            subject.append("luxury studio product showcase for ").append(visualVi.isEmpty() ? brandVi : visualVi);
        }

        if (v.contains("cafe") || v.contains("cà phê")) {
            subject.append(", cozy modern cafe bokeh background");
        }
        return subject.toString();
    }
}

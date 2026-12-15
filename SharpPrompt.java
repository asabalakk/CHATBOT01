public class SharpPrompt {

    // Nhận diện xem prompt có phải về người/chân dung không
    private static boolean isHumanSubject(String prompt) {
        String p = prompt.toLowerCase();
        String[] humanKeywords = {
            "person", "people", "girl", "boy", "woman", "man", "portrait", "face",
            "lady", "gentleman", "child", "baby", "model", "human", "selfie",
            "người", "cô gái", "chàng trai", "phụ nữ", "đàn ông", "chân dung", "em bé", "mẫu ảnh"
        };
        for (String kw : humanKeywords) {
            if (p.contains(kw)) return true;
        }
        return false;
    }

    public static String enhance(String prompt, long chatId, boolean isBoosted) {
        if (prompt == null || prompt.trim().isEmpty()) return prompt;

        int level = QualitySelector.getQuality(chatId);
        if (isBoosted && level < 3) {
            level = 3; // Tự động đẩy lên mức cao nhất nếu AutoRetouch kích hoạt
        }

        boolean isHuman = isHumanSubject(prompt);
        String sharpTags = "";

        if (isHuman) {
            switch (level) {
                case 1:
                    sharpTags = "sharp focus, natural lighting, clear details, high quality";
                    break;
                case 3:
                    sharpTags = "ultra sharp focus, crystal clear eyes, detailed skin texture, crisp hair strands, natural lighting, shot on high-end smartphone, 8k resolution, masterpiece";
                    break;
                default: // Mức 2
                    sharpTags = "sharp focus, clear eyes, natural skin texture, crisp hair details, natural lighting, high resolution";
                    break;
            }
        } else {
            // Đồ vật, đồ ăn, phong cảnh, động vật -> Tuyệt đối không dùng từ khóa da/tóc/mắt
            switch (level) {
                case 1:
                    sharpTags = "sharp focus, clear details, natural lighting, high quality";
                    break;
                case 3:
                    sharpTags = "ultra sharp focus, hyper detailed, crisp edges, natural lighting, shot on professional camera, 8k resolution, masterpiece";
                    break;
                default: // Mức 2
                    sharpTags = "sharp focus, ultra detailed, crisp textures, natural lighting, high resolution";
                    break;
            }
        }

        // Tránh lặp từ khóa nếu người dùng đã tự gõ
        if (prompt.toLowerCase().contains("sharp focus")) {
            return prompt;
        }
        return prompt + ", " + sharpTags;
    }
}

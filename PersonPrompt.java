import java.util.concurrent.ThreadLocalRandom;

public class PersonPrompt {
    public static String enhance(String enBase) {
        if (enBase == null) enBase = "";
        boolean is3D = enBase.toLowerCase().matches(".*\\b3d\\b.*") || enBase.contains("[STYLE_3D]");
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        String low = clean.toLowerCase();

        // Chuan hoa thien su sang tao hinh thanh thoat giong tam 2 (tru khi khach ghi ro nam/sa nga)
        if (low.contains("angel") && !low.matches(".*\\b(boy|man|male|prince|king|guy|fallen)\\b.*")) {
            clean = clean.replaceAll("(?i)\\bangel\\b", "graceful ethereal angel maiden with soft wavy flowing hair, large intricately detailed white feathered wings, and a delicate glowing golden halo");
            low = clean.toLowerCase();
        }

        // Kiem tra xem khach da tu nhap tu the chua (ngoi, nam, bay, quy, dung, buoc di...)
        boolean hasUserPose = low.matches(".*\\b(sit|sitting|seated|lie|lying|reclining|fly|flying|soaring|kneel|kneeling|walk|walking|dance|dancing|stand|standing|crouch|crouching)\\b.*");

        String[] gracefulPoses = {
            "sitting gracefully on an ornate marble stone ledge draped with blooming white roses",
            "standing serenely in a full-length pose gazing gently downward with soft breeze in hair",
            "reclining elegantly amidst a bed of white lilies and glowing morning mist",
            "floating gently above sunlit clouds with wings softly spread",
            "walking gracefully along a classical white marble colonnade bathed in golden sunbeams",
            "sitting peacefully beside a tranquil reflective pond surrounded by white blossoms",
            "kneeling softly in a sunlit flower meadow with hands clasped gently",
            "standing in a graceful three-quarter profile looking out over misty celestial temples"
        };

        String[] classicalScenes = {
            "overlooking misty golden clouds and classical white marble celestial temples in soft warm morning sunlight",
            "surrounded by blooming white garden roses, ivy vines, and soft diffused heavenly light",
            "bathed in warm ivory and golden hour sunbeams with floating luminous dust motes",
            "in an ancient marble courtyard with soft pastel dawn clouds and gentle mist",
            "amidst a serene sunlit garden of white blossoms with soft atmospheric depth",
            "against a luminous cream and gold sky with delicate floating feathers and warm glow"
        };

        String posePart = hasUserPose ? "" : (", " + gracefulPoses[ThreadLocalRandom.current().nextInt(gracefulPoses.length)]);
        String scenePart = classicalScenes[ThreadLocalRandom.current().nextInt(classicalScenes.length)];

        String stylePart = is3D
            ? "3D CGI stylized animation render, soft volumetric cinematic lighting, smooth sculpted textures"
            : "ethereal classical fantasy fine-art digital painting, photorealistic delicate facial features, soft warm heavenly morning sunlight, luminous ivory and golden cream color palette, gossamer layered silk chiffon gown, intricate realistic textures, soft diffused glow";

        return stylePart
            + ", wide full-length framing showing flowing garments and graceful posture, no close-up, no headshot, no cropped body, "
            + clean
            + posePart
            + ", " + scenePart
            + ", fully clothed in modest flowing floor-length layered silk attire, masterpiece, 8k, no text, no watermark";
    }
}

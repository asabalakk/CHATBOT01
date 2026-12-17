public class FallbackPrompt {
    public static String enhance(String enBase) {
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        return clean + ", high quality detailed digital art, balanced wide composition, dramatic lighting, crisp details, no text, no watermark";
    }
}

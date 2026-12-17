public class ObjectPrompt {
    public static String enhance(String enBase) {
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        return clean + ", isolated object, studio product photography, sharp focus, clean aesthetic background, no humans, no people, no text, no watermark";
    }
}

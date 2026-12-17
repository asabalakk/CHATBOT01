public class AnimalPrompt {
    public static String enhance(String enBase) {
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        return clean + ", full body wildlife shot in natural habitat, expressive eyes, intricate fur or feather details, natural cinematic lighting, no humans, no people, no text, no watermark";
    }
}

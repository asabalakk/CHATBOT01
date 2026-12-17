public class LandscapePrompt {
    public static String enhance(String enBase) {
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        return clean + ", breathtaking expansive scenery, sweeping panoramic landscape view, dramatic natural lighting, atmospheric depth, ultra detailed environment, no people, no humans, no characters, no text, no watermark";
    }
}

public class PlantPrompt {
    public static String enhance(String enBase) {
        String clean = enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
        return clean + ", vibrant botanical photography, lush petals and leaves with morning dew, soft natural sunlight bokeh background, no people, no humans, no text, no watermark";
    }
}

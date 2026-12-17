public class PersonPrompt {
    public static String enhance(String enBase) {
        return enBase.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim() + ", wearing modest full clothing, fully dressed, full body shot from head to toe, camera zoomed out showing entire body and feet, " + ((enBase.toLowerCase().contains("3d") || enBase.contains("[STYLE_3D]")) ? "hyper-realistic 3D render, Unreal Engine 5 cinematic style, photorealistic skin texture, lifelike depth of field, ray tracing lighting," : "exquisite 2D anime fantasy illustration, vibrant digital painting,") + " radiant sunset clouds, floating feathers, dreamy golden hour lighting, natural anatomy, safe for work, cinematic lighting, highly detailed, 8k masterpiece, no text, no watermark";
    }
}

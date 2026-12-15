import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import javax.imageio.ImageIO;

public class AutoRetouch {
    private static final double BLUR_THRESHOLD = 12.0;

    public static double calculateSharpnessScore(BufferedImage img) {
        if (img == null) return 100.0;
        try {
            int width = img.getWidth();
            int height = img.getHeight();
            long totalDiff = 0;
            int count = 0;
            for (int y = 1; y < height - 1; y += 2) {
                for (int x = 1; x < width - 1; x += 2) {
                    int center = getGray(img.getRGB(x, y));
                    int right = getGray(img.getRGB(x + 1, y));
                    int down = getGray(img.getRGB(x, y + 1));
                    totalDiff += Math.abs(center - right) + Math.abs(center - down);
                    count++;
                }
            }
            return count == 0 ? 100.0 : (double) totalDiff / count;
        } catch (Exception e) {
            return 100.0;
        }
    }

    public static boolean isBlurry(BufferedImage img) {
        double score = calculateSharpnessScore(img);
        System.out.println("[AutoRetouch] Sharpness Score: " + String.format("%.2f", score));
        return score < BLUR_THRESHOLD;
    }

    public static boolean isBlurry(byte[] imageBytes) {
        if (imageBytes == null || imageBytes.length == 0) return false;
        try {
            return isBlurry(ImageIO.read(new ByteArrayInputStream(imageBytes)));
        } catch (Exception e) {
            return false;
        }
    }

    private static int getGray(int rgb) {
        Color c = new Color(rgb);
        return (int) (0.299 * c.getRed() + 0.587 * c.getGreen() + 0.114 * c.getBlue());
    }
}

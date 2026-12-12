import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class PostcardMaker {
    static {
        System.setProperty("java.awt.headless", "true");
        ImageIO.setUseCache(false);
    }

    public static File createPostcard(String bgPrompt, String wishText, String outputFileName) throws Exception {
        int width = 1024;
        int height = 768;
        BufferedImage bgImage = null;
        File tempBg = new File("temp_bg_" + System.currentTimeMillis() + ".jpg");

        // 1. Dùng curl của Termux tải ảnh nền trực tiếp về file (ổn định 100%, hỗ trợ chuyển hướng)
        try {
            String encodedPrompt = URLEncoder.encode(bgPrompt + ", aesthetic postcard background, soft lighting, no text, high quality", StandardCharsets.UTF_8);
            String imageUrl = "https://" + "image.pollinations.ai" + "/prompt/" + encodedPrompt + "?width=1024&height=768&nologo=true&model=flux&seed=" + System.currentTimeMillis();
            
            ProcessBuilder pb = new ProcessBuilder("curl", "-s", "-L", "--max-time", "20", "-o", tempBg.getAbsolutePath(), imageUrl);
            Process p = pb.start();
            p.waitFor();

            if (tempBg.exists() && tempBg.length() > 1000) {
                bgImage = ImageIO.read(tempBg);
            }
        } catch (Exception ignored) {
        } finally {
            if (tempBg.exists()) tempBg.delete();
        }

        // 2. Tạo khung vẽ Postcard
        BufferedImage postcard = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = postcard.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (bgImage != null) {
            g2d.drawImage(bgImage, 0, 0, width, height, null);
        } else {
            // Nền nghệ thuật Gradient dự phòng cao cấp nếu API ảnh bận
            GradientPaint gp = new GradientPaint(0, 0, new Color(28, 40, 51), width, height, new Color(211, 84, 0));
            g2d.setPaint(gp);
            g2d.fillRect(0, 0, width, height);
        }

        // 3. Phủ lớp nền tối mờ ở giữa làm nổi bật chữ
        g2d.setColor(new Color(0, 0, 0, 115));
        g2d.fillRoundRect(80, 120, width - 160, height - 240, 40, 40);

        // 4. Vẽ khung viền trắng Postcard
        g2d.setColor(new Color(255, 255, 255, 225));
        g2d.setStroke(new BasicStroke(6));
        g2d.drawRoundRect(40, 40, width - 80, height - 80, 30, 30);

        // 5. Vẽ lời chúc tiếng Việt tự động căn giữa & ngắt dòng
        g2d.setFont(new Font("DejaVu Serif", Font.BOLD, 38));
        g2d.setColor(Color.WHITE);
        drawWrappedText(g2d, wishText, width / 2, height / 2 - 30, width - 240, 54);

        // 6. Chữ ký thương hiệu
        g2d.setFont(new Font("DejaVu Sans", Font.ITALIC, 22));
        g2d.setColor(new Color(255, 255, 255, 190));
        g2d.drawString("POSTCARD • ANGEL AI STUDIO", width - 380, height - 65);

        g2d.dispose();

        File outputFile = new File(outputFileName);
        ImageIO.write(postcard, "png", outputFile);
        return outputFile;
    }

    private static void drawWrappedText(Graphics2D g2d, String text, int centerX, int startY, int maxWidth, int lineHeight) {
        FontMetrics fm = g2d.getFontMetrics();
        String[] words = text.split(" ");
        List<String> lines = new ArrayList<>();
        StringBuilder currentLine = new StringBuilder();

        for (String word : words) {
            if (fm.stringWidth(currentLine + word) < maxWidth) {
                currentLine.append(word).append(" ");
            } else {
                lines.add(currentLine.toString().trim());
                currentLine = new StringBuilder(word).append(" ");
            }
        }
        lines.add(currentLine.toString().trim());

        int y = startY - ((lines.size() - 1) * lineHeight) / 2;
        for (String line : lines) {
            int lineWidth = fm.stringWidth(line);
            g2d.drawString(line, centerX - lineWidth / 2, y);
            y += lineHeight;
        }
    }

    public static void sendTelegramPhoto(String botToken, String chatId, File photoFile, String caption) throws Exception {
        String tgUrl = "https://" + "api.telegram.org" + "/bot" + botToken + "/sendPhoto";
        ProcessBuilder pb = new ProcessBuilder(
                "curl", "-s", "-X", "POST", tgUrl,
                "-F", "chat_id=" + chatId,
                "-F", "caption=" + caption,
                "-F", "photo=@" + photoFile.getAbsolutePath()
        );
        Process p = pb.start();
        p.waitFor();
    }
}

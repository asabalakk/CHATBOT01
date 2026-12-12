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
    // Bắt buộc bật chế độ Headless để Java vẽ ảnh được trên Termux
    static {
        System.setProperty("java.awt.headless", "true");
    }

    public static File createPostcard(String bgPrompt, String wishText, String outputFileName) throws Exception {
        // 1. Tải ảnh nền nghệ thuật từ AI (kích thước chuẩn Postcard ngang 1024x768)
        String encodedPrompt = URLEncoder.encode(bgPrompt + ", aesthetic postcard background, soft lighting, no text, high quality", StandardCharsets.UTF_8);
        String imageUrl = "https://pollinations.ai" + encodedPrompt + "?width=1024&height=768&nologo=true";
        
        BufferedImage bgImage = ImageIO.read(new URL(imageUrl));
        int width = 1024;
        int height = 768;

        // 2. Tạo khung vẽ Postcard
        BufferedImage postcard = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = postcard.createGraphics();

        // Bật khử răng cưa cho chữ và hình siêu nét
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // Vẽ ảnh nền
        g2d.drawImage(bgImage, 0, 0, width, height, null);

        // 3. Phủ lớp nền tối mờ ở giữa để làm nổi bật lời chúc tiếng Việt
        g2d.setColor(new Color(0, 0, 0, 110));
        g2d.fillRoundRect(80, 120, width - 160, height - 240, 40, 40);

        // 4. Vẽ khung viền trắng nghệ thuật kiểu Postcard
        g2d.setColor(new Color(255, 255, 255, 220));
        g2d.setStroke(new BasicStroke(6));
        g2d.drawRoundRect(40, 40, width - 80, height - 80, 30, 30);

        // 5. Vẽ lời chúc tiếng Việt (tự động xuống dòng)
        g2d.setFont(new Font("DejaVu Serif", Font.BOLD, 38));
        g2d.setColor(Color.WHITE);
        drawWrappedText(g2d, wishText, width / 2, height / 2 - 40, width - 240, 52);

        // 6. Chữ ký nhỏ ở góc dưới
        g2d.setFont(new Font("DejaVu Sans", Font.ITALIC, 22));
        g2d.setColor(new Color(255, 255, 255, 180));
        g2d.drawString("POSTCARD • ANGEL AI STUDIO", width - 380, height - 65);

        g2d.dispose();

        // Lưu ra file ảnh PNG
        File outputFile = new File(outputFileName);
        ImageIO.write(postcard, "png", outputFile);
        return outputFile;
    }

    // Hàm hỗ trợ tự động ngắt dòng văn bản căn giữa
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

    // Hàm gửi ảnh trực tiếp qua Telegram API (sendPhoto)
    public static void sendTelegramPhoto(String botToken, String chatId, File photoFile, String caption) throws Exception {
        String boundary = "---Boundary" + System.currentTimeMillis();
        URL url = new URL("https://telegram.org" + botToken + "/sendPhoto");
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setDoOutput(true);
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        try (OutputStream out = conn.getOutputStream();
             PrintWriter writer = new PrintWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8), true)) {

            // Gửi chat_id
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n").append(chatId).append("\r\n");

            // Gửi caption
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"caption\"\r\n\r\n").append(caption).append("\r\n");

            // Gửi file ảnh
            writer.append("--").append(boundary).append("\r\n");
            writer.append("Content-Disposition: form-data; name=\"photo\"; filename=\"").append(photoFile.getName()).append("\"\r\n");
            writer.append("Content-Type: image/png\r\n\r\n").flush();

            try (FileInputStream fis = new FileInputStream(photoFile)) {
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(buffer)) != -1) {
                    out.write(buffer, 0, bytesRead);
                }
                out.flush();
            }
            writer.append("\r\n--").append(boundary).append("--\r\n").flush();
        }
        conn.getResponseCode();
        conn.disconnect();
    }
}

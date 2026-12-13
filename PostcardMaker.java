import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class PostcardMaker {
    static {
        System.setProperty("java.awt.headless", "true");
        ImageIO.setUseCache(false);
    }

    private static final HttpClient CLIENT = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.ALWAYS)
            .connectTimeout(Duration.ofSeconds(15))
            .build();

    public static File createPostcard(String bgPrompt, String wishText, String outputFileName) throws Exception {
        int width = 1024;
        int height = 768;
        BufferedImage bgImage = null;

        // 1. Tải ảnh nền AI thật qua Hugging Face Router (kèm dự phòng Picsum)
        bgImage = generateAiBackground(bgPrompt);

        // 2. Tạo khung vẽ Postcard
        BufferedImage postcard = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = postcard.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (bgImage != null) {
            g2d.drawImage(bgImage, 0, 0, width, height, null);
        } else {
            // Nền Gradient nghệ thuật dự phòng
            GradientPaint gp = new GradientPaint(0, 0, new Color(28, 40, 51), width, height, new Color(211, 84, 0));
            g2d.setPaint(gp);
            g2d.fillRect(0, 0, width, height);
        }

        // 3. Lớp nền mờ làm nổi bật chữ
        g2d.setColor(new Color(0, 0, 0, 115));
        g2d.fillRoundRect(80, 120, width - 160, height - 240, 40, 40);

        // 4. Khung viền trắng
        g2d.setColor(new Color(255, 255, 255, 225));
        g2d.setStroke(new BasicStroke(6));
        g2d.drawRoundRect(40, 40, width - 80, height - 80, 30, 30);

        // 5. Lời chúc tiếng Việt căn giữa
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

    // Gửi ảnh lên Telegram bằng HttpClient thuần Java (không phụ thuộc curl)
    public static void sendTelegramPhoto(String botToken, String chatId, File photoFile, String caption) throws Exception {
        String boundary = "---Boundary" + System.currentTimeMillis();
        String tgUrl = "https://" + "api.telegram.org" + "/bot" + botToken + "/sendPhoto";

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(baos, StandardCharsets.UTF_8), true);

        writer.append("--").append(boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"chat_id\"\r\n\r\n").append(chatId).append("\r\n");

        writer.append("--").append(boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"caption\"\r\n\r\n").append(caption).append("\r\n");

        writer.append("--").append(boundary).append("\r\n");
        writer.append("Content-Disposition: form-data; name=\"photo\"; filename=\"").append(photoFile.getName()).append("\"\r\n");
        writer.append("Content-Type: image/png\r\n\r\n").flush();

        baos.write(Files.readAllBytes(photoFile.toPath()));
        writer.append("\r\n--").append(boundary).append("--\r\n").flush();

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(tgUrl))
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(baos.toByteArray()))
                .build();

        CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
    }

    public static BufferedImage generateAiBackground(String promptText) {
        try {
            String clean = java.text.Normalizer.normalize(promptText, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{InCombiningDiacriticalMarks}+", "").replace("đ", "d").replace("Đ", "D");
            String cfAcc = System.getenv("CF_ACCOUNT_ID");
            String cfToken = System.getenv("CF_API_TOKEN");
            if (cfAcc != null && !cfAcc.isEmpty() && cfToken != null && !cfToken.isEmpty()) {
                String cfUrl = "https://" + "api." + "cloudflare.com/client/v4/accounts/" + cfAcc + "/ai/run/@cf/black-forest-labs/flux-1-schnell";
                String jsonBody = "{\"prompt\": \"" + clean.replace("\"", "") + ", masterpiece, high quality, detailed, 8k\", \"num_steps\": 4}";
                HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(cfUrl))
                    .header("Authorization", "Bearer " + cfToken)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
                HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    String body = resp.body();
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"image\"\\s*:\\s*\"([A-Za-z0-9+\\/=]+)\"").matcher(body);
                    if (m.find()) {
                        byte[] imgBytes = java.util.Base64.getDecoder().decode(m.group(1));
                        BufferedImage img = ImageIO.read(new ByteArrayInputStream(imgBytes));
                        if (img != null) return img;
                    } else {
                        System.out.println("Khong tim thay anh base64 trong JSON Cloudflare");
                    }
                } else {
                    System.out.println("Cloudflare AI loi: " + resp.statusCode() + " - " + resp.body());
                }
            }
            String fallbackUrl = "https://picsum.photos/seed/" + System.currentTimeMillis() + "/1024/768";
            HttpRequest reqFb = HttpRequest.newBuilder().uri(URI.create(fallbackUrl)).GET().build();
            HttpResponse<byte[]> respFb = CLIENT.send(reqFb, HttpResponse.BodyHandlers.ofByteArray());
            if (respFb.statusCode() == 200 && respFb.body().length > 1000) {
                return ImageIO.read(new ByteArrayInputStream(respFb.body()));
            }
        } catch (Exception e) {
            System.out.println("Loi tai anh: " + e.getMessage());
        }
        return null;
    }

    public static java.io.File createPureAiImage(String promptText, String outputFileName) throws Exception {
        BufferedImage img = generateAiBackground(promptText);
        if (img == null) {
            img = new BufferedImage(1024, 768, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            g.setPaint(new GradientPaint(0, 0, new Color(30, 41, 59), 1024, 768, new Color(15, 23, 42)));
            g.fillRect(0, 0, 1024, 768);
            g.dispose();
        }
        java.io.File out = new java.io.File(outputFileName);
        ImageIO.write(img, "png", out);
        return out;
    }

    public static java.io.File createBanner(String theme, String title, String promo, String contact, String outputFileName) throws Exception {
        int width = 1200, height = 628;
        BufferedImage bg = generateAiBackground(theme);
        BufferedImage banner = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = banner.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (bg != null) {
            g.drawImage(bg, 0, 0, width, height, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(153, 27, 27), width, height, new Color(17, 24, 39)));
            g.fillRect(0, 0, width, height);
        }

        // Phủ lớp tối gradient sang trọng để làm nổi bật chữ quảng cáo
        g.setPaint(new GradientPaint(0, 0, new Color(0, 0, 0, 195), width, 0, new Color(0, 0, 0, 95)));
        g.fillRect(0, 0, width, height);

        // Viền vàng kim khung quảng cáo
        g.setColor(new Color(250, 204, 21));
        g.setStroke(new BasicStroke(6));
        g.drawRect(24, 24, width - 48, height - 48);

        // Tiêu đề chính (In hoa, vàng rực)
        g.setColor(new Color(250, 204, 21));
        g.setFont(new Font("SansSerif", Font.BOLD, 56));
        g.drawString(title.toUpperCase(), 65, 165);

        // Dòng khuyến mãi nổi bật (Trắng sáng)
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 38));
        g.drawString(promo, 65, 255);

        // Nút Kêu gọi hành động (CTA)
        g.setColor(new Color(220, 38, 38));
        g.fillRoundRect(65, 320, 310, 74, 20, 20);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 30));
        g.drawString("ĐẶT NGAY HÔM NAY", 88, 368);

        // Thanh thông tin liên hệ ở chân biển quảng cáo
        g.setColor(new Color(17, 24, 39, 220));
        g.fillRect(27, height - 95, width - 54, 68);
        g.setColor(new Color(253, 224, 71));
        g.setFont(new Font("SansSerif", Font.BOLD, 26));
        g.drawString("HOTLINE: " + contact, 65, height - 50);

        g.dispose();
        java.io.File out = new java.io.File(outputFileName);
        ImageIO.write(banner, "png", out);
        return out;
    }
}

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

        // Làm sạch prompt để đảm bảo API vẽ ảnh AI luôn nhận diện chuẩn 100%
        String cleanPrompt = bgPrompt.replaceAll("[\\r\\n\"\\']", " ").replaceAll("\\s+", " ").trim();
        if (cleanPrompt.length() > 140) cleanPrompt = cleanPrompt.substring(0, 140);
        bgImage = generateAiBackground(cleanPrompt);
        if (bgImage == null) {
            try {
                String kw = URLEncoder.encode(cleanPrompt, StandardCharsets.UTF_8);
                HttpRequest req = HttpRequest.newBuilder()
                        .uri(URI.create("https://pollinations.ai" + kw + "?width=1024&height=768&nologo=true"))
                        .timeout(Duration.ofSeconds(15))
                        .GET().build();
                HttpResponse<byte[]> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() == 200 && resp.body() != null && resp.body().length > 1000) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp.body()));
                }
            } catch (Exception ignored) {}
        }
        if (bgImage == null) {
            try {
                HttpRequest req2 = HttpRequest.newBuilder()
                        .uri(URI.create("https://picsum.photos"))
                        .timeout(Duration.ofSeconds(10))
                        .GET().build();
                HttpResponse<byte[]> resp2 = CLIENT.send(req2, HttpResponse.BodyHandlers.ofByteArray());
                if (resp2.statusCode() == 200) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp2.body()));
                }
            } catch (Exception ignored) {}
        }

        // 2. Tạo khung vẽ Postcard
        BufferedImage postcard = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = postcard.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (bgImage != null) {
            g2d.drawImage(bgImage, 0, 0, width, height, null);
        } else {
            // Nền Gradient nghệ thuật dự phòng
            GradientPaint gp = new GradientPaint(0, 0, new Color(28, 40, 51), width, height, new Color(30, 58, 138));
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

    public static String translateViToEn(String text) {
        if (text != null && text.startsWith("[RAW_EN]")) return text.substring(8).trim() + ", cinematic wide shot, epic lighting, highly detailed, masterpiece, 8k, no text, no watermark";
        if (text == null || text.trim().isEmpty()) return "";
        String cleanVi = text.replaceAll("(?i)^(cho tôi|vẽ cho tôi|tạo ảnh|vẽ giúp|vẽ)\\s+", "").trim();
        String extra = ", cinematic wide shot, epic lighting, highly detailed, masterpiece, 8k";
        if (!cleanVi.contains("\"") && !cleanVi.toLowerCase().contains("chữ")) {
            extra += ", no text, no watermark";
        }
        try {
            String encoded = java.net.URLEncoder.encode(cleanVi, java.nio.charset.StandardCharsets.UTF_8);
            String url = "https://api.mymemory.translated.net/get?q=" + encoded + "&langpair=vi|en";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .timeout(Duration.ofSeconds(10))
                    .GET().build();
            HttpResponse<String> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (res.statusCode() == 200) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"translatedText\":\s*\"((?:\\\\.|[^\\\\\"])*)\"").matcher(res.body());
                if (m.find()) {
                    String tr = m.group(1).replace("\\\"", "\"").trim();
                    if (!tr.isEmpty() && !tr.equalsIgnoreCase(cleanVi)) {
                        return tr + extra;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[TRANSLATE ERROR]: " + e.getMessage());
        }
        return cleanVi + extra;
    }

    public static BufferedImage generateAiBackground(String promptText) {
        try {
            String enPrompt = translateViToEn(promptText); promptText = enPrompt; System.out.println("EN_PROMPT: " + enPrompt);
            String cfAcc = System.getenv("CF_ACCOUNT_ID");
            String cfToken = System.getenv("CF_API_TOKEN");
            if (cfAcc != null && !cfAcc.isEmpty() && cfToken != null && !cfToken.isEmpty()) {
                String cfUrl = "https://" + "api." + "cloudflare.com/client/v4/accounts/" + cfAcc + "/ai/run/@cf/black-forest-labs/flux-1-schnell";
                String safeEn = enPrompt.replaceAll("[^a-zA-Z0-9 ,.-]", " ").replaceAll("\\s+", " ").trim();
            System.out.println("[FINAL CLOUDFLARE PROMPT]: " + safeEn);
            String jsonBody = "{\"prompt\": \"" + safeEn + "\", \"steps\": 4}";
                HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(cfUrl))
                    .header("Authorization", "Bearer " + cfToken)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(45))
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
                HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"image\"\\s*:\\s*\"([A-Za-z0-9+\\/=]+)\"").matcher(resp.body());
                    if (m.find()) {
                        byte[] imgBytes = java.util.Base64.getDecoder().decode(m.group(1));
                        BufferedImage img = ImageIO.read(new ByteArrayInputStream(imgBytes));
                        if (img != null) return img;
                    }
                }
            }
            System.err.println("[CLOUDFLARE AI ERROR]: Khong the tao anh AI tu Cloudflare.");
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

    public static java.util.List<String> wrapBannerText(String text, FontMetrics fm, int maxWidth) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder cur = new StringBuilder();
        for (String w : words) {
            if (fm.stringWidth(cur + (cur.length() > 0 ? " " : "") + w) <= maxWidth) {
                if (cur.length() > 0) cur.append(" ");
                cur.append(w);
            } else {
                if (cur.length() > 0) lines.add(cur.toString());
                cur = new StringBuilder(w);
            }
        }
        if (cur.length() > 0) lines.add(cur.toString());
        return lines;
    }

    public static java.io.File createBanner(String theme, String title, String promo, String contact, String outputFileName) throws Exception {
        int width = 1200, height = 628;
        BufferedImage bg = generateAiBackground(theme);
        BufferedImage banner = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = banner.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        // Vẽ nền chuẩn tỷ lệ (Center Crop - không bị kéo dẹt ảnh)
        if (bg != null) {
            double targetRatio = (double) width / height;
            double imgRatio = (double) bg.getWidth() / bg.getHeight();
            int sx = 0, sy = 0, sw = bg.getWidth(), sh = bg.getHeight();
            if (imgRatio > targetRatio) {
                sw = (int) (bg.getHeight() * targetRatio);
                sx = (bg.getWidth() - sw) / 2;
            } else {
                sh = (int) (bg.getWidth() / targetRatio);
                sy = (bg.getHeight() - sh) / 2;
            }
            g.drawImage(bg, 0, 0, width, height, sx, sy, sx + sw, sy + sh, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), width, height, new Color(30, 58, 138)));
            g.fillRect(0, 0, width, height);
        }

        // Phủ lớp gradient đậm bên trái để chữ nổi bật rõ ràng, giữ phần ảnh đẹp bên phải
        g.setPaint(new GradientPaint(0, 0, new Color(10, 15, 28, 235), (int)(width * 0.85), 0, new Color(10, 15, 28, 70)));
        g.fillRect(0, 0, width, height);

        // Khung viền kép sang trọng
        g.setColor(new Color(250, 204, 21, 200));
        g.setStroke(new BasicStroke(4));
        g.drawRect(22, 22, width - 44, height - 44);

        // Nhãn nhỏ phía trên tiêu đề
        g.setColor(new Color(56, 189, 248));
        g.setFont(new Font("SansSerif", Font.BOLD, 22));
        g.drawString("★ CHƯƠNG TRÌNH ƯU ĐÃI ĐẶC BIỆT", 65, 88);

        // Tiêu đề chính (Tự động xuống dòng tối đa 2 dòng, không tràn viền)
        g.setColor(new Color(250, 204, 21));
        Font titleFont = new Font("SansSerif", Font.BOLD, 56);
        g.setFont(titleFont);
        java.util.List<String> titleLines = wrapBannerText(title.toUpperCase(), g.getFontMetrics(), 760);
        int curY = 152;
        for (int i = 0; i < Math.min(titleLines.size(), 2); i++) {
            g.drawString(titleLines.get(i), 65, curY);
            curY += 66;
        }

        // Dòng khuyến mãi (Tự động viết hoa chữ đầu & xuống dòng)
        String cleanPromo = promo.isEmpty() ? "" : promo.substring(0, 1).toUpperCase() + promo.substring(1);
        g.setColor(Color.WHITE);
        Font promoFont = new Font("SansSerif", Font.BOLD, 34);
        g.setFont(promoFont);
        java.util.List<String> promoLines = wrapBannerText(cleanPromo, g.getFontMetrics(), 740);
        curY += 12;
        for (int i = 0; i < Math.min(promoLines.size(), 2); i++) {
            g.drawString(promoLines.get(i), 65, curY);
            curY += 44;
        }

        // Nút Kêu gọi hành động (CTA) hiện đại có viền sáng
        int btnY = Math.max(curY + 18, 355);
        g.setColor(new Color(220, 38, 38));
        g.fillRoundRect(65, btnY, 330, 68, 18, 18);
        g.setColor(new Color(254, 202, 202));
        g.setStroke(new BasicStroke(2));
        g.drawRoundRect(65, btnY, 330, 68, 18, 18);
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        g.drawString("ĐẶT NGAY HÔM NAY", 92, btnY + 44);

        // Thanh thông tin liên hệ ở chân biển quảng cáo
        g.setColor(new Color(15, 23, 42, 235));
        g.fillRect(24, height - 88, width - 48, 64);
        g.setColor(new Color(250, 204, 21));
        g.fillRect(24, height - 88, 10, 64);
        g.setColor(new Color(253, 224, 71));
        g.setFont(new Font("SansSerif", Font.BOLD, 25));
        g.drawString("HOTLINE: " + contact, 58, height - 47);

        g.dispose();
        java.io.File out = new java.io.File(outputFileName);
        ImageIO.write(banner, "png", out);
        return out;
    }

    public static java.io.File createBusinessCard(String theme, String name, String title, String phone, String extra, String outputFileName) throws Exception {
        int width = 1050, height = 600;
        String bgPrompt = (theme == null || theme.trim().isEmpty())
                ? "luxury dark minimalist business card background, subtle gold lines"
                : theme + ", luxury minimalist business card background";
        BufferedImage bg = generateAiBackground(bgPrompt);
        BufferedImage card = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = card.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        if (bg != null) {
            double targetRatio = (double) width / height;
            double imgRatio = (double) bg.getWidth() / bg.getHeight();
            int sx = 0, sy = 0, sw = bg.getWidth(), sh = bg.getHeight();
            if (imgRatio > targetRatio) {
                sw = (int) (bg.getHeight() * targetRatio);
                sx = (bg.getWidth() - sw) / 2;
            } else {
                sh = (int) (bg.getWidth() / targetRatio);
                sy = (bg.getHeight() - sh) / 2;
            }
            g.drawImage(bg, 0, 0, width, height, sx, sy, sx + sw, sy + sh, null);
        } else {
            g.setPaint(new GradientPaint(0, 0, new Color(15, 23, 42), width, height, new Color(30, 58, 138)));
            g.fillRect(0, 0, width, height);
        }

        // Phủ lớp gradient đậm giúp chữ nổi bật sang trọng
        g.setPaint(new GradientPaint(0, 0, new Color(10, 15, 28, 235), width, height, new Color(15, 23, 42, 195)));
        g.fillRect(0, 0, width, height);

        // Khung viền kép vàng sang trọng
        g.setColor(new Color(250, 204, 21, 210));
        g.setStroke(new BasicStroke(4));
        g.drawRect(24, 24, width - 48, height - 48);
        g.setStroke(new BasicStroke(1));
        g.drawRect(34, 34, width - 68, height - 68);

        // Thanh nhấn vàng bên trái tên
        g.setColor(new Color(250, 204, 21));
        g.fillRect(75, 115, 10, 145);

        // Tên cá nhân / Thương hiệu
        g.setColor(new Color(250, 204, 21));
        g.setFont(new Font("SansSerif", Font.BOLD, 52));
        g.drawString(name.toUpperCase(), 110, 175);

        // Chức danh / Lĩnh vực
        g.setColor(Color.WHITE);
        g.setFont(new Font("SansSerif", Font.PLAIN, 30));
        g.drawString(title, 110, 235);

        // Đường kẻ phân cách tinh tế
        g.setColor(new Color(250, 204, 21, 140));
        g.fillRect(75, 330, width - 150, 2);

        // Số điện thoại & Thông tin liên hệ
        g.setColor(new Color(253, 224, 71));
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        g.drawString("HOTLINE: " + phone, 75, 405);

        if (extra != null && !extra.trim().isEmpty()) {
            g.setColor(new Color(226, 232, 240));
            g.setFont(new Font("SansSerif", Font.PLAIN, 24));
            g.drawString(extra, 75, 465);
        }

        g.dispose();
        java.io.File out = new java.io.File(outputFileName);
        ImageIO.write(card, "png", out);
        return out;
    }
}

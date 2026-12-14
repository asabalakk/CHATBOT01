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

        String cleanPrompt = bgPrompt.replaceAll("[\\r\\n\"\\']", " ").replaceAll("\\s+", " ").trim();
        if (cleanPrompt.length() > 120) cleanPrompt = cleanPrompt.substring(0, 120);

        // 1. Tải tranh minh họa nghệ thuật
        bgImage = generateAiBackground(cleanPrompt);
        if (bgImage == null) {
            try {
                String kw = URLEncoder.encode(cleanPrompt + ", bright watercolor illustration art", StandardCharsets.UTF_8).replace("+", "%20");
                String u1 = "https://" + "image.pollinations.ai/prompt/" + kw + "?width=880&height=360&nologo=true";
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(u1)).timeout(Duration.ofSeconds(18)).GET().build();
                HttpResponse<byte[]> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() == 200 && resp.body() != null && resp.body().length > 1500) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp.body()));
                }
            } catch (Exception ignored) {}
        }
        if (bgImage == null) {
            try {
                String u2 = "https://" + "picsum.photos/880/360";
                HttpRequest req2 = HttpRequest.newBuilder().uri(URI.create(u2)).timeout(Duration.ofSeconds(12)).GET().build();
                HttpResponse<byte[]> resp2 = CLIENT.send(req2, HttpResponse.BodyHandlers.ofByteArray());
                if (resp2.statusCode() == 200 && resp2.body() != null && resp2.body().length > 1500) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp2.body()));
                }
            } catch (Exception ignored) {}
        }

        // 2. Tạo nền giấy kem mỹ thuật Vintage chuẩn Bưu thiếp
        BufferedImage postcard = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D g2d = postcard.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);

        GradientPaint paperGp = new GradientPaint(0, 0, new Color(248, 243, 233), width, height, new Color(236, 226, 208));
        g2d.setPaint(paperGp);
        g2d.fillRect(0, 0, width, height);

        // Khung viền cổ điển mảnh mai
        g2d.setColor(new Color(180, 160, 130, 140));
        g2d.setStroke(new BasicStroke(2));
        g2d.drawRect(22, 22, width - 44, height - 44);

        // 3. Tiêu đề POSTCARD & Con tem AIR MAIL góc phải trên
        g2d.setColor(new Color(55, 65, 81));
        g2d.setFont(new Font("DejaVu Serif", Font.BOLD, 42));
        g2d.drawString("POSTCARD", 385, 78);

        g2d.setColor(new Color(107, 114, 128));
        g2d.setFont(new Font("DejaVu Sans", Font.PLAIN, 15));
        g2d.drawString("G R E E T I N G S   F R O M   A N G E L   A I", 355, 102);

        // Vẽ con tem góc phải
        g2d.setColor(new Color(242, 210, 185));
        g2d.fillRect(885, 38, 86, 96);
        g2d.setColor(new Color(180, 110, 85));
        g2d.setStroke(new BasicStroke(2, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{4}, 0));
        g2d.drawRect(885, 38, 86, 96);
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRect(891, 44, 74, 84);
        g2d.setFont(new Font("DejaVu Sans", Font.BOLD, 11));
        g2d.drawString("AIR MAIL", 902, 62);
        g2d.setFont(new Font("DejaVu Serif", Font.BOLD, 20));
        g2d.drawString("VIP", 908, 92);
        g2d.setFont(new Font("DejaVu Sans", Font.PLAIN, 10));
        g2d.drawString("POSTAGE", 903, 118);

        // Dấu mộc bưu điện lượn sóng bên cạnh tem
        g2d.setColor(new Color(120, 113, 108, 160));
        for (int w = 0; w < 4; w++) {
            int wy = 65 + w * 11;
            g2d.drawArc(800, wy - 4, 25, 8, 0, 180);
            g2d.drawArc(825, wy - 4, 25, 8, 180, 180);
            g2d.drawArc(850, wy - 4, 25, 8, 0, 180);
        }

        // 4. Khung tranh minh họa nghệ thuật ở giữa (880 x 355)
        int imgX = 72, imgY = 148, imgW = 880, imgH = 355;
        g2d.setColor(new Color(35, 35, 45));
        g2d.fillRect(imgX - 6, imgY - 6, imgW + 12, imgH + 12);
        g2d.setColor(new Color(195, 180, 155));
        g2d.drawRect(imgX - 6, imgY - 6, imgW + 12, imgH + 12);

        if (bgImage != null) {
            double targetRatio = (double) imgW / imgH;
            double imgRatio = (double) bgImage.getWidth() / bgImage.getHeight();
            int sx = 0, sy = 0, sw = bgImage.getWidth(), sh = bgImage.getHeight();
            if (imgRatio > targetRatio) {
                sw = (int) (bgImage.getHeight() * targetRatio);
                sx = (bgImage.getWidth() - sw) / 2;
            } else {
                sh = (int) (bgImage.getWidth() / targetRatio);
                sy = (bgImage.getHeight() - sh) / 2;
            }
            // Cắt bỏ 32px cạnh dưới để loại bỏ hoàn toàn watermark góc ảnh
            int cleanSh = Math.max(50, sh - 32);
            g2d.drawImage(bgImage, imgX, imgY, imgX + imgW, imgY + imgH, sx, sy, sx + sw, sy + cleanSh, null);
        } else {
            GradientPaint fallbackArt = new GradientPaint(imgX, imgY, new Color(214, 234, 248), imgX + imgW, imgY + imgH, new Color(250, 219, 216));
            g2d.setPaint(fallbackArt);
            g2d.fillRect(imgX, imgY, imgW, imgH);
        }

        // 5. Khu vực lời nhắn bên trái & TO / FROM bên phải ở phía dưới
        int botY = 528;
        // Khung lời nhắn trái
        g2d.setColor(new Color(175, 158, 132));
        g2d.setStroke(new BasicStroke(1.5f));
        g2d.drawRect(72, botY, 470, 185);

        g2d.setColor(new Color(100, 116, 139));
        g2d.setFont(new Font("DejaVu Sans", Font.BOLD, 13));
        g2d.drawString("A LITTLE NOTE FOR YOU", 90, botY + 26);

        g2d.setColor(new Color(45, 55, 72));
        g2d.setFont(new Font("DejaVu Serif", Font.PLAIN, 21));
        String finalWish = (wishText == null || wishText.trim().isEmpty())
                ? "Kính chúc Quý khách sức khỏe, bình an và thành công rực rỡ!"
                : wishText.trim();
        drawWrappedText(g2d, finalWish, 72 + 235, botY + 95, 430, 30);

        // Khu vực TO / FROM bên phải
        int rightX = 575;
        g2d.setColor(new Color(75, 85, 99));
        g2d.setFont(new Font("DejaVu Sans", Font.BOLD, 18));
        g2d.drawString("TO:", rightX, botY + 35);
        g2d.drawString("FROM:", rightX, botY + 135);

        g2d.setColor(new Color(156, 163, 175));
        g2d.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 0, new float[]{5}, 0));
        g2d.drawLine(rightX + 45, botY + 35, 950, botY + 35);
        g2d.drawLine(rightX, botY + 75, 950, botY + 75);
        g2d.drawLine(rightX + 72, botY + 135, 950, botY + 135);
        g2d.drawLine(rightX, botY + 175, 950, botY + 175);

        // Dòng chân trang nhỏ
        g2d.setColor(new Color(120, 113, 108));
        g2d.setFont(new Font("DejaVu Sans", Font.PLAIN, 12));
        g2d.drawString("•  made with love   •   angel ai studio   •   keep exploring  •", 355, 736);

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


    


    


    public static void ensureSingleTemplate(int id) {
        System.setProperty("java.awt.headless", "true");
        java.io.File dir = new java.io.File("templates");
        if (!dir.exists()) dir.mkdirs();
        java.io.File f = new java.io.File("templates/" + id + ".jpg");

        java.awt.Color[][] themes = {
            {new java.awt.Color(255, 223, 186), new java.awt.Color(255, 179, 186), new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(214, 48, 49),   new java.awt.Color(253, 203, 110), new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(129, 236, 236), new java.awt.Color(85, 239, 196),  new java.awt.Color(0, 148, 50)},
            {new java.awt.Color(255, 240, 245), new java.awt.Color(255, 182, 193), new java.awt.Color(232, 67, 147)},
            {new java.awt.Color(255, 250, 205), new java.awt.Color(255, 228, 181), new java.awt.Color(225, 112, 85)},
            {new java.awt.Color(223, 230, 233), new java.awt.Color(178, 190, 195), new java.awt.Color(45, 52, 54)},
            {new java.awt.Color(255, 118, 117), new java.awt.Color(253, 203, 110), new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(253, 121, 168), new java.awt.Color(255, 234, 167), new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(255, 234, 167), new java.awt.Color(250, 177, 160), new java.awt.Color(211, 84, 0)},
            {new java.awt.Color(224, 247, 250), new java.awt.Color(248, 187, 208), new java.awt.Color(173, 20, 87)},
            {new java.awt.Color(248, 165, 194), new java.awt.Color(247, 143, 179), new java.awt.Color(196, 69, 105)},
            {new java.awt.Color(116, 185, 255), new java.awt.Color(162, 155, 254), new java.awt.Color(9, 132, 227)},
            {new java.awt.Color(255, 234, 167), new java.awt.Color(129, 236, 236), new java.awt.Color(0, 148, 50)},
            {new java.awt.Color(255, 221, 225), new java.awt.Color(238, 156, 167), new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(162, 155, 254), new java.awt.Color(253, 121, 168), new java.awt.Color(108, 92, 231)},
            {new java.awt.Color(214, 48, 49),   new java.awt.Color(0, 148, 50),    new java.awt.Color(214, 48, 49)},
            {new java.awt.Color(25, 42, 86),    new java.awt.Color(251, 197, 49),  new java.awt.Color(225, 177, 44)},
            {new java.awt.Color(223, 249, 251), new java.awt.Color(199, 236, 238), new java.awt.Color(34, 166, 179)},
            {new java.awt.Color(255, 107, 129), new java.awt.Color(255, 165, 2),   new java.awt.Color(232, 67, 147)},
            {new java.awt.Color(130, 204, 221), new java.awt.Color(250, 211, 144), new java.awt.Color(10, 61, 98)}
        };
        String[] headers = {
            "HAPPY BIRTHDAY", "CHÚC MỪNG NĂM MỚI", "CHÚC SỨC KHỎE", "HAPPY WEDDING",
            "XIN CHÂN THÀNH CẢM ƠN", "THÀNH KÍNH PHÂN ƯU", "KHAI TRƯƠNG HỒNG PHÁT", "CHÚC MỪNG NGÀY PHỤ NỮ",
            "GỬI NGƯỜI BẠN NHỎ ĐÁNG YÊU", "THƯƠNG TẶNG BẠN", "KỶ NIỆM NGÀY CƯỚI", "CHÚC MỪNG TỐT NGHIỆP",
            "MỪNG TÂN GIA NHÀ MỚI", "MỪNG ĐẦY THÁNG / THÔI NÔI", "TRI ÂN THẦY CÔ 20/11", "MERRY CHRISTMAS",
            "VUI TẾT TRUNG THU", "LỜI XIN LỖI CHÂN THÀNH", "GỬI NGƯỜI THƯƠNG", "CHÀO NGÀY MỚI TỐT LÀNH"
        };

        int idx = (id >= 1 && id <= 20) ? (id - 1) : 0;
        try {
            int w = 800, h = 800;
            java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = img.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

            java.awt.Color[] c = themes[idx];
            g.setPaint(new java.awt.GradientPaint(0, 0, c[0], w, h, c[1]));
            g.fillRect(0, 0, w, h);

            g.setColor(new java.awt.Color(255, 255, 255, 215));
            g.fillRoundRect(45, 45, w - 90, h - 90, 45, 45);
            g.setColor(c[2]);
            g.setStroke(new java.awt.BasicStroke(5));
            g.drawRoundRect(58, 58, w - 116, h - 116, 35, 35);

            int cx = w / 2, cy = 155;
            if (id == 9) {
                g.setColor(new java.awt.Color(243, 156, 18));
                g.fillPolygon(new int[]{cx - 85, cx - 75, cx - 50}, new int[]{cy - 15, cy - 45, cy - 22}, 3);
                g.fillPolygon(new int[]{cx - 15, cx - 25, cx - 50}, new int[]{cy - 15, cy - 45, cy - 22}, 3);
                g.fillOval(cx - 85, cy - 25, 70, 55);
                g.setColor(java.awt.Color.WHITE);
                g.fillOval(cx - 68, cy - 8, 10, 10);
                g.fillOval(cx - 42, cy - 8, 10, 10);
                g.setColor(java.awt.Color.DARK_GRAY);
                g.fillOval(cx - 65, cy - 6, 5, 5);
                g.fillOval(cx - 39, cy - 6, 5, 5);
                g.setColor(java.awt.Color.PINK);
                g.fillOval(cx - 54, cy + 5, 8, 6);

                g.setColor(new java.awt.Color(160, 100, 60));
                g.fillOval(cx + 15, cy - 25, 70, 55);
                g.fillOval(cx + 5, cy - 20, 20, 42);
                g.fillOval(cx + 75, cy - 20, 20, 42);
                g.setColor(java.awt.Color.WHITE);
                g.fillOval(cx + 32, cy - 8, 10, 10);
                g.fillOval(cx + 58, cy - 8, 10, 10);
                g.setColor(java.awt.Color.BLACK);
                g.fillOval(cx + 35, cy - 6, 5, 5);
                g.fillOval(cx + 61, cy - 6, 5, 5);
                g.fillOval(cx + 45, cy + 4, 10, 8);
            } else if (id == 4 || id == 11 || id == 18 || id == 19) {
                g.setColor(new java.awt.Color(232, 67, 147));
                g.fillOval(cx - 32, cy - 25, 34, 34);
                g.fillOval(cx - 2, cy - 25, 34, 34);
                g.fillPolygon(new int[]{cx - 32, cx + 32, cx}, new int[]{cy - 5, cy - 5, cy + 32}, 3);
            } else if (id == 1 || id == 14) {
                g.setColor(new java.awt.Color(255, 118, 117));
                g.fillRoundRect(cx - 45, cy - 5, 90, 35, 10, 10);
                g.setColor(new java.awt.Color(253, 203, 110));
                g.fillRoundRect(cx - 30, cy - 28, 60, 25, 8, 8);
                g.setColor(java.awt.Color.WHITE);
                g.fillRect(cx - 3, cy - 45, 6, 17);
                g.setColor(java.awt.Color.ORANGE);
                g.fillOval(cx - 5, cy - 56, 10, 13);
            } else if (id == 2 || id == 7 || id == 8 || id == 10 || id == 15) {
                g.setColor(c[2]);
                for (int a = 0; a < 5; a++) {
                    double rad = Math.toRadians(a * 72);
                    int px = cx + (int)(Math.cos(rad) * 22) - 16;
                    int py = cy + (int)(Math.sin(rad) * 22) - 16;
                    g.fillOval(px, py, 32, 32);
                }
                g.setColor(new java.awt.Color(253, 203, 110));
                g.fillOval(cx - 14, cy - 14, 28, 28);
            } else if (id == 16) {
                g.setColor(new java.awt.Color(0, 148, 50));
                g.fillPolygon(new int[]{cx, cx - 35, cx + 35}, new int[]{cy - 40, cy - 5, cy - 5}, 3);
                g.fillPolygon(new int[]{cx, cx - 45, cx + 45}, new int[]{cy - 20, cy + 20, cy + 20}, 3);
                g.setColor(new java.awt.Color(121, 85, 72));
                g.fillRect(cx - 8, cy + 20, 16, 16);
                g.setColor(java.awt.Color.ORANGE);
                g.fillOval(cx - 8, cy - 48, 16, 16);
            } else if (id == 17 || id == 20) {
                g.setColor(new java.awt.Color(253, 203, 110));
                g.fillOval(cx - 30, cy - 30, 60, 60);
            } else if (id == 12 || id == 13) {
                g.setColor(c[2]);
                g.fillPolygon(new int[]{cx, cx - 45, cx + 45}, new int[]{cy - 35, cy, cy}, 3);
                g.fillRect(cx - 30, cy, 60, 32);
            } else {
                g.setColor(c[2]);
                g.fillOval(cx - 26, cy - 26, 26, 26);
                g.fillOval(cx, cy - 26, 26, 26);
                g.fillOval(cx - 26, cy, 26, 26);
                g.fillOval(cx, cy, 26, 26);
            }

            g.setColor(c[2]);
            g.setFont(new java.awt.Font("DejaVu Sans", java.awt.Font.BOLD, 24));
            java.awt.FontMetrics fmH = g.getFontMetrics();
            String hText = headers[idx];
            g.drawString(hText, (w - fmH.stringWidth(hText)) / 2, cy + 72);

            g.setStroke(new java.awt.BasicStroke(2));
            g.drawLine(cx - 120, h - 120, cx + 120, h - 120);

            g.dispose();
            javax.imageio.ImageIO.write(img, "jpg", f);
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static java.io.File createFromTemplate(int templateId, String text, String outputFileName) throws Exception {
        ensureSingleTemplate(templateId);

        java.io.File templateFile = new java.io.File("templates/" + templateId + ".jpg");
        if (!templateFile.exists()) {
            throw new Exception("Chưa có file ảnh mẫu số " + templateId);
        }

        BufferedImage image = ImageIO.read(templateFile);
        int width = image.getWidth();
        int height = image.getHeight();

        Graphics2D g2d = image.createGraphics();
        g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);

        Color[] palette = new Color[] {
            new Color(190, 24, 93),   // 1. Sinh nhat
            new Color(183, 28, 28),   // 2. Nam moi
            new Color(27, 94, 32),    // 3. Suc khoe
            new Color(173, 20, 87),   // 4. Dam cuoi
            new Color(216, 67, 21),   // 5. Cam on
            new Color(55, 71, 79),    // 6. Chia buon
            new Color(191, 54, 12),   // 7. Khai truong
            new Color(156, 39, 176),  // 8. 8/3 - 20/10
            new Color(13, 71, 161),   // 9. Meo, cho
            new Color(106, 27, 154),  // 10. Hoa
            new Color(136, 14, 79),   // 11. Ky niem ngay cuoi
            new Color(26, 35, 126),   // 12. Tot nghiep
            new Color(230, 81, 0),    // 13. Tan gia
            new Color(0, 96, 100),    // 14. Day thang
            new Color(27, 94, 32),    // 15. Nha giao 20/11
            new Color(183, 28, 28),   // 16. Giang sinh
            new Color(216, 67, 21),   // 17. Trung thu
            new Color(74, 20, 140),   // 18. Xin loi
            new Color(194, 24, 91),   // 19. To tinh
            new Color(1, 87, 155)     // 20. Chao ngay moi
        };
        Color textColor = (templateId >= 1 && templateId <= palette.length) ? palette[templateId - 1] : new Color(35, 35, 45);
        int fontStyle = (templateId == 4 || templateId == 8 || templateId == 10 || templateId == 11 || templateId == 19)
                        ? (Font.BOLD | Font.ITALIC) : Font.BOLD;
        String fontName = (templateId % 2 == 0) ? "DejaVu Serif" : "DejaVu Sans";

        int fontSize = Math.max(34, width / 17);
        Font font = new Font(fontName, fontStyle, fontSize);
        g2d.setFont(font);
        FontMetrics fm = g2d.getFontMetrics();

        int maxTextWidth = (int) (width * 0.68);
        List<String> lines = new ArrayList<>();
        String[] words = text.split("\\s+");
        StringBuilder currentLine = new StringBuilder();
        for (String word : words) {
            if (fm.stringWidth(currentLine + " " + word) <= maxTextWidth) {
                if (currentLine.length() > 0) currentLine.append(" ");
                currentLine.append(word);
            } else {
                if (currentLine.length() > 0) lines.add(currentLine.toString());
                currentLine = new StringBuilder(word);
            }
        }
        if (currentLine.length() > 0) lines.add(currentLine.toString());

        int lineHeight = (int) (fm.getHeight() * 1.15);
        int totalTextHeight = lines.size() * lineHeight;
        int startY = (height - totalTextHeight) / 2 + fm.getAscent();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            int textWidth = fm.stringWidth(line);
            int x = (width - textWidth) / 2;
            int y = startY + (i * lineHeight);

            g2d.setColor(new Color(0, 0, 0, 35));
            g2d.drawString(line, x + 2, y + 2);

            g2d.setColor(textColor);
            g2d.drawString(line, x, y);
        }

        g2d.dispose();
        java.io.File output = new java.io.File(outputFileName);
        ImageIO.write(image, "jpg", output);
        return output;
    }
}

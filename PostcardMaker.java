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

    public static String translateViToEn(String text) {
        String low = text.trim().toLowerCase();
        String[][] dict = {
            {"thiên sứ", "celestial angel with glowing wings"}, {"ác ma", "dark terrifying demon with horns and glowing eyes"},
            {"ác quỷ", "fearsome demon lord with dark wings and fire"}, {"ma vương", "dark demon king on throne"},
            {"tiên nữ", "wide full-body cinematic shot from afar of a radiant fantasy goddess of light standing in a grand celestial temple, wearing flowing luminous white and gold silk robes, glowing golden wings and halo, dramatic volumetric light rays, epic fantasy art, 8k, no text, no watermark"}, {"tiên", "ethereal fairy goddess"}, {"cây súng", "futuristic sci-fi laser blaster prop, studio lighting"}, {"khẩu súng", "sleek cyberpunk plasma rifle prop"}, {"súng", "futuristic sci-fi blaster weapon, detailed concept art"}, {"thiên thần", "celestial angel with glowing feathered wings"}, {"thiên sứ", "celestial seraph angel with glowing wings"}, {"ly cafe", "a single glass cup of iced coffee on a table, close-up product photography"}, {"bao lì xì", "luxury Lunar New Year money envelope packaging mockup"}, {"cà phê", "a single cup of hot coffee on a table, close-up"}, {"rồng", "majestic dragon"},
            {"phượng hoàng", "glowing phoenix bird made of fire"}, {"chiến binh", "armored warrior"},
            {"công chúa", "beautiful royal princess"}, {"hoàng tử", "handsome royal prince"}
        };
        try {
            String gemKey = System.getenv("GEMINI_API_KEY"); if (gemKey == null || gemKey.isEmpty()) gemKey = System.getenv("GEMINI_API_KEY1"); if (gemKey == null || gemKey.isEmpty()) gemKey = System.getenv("GEMINI_API_KEY2"); if (gemKey == null || gemKey.isEmpty()) gemKey = System.getenv("GEMINI_API_KEY3");
            if (gemKey != null && !gemKey.isEmpty()) {
                String gUrl = "https://googleapis.com" + gemKey;
                String gPrompt = "You are an elite AI Art Director. Convert this Vietnamese request into a vivid English image prompt. Rules: 1) Start with camera framing (e.g. Wide full-body cinematic shot for characters, or Centered studio product shot for single objects). 2) Remove filler words (cho toi, ve, tao anh). 3) For characters/goddesses, describe elaborate glowing fantasy attire, radiant aura, and epic scenery, NOT close-up face. 4) For objects/items without people, enforce: isolated object, no humans. 5) Rephrase weapons/guns into sci-fi energy props. 6) End with: masterpiece, 8k, no text, no watermark. Output ONLY the English prompt. Request: " + text;
                String cleanPrompt = gPrompt.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ").replace("\r", " ");
                String gBody = "{\"contents\":[{\"parts\":[{\"text\":\"" + cleanPrompt + "\"}]}]}";
                HttpRequest gReq = HttpRequest.newBuilder().uri(URI.create(gUrl)).header("Content-Type", "application/json").timeout(Duration.ofSeconds(15)).POST(HttpRequest.BodyPublishers.ofString(gBody)).build();
                HttpResponse<String> gResp = CLIENT.send(gReq, HttpResponse.BodyHandlers.ofString());
                if (gResp.statusCode() == 200) {
                    java.util.regex.Matcher gm = java.util.regex.Pattern.compile("\"text\":\\s*\"((?:\\\\.|[^\\\"])*)\"").matcher(gResp.body());
                    if (gm.find()) {
                        String res = gm.group(1).replace("\\n", " ").replace("\\\"", "\"").trim();
                        if (!res.isEmpty()) {
                            System.out.println("[ART DIRECTOR PROMPT]: " + res);
                            return res;
                        }
                    }
                } else {
                    System.err.println("[GEMINI ERROR]: " + gResp.statusCode() + " - " + gResp.body());
                }
            }
        } catch (Exception e) { System.err.println("[GEMINI EX]: " + e.getMessage()); }
        try {
            String cleanVi = text.replaceAll("(?i)^(cho tôi|vẽ cho tôi|tạo ảnh|vẽ giúp|vẽ)\\s+", "").trim();
            String encoded = java.net.URLEncoder.encode(cleanVi, java.nio.charset.StandardCharsets.UTF_8);
            String gtUrl = "https://translate.googleapis." + "com/translate_a/single?client=gtx&sl=vi&tl=en&dt=t&q=" + encoded;
            try {
                HttpRequest gtReq = HttpRequest.newBuilder().uri(URI.create(gtUrl)).header("User-Agent", "Mozilla/5.0").timeout(Duration.ofSeconds(10)).GET().build();
                HttpResponse<String> gtRes = CLIENT.send(gtReq, HttpResponse.BodyHandlers.ofString());
                if (gtRes.statusCode() == 200) {
                    String b = gtRes.body();
                    int p1 = b.indexOf("\"");
                    int p2 = b.indexOf("\"", p1 + 1);
                    if (p1 != -1 && p2 > p1) {
                        String tr = b.substring(p1 + 1, p2).trim();
                        if (!tr.isEmpty()) {
                            String extra = ", cinematic wide shot, epic lighting, highly detailed, masterpiece, 8k";
                            if (!cleanVi.contains("\"") && !cleanVi.toLowerCase().contains("chữ")) extra += ", no text, no watermark";
                            return tr + extra;
                        }
                    }
                }
            } catch (Exception ignored) {}
            HttpRequest mmReq = HttpRequest.newBuilder().uri(URI.create(gtUrl)).header("User-Agent", "Mozilla/5.0").timeout(Duration.ofSeconds(10)).GET().build();
            HttpResponse<String> mmResp = CLIENT.send(mmReq, HttpResponse.BodyHandlers.ofString());
            if (mmResp.statusCode() == 200) {
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("^\\[\\[\\[\"((?:\\\\.|[^\\\"])*)\"").matcher(mmResp.body());
                if (m.find()) {
                    String en = m.group(1).replace("\\\"", "\"").trim();
                    if (!en.isEmpty()) {
                        String finalPrompt = en + ", cinematic wide shot, epic lighting, highly detailed, masterpiece, 8k, no text, no watermark";
                        System.out.println("[GOOGLE TRANSLATED]: " + finalPrompt);
                        return finalPrompt;
                    }
                }
            }
        } catch (Exception e) { System.err.println("[GT EX]: " + e.getMessage()); }
        return text + ", cinematic wide shot, highly detailed, masterpiece, 8k, no text, no watermark";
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
}

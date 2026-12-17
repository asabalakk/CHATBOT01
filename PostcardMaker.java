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
                String u1 = "https://" + "image.pollinations.ai/prompt/" + kw + "?width=880&height=360&nologo=true&seed=" + java.util.concurrent.ThreadLocalRandom.current().nextInt(1, 999999999);
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(u1)).timeout(Duration.ofSeconds(18)).GET().build();
                HttpResponse<byte[]> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (resp.statusCode() == 200 && resp.body() != null && resp.body().length > 1500) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp.body()));
                }
            } catch (Exception e) { System.err.println("[IMG API ERR]: " + e.getMessage()); }
        }
        if (bgImage == null) {
            try {
                String u2 = "https://" + "picsum.photos/880/360";
                HttpRequest req2 = HttpRequest.newBuilder().uri(URI.create(u2)).timeout(Duration.ofSeconds(12)).GET().build();
                HttpResponse<byte[]> resp2 = CLIENT.send(req2, HttpResponse.BodyHandlers.ofByteArray());
                if (resp2.statusCode() == 200 && resp2.body() != null && resp2.body().length > 1500) {
                    bgImage = ImageIO.read(new ByteArrayInputStream(resp2.body()));
                }
            } catch (Exception e) { System.err.println("[IMG API ERR]: " + e.getMessage()); }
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
        g2d.drawString("POSTCARD", 385, 90);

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
        if (text != null && text.startsWith("[RAW_EN]")) {
            return text.substring(8).trim() + ", cinematic wide shot, epic lighting, highly detailed, masterpiece, 8k, no text, no watermark";
        }
        if (text == null || text.trim().isEmpty()) return "";
        String cleanVi = text.replaceAll("(?i)^(cho tôi|vẽ cho tôi|tạo ảnh|vẽ giúp|vẽ)\\s+", "").trim();
        String extra = ", full body shot from head to toe, " + new String[]{
    "standing gracefully in a heroic full-body pose",
    "sitting elegantly on a moss-covered stone ledge",
    "reclining peacefully on a bed of glowing flowers and soft grass",
    "floating mid-air in a majestic soaring pose with outstretched arms",
    "kneeling gently beside a crystal clear stream, looking toward the horizon",
    "walking forward gracefully with flowing garments trailing in the wind",
    "standing in a dynamic three-quarter turn looking back over the shoulder",
    "sitting serenely on a floating cloud with legs tucked gracefully",
    "leaning lightly against an ancient carved marble pillar",
    "lying gracefully on a shimmering crescent moon",
    "standing tall on a cliff edge with arms open to the sky",
    "dancing mid-step with swirling fabric and dynamic movement",
    "sitting thoughtfully on a wooden swing suspended from ancient branches",
    "crouching lightly on a glowing crystal outcrop in an action-ready pose",
    "standing calmly in profile gazing up at the starry sky"
}[java.util.concurrent.ThreadLocalRandom.current().nextInt(15)] + ", fully clothed in layered attire, crisp details, studio cinematic lighting, masterpiece, 8k, safe for work";
        if (!cleanVi.contains("\"") && !cleanVi.toLowerCase().contains("chữ")) {
            extra += ", no text, no watermark";
        }

        try {
            String gemEn = ChatBot.askGemini("Translate this Vietnamese image description into natural, vivid English keywords for AI image generation (translate Vietnamese idioms accurately by meaning, e.g., 'vàng ròng' = 'pure 24k solid gold', and auto-correct common Vietnamese typos like 'thổi vàng' to 'gold bars / gold ingots'). ONLY if the prompt describes a human or humanoid character, include full body shot from head to toe, camera zoomed out showing entire body and feet, " + new String[]{
    "standing gracefully in a heroic full-body pose",
    "sitting elegantly on a moss-covered stone ledge",
    "reclining peacefully on a bed of glowing flowers and soft grass",
    "floating mid-air in a majestic soaring pose with outstretched arms",
    "kneeling gently beside a crystal clear stream, looking toward the horizon",
    "walking forward gracefully with flowing garments trailing in the wind",
    "standing in a dynamic three-quarter turn looking back over the shoulder",
    "sitting serenely on a floating cloud with legs tucked gracefully",
    "leaning lightly against an ancient carved marble pillar",
    "lying gracefully on a shimmering crescent moon",
    "standing tall on a cliff edge with arms open to the sky",
    "dancing mid-step with swirling fabric and dynamic movement",
    "sitting thoughtfully on a wooden swing suspended from ancient branches",
    "crouching lightly on a glowing crystal outcrop in an action-ready pose",
    "standing calmly in profile gazing up at the starry sky"
}[java.util.concurrent.ThreadLocalRandom.current().nextInt(15)] + ", " + new String[]{"dramatic low-angle full body shot looking upward", "cinematic wide-angle full-length shot from a distance", "dynamic three-quarter angle full body view in the breeze", "elevated panoramic perspective looking down at full figure", "dramatic side-profile full body silhouette with backlighting", "sweeping diagonal composition full-length shot", "serene eye-level wide full body framing", "majestic over-the-shoulder wide perspective", "ultra-wide environmental shot showing full figure in vast scenery", "graceful walking pose in wide full-length shot", "radiant backlit full body rim-light shot from head to toe", "cinematic low-horizon wide shot with expansive sky"}[java.util.concurrent.ThreadLocalRandom.current().nextInt(12)] + ", " + new String[]{"golden sunrise over a vast sea of clouds, warm morning sunbeams", "starry twilight sky with silver crescent moonlight and glowing fireflies", "heavenly blooming cherry blossom garden bathed in soft morning sunlight", "dreamy pastel pink and purple sunset with floating sakura petals", "radiant crystal sanctuary under a glowing green and violet aurora sky", "majestic floating sky islands with waterfalls and rainbow mist", "enchanted glowing forest at dusk with luminescent blue butterflies", "grand marble celestial temple with golden pillars and divine light rays", "serene sunset beach with shimmering golden waves and pastel clouds", "magical snowy winter wonderland with sparkling ice crystals and warm lantern glow", "vibrant autumn maple grove with falling golden leaves and warm afternoon light", "dramatic crimson and gold sunset horizon with billowing cumulus clouds", "tranquil lotus pond under a glowing full moon with soft mist", "mystical waterfall oasis surrounded by glowing crystals and lush ferns", "royal rose garden archway with golden hour lens flare and floating petals", "ethereal cloud staircase leading up to a radiant celestial gate", "soft dreamy pastel morning mist over rolling lavender fields", "ancient golden palace courtyard at sunset with towering columns", "underwater coral kingdom bathed in shimmering turquoise sunbeams", "celestial observatory balcony overlooking a vibrant spiral galaxy", "sunlit bamboo forest with drifting golden leaves and serene atmosphere", "fairytale castle on a misty cliffside under a pastel rainbow sky", "glowing lantern festival night sky with warm golden bokeh lights", "majestic snow-capped mountain peak above golden clouds at dawn", "mystical ancient ruins overgrown with glowing luminous flowers"}[java.util.concurrent.ThreadLocalRandom.current().nextInt(25)] + " and wearing a flowing floor-length white silk gown, modest long-sleeved dress, layered fabric folds (never NSFW). If it describes an object, animal, or scenery, focus purely on describing the main subject clearly without adding any people or faces. Return ONLY the English translation, no quotes, no explanation: " + cleanVi, null);
            if (gemEn != null) {
                gemEn = gemEn.replace("\"", "").replace("*", "").replace("\\n", " ").trim();
                if (!gemEn.isEmpty() && !gemEn.equalsIgnoreCase(cleanVi) && gemEn.length() < 800) {
                    return gemEn + extra;
                }
            }
        } catch (Exception e) { System.err.println("[IMG API ERR]: " + e.getMessage()); }

        try {
            String encoded = java.net.URLEncoder.encode(cleanVi, java.nio.charset.StandardCharsets.UTF_8);
            String url = "https" + "://translate.googleapis." + "com/translate_a/single?client=gtx&sl=vi&tl=en&dt=t&q=" + encoded;
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .timeout(Duration.ofSeconds(10))
                    .GET().build();
            HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() == 200) {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\[\\[\\[\"([^\"]+)\"").matcher(resp.body());
                if (!m.find()) {
                    m = java.util.regex.Pattern.compile("\\[\\[\\[\"([^\"]+)\"").matcher(resp.body());
                }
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

    // ==========================================
    // LUONG 1: XU LY RIENG CHO POSTCARD & DANH THIEP
    // ==========================================
    public static BufferedImage generateAiBackground(String enThemePrompt) {
        BufferedImage cfImg = callCloudflareFlux(enThemePrompt);
        if (cfImg != null) return cfImg;

        boolean isWide = enThemePrompt != null && (enThemePrompt.contains("banner layout") || enThemePrompt.contains("wide"));
        int pw = isWide ? 1280 : 896;
        int ph = isWide ? 720 : 1152;

        String cleanEn = (enThemePrompt == null ? "" : enThemePrompt).replaceAll("[^a-zA-Z0-9 .,\\-]", " ").replaceAll("\\s+", " ").trim();
        if (cleanEn.length() > 380) cleanEn = cleanEn.substring(0, 380);
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                if (attempt > 0) Thread.sleep(2500);
                long seed = (System.currentTimeMillis() + attempt * 997) % 999999;
                String pUrl = "https://" + "image.pollinations." + "ai/prompt/"
                        + java.net.URLEncoder.encode(cleanEn + (isWide ? ", aesthetic flat commercial poster background, soft pastel studio lighting, clean composition, no text, no people" : ", octane render 3d, ultra sharp, vibrant studio lighting, masterpiece, no text"), java.nio.charset.StandardCharsets.UTF_8)
                        + "?width=" + pw + "&height=" + ph + "&model=flux&enhance=true&nologo=true&seed=" + seed;
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(pUrl)).header("User-Agent", "Mozilla/5.0").timeout(Duration.ofSeconds(35)).GET().build();
                HttpResponse<byte[]> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofByteArray());
                if (res.statusCode() == 200 && res.body() != null && res.body().length > 1500) {
                    BufferedImage img = ImageIO.read(new ByteArrayInputStream(res.body()));
                    if (img != null) return img;
                }
            } catch (Exception e) { System.err.println("[IMG API ERR " + attempt + "]: " + e.getMessage()); }
        }
        return null;
    }

    private static BufferedImage callCloudflareFlux(String enPrompt) {
        String cfAcc = System.getenv("CF_ACCOUNT_ID");
        String cfToken = System.getenv("CF_API_TOKEN");
        if (cfAcc == null || cfAcc.isEmpty() || cfToken == null || cfToken.isEmpty()) return null;

        boolean isWide = enPrompt != null && (enPrompt.contains("banner layout") || enPrompt.contains("wide"));
        int w = isWide ? 1024 : 832;
        int h = isWide ? 576 : 1152;

        String safeEn = (enPrompt == null ? "" : enPrompt).replaceAll("[\\r\\n\\t]+", " ").replaceAll("[^a-zA-Z0-9 .,\\-]", " ").replaceAll(" +", " ").trim();
        if (safeEn.length() > 700) safeEn = safeEn.substring(0, 700);
        if (safeEn.isEmpty()) safeEn = "cute pastel pink bubble tea shop banner background, 8k";

        String[] cfModels = {
            "@cf/bytedance/stable-diffusion-xl-lightning",
            "@cf/black-forest-labs/flux-1-schnell"
        };

        for (String model : cfModels) {
            try {
                String cfUrl = "https://" + "api.cloudflare." + "com/client/v4/accounts/" + cfAcc + "/ai/run/" + model;
                String jsonBody = model.contains("flux")
                    ? "{\"prompt\": \"" + safeEn + "\", \"steps\": 4}"
                    : "{\"prompt\": \"" + safeEn + "\", \"width\": " + w + ", \"height\": " + h + "}";
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(cfUrl))
                        .header("Authorization", "Bearer " + cfToken)
                        .header("Content-Type", "application/json")
                        .timeout(Duration.ofSeconds(50))
                        .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                        .build();
                HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                if (resp.statusCode() == 200) {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("\"image\"\\s*:\\s*\"([A-Za-z0-9+/=]+)\"").matcher(resp.body());
                    if (m.find()) {
                        byte[] imgBytes = java.util.Base64.getDecoder().decode(m.group(1));
                        BufferedImage img = ImageIO.read(new ByteArrayInputStream(imgBytes));
                        if (img != null) return img;
                    }
                } else {
                    System.err.println("[CF HTTP " + model + " " + resp.statusCode() + "]: " + resp.body());
                }
            } catch (Exception e) {
                System.err.println("[CF ERROR " + model + "]: " + e.getMessage());
            }
        }
        return null;
    }

    // LUONG 2: XU LY RIENG CHO LENH /TAOANH (ANH THUAN TUY)
    // ==========================================
    public static java.io.File createPureAiImage(String rawUserPrompt, String outputFileName) throws Exception {
        String enPrompt;
        if (rawUserPrompt != null && rawUserPrompt.startsWith("[SLOT_PROMPT]")) {
            enPrompt = rawUserPrompt.substring(13).trim();
        } else if (rawUserPrompt != null && rawUserPrompt.startsWith("[EDIT_SESSION:")) {
            int endIdx = rawUserPrompt.indexOf("]");
            String targetChatId = rawUserPrompt.substring(14, endIdx);
            String editReq = rawUserPrompt.substring(endIdx + 1).trim();
            enPrompt = CustomerFeedbackManager.buildEditedPrompt(targetChatId, editReq);
        } else {
            String normVi = VietnameseNormalizer.normalize(rawUserPrompt);
            enPrompt = PromptRouter.buildEnPrompt(normVi, translateViToEn(normVi));
            if (enPrompt.contains("wearing modest") || enPrompt.contains("fully dressed")) {
                enPrompt += ", no deformed face, no extra limbs";
            }
            try {
                java.nio.file.Path dictPath = java.nio.file.Paths.get("tudien_en.txt");
                if (java.nio.file.Files.exists(dictPath)) {
                    for (String l : java.nio.file.Files.readAllLines(dictPath, java.nio.charset.StandardCharsets.UTF_8)) {
                        l = l.trim();
                        if (l.toLowerCase().startsWith("ne:") && l.contains("=")) {
                            String[] p = l.substring(3).split("=", 2);
                            if (normVi.contains(p[0].trim().toLowerCase())) {
                                enPrompt += ", " + p[1].trim();
                            }
                        }
                    }
                }
            } catch (Exception cfEx) { System.err.println("[CF AI ERR]: " + cfEx.getMessage()); }
            if (outputFileName != null && outputFileName.startsWith("ai_")) {
                String[] fnParts = outputFileName.split("_");
                if (fnParts.length >= 2) {
                    CustomerFeedbackManager.saveSession(fnParts[1], normVi, enPrompt);
                }
            }
        }
        long sharpChatId = 0L;
        if (outputFileName != null && outputFileName.startsWith("ai_")) {
            String[] fnParts = outputFileName.split("_");
            if (fnParts.length >= 2) {
                try { sharpChatId = Long.parseLong(fnParts[1]); } catch (Exception ignore) {}
            }
        }
        boolean is3DStyle = enPrompt != null && (enPrompt.toLowerCase().matches(".*\\b3d\\b.*") || enPrompt.contains("[STYLE_3D]"));
                if (enPrompt != null) enPrompt = enPrompt.replace("[STYLE_3D]", "").replace("[STYLE_2D]", "").trim();
                String baseEnPrompt = enPrompt;
        enPrompt = SharpPrompt.enhance(baseEnPrompt, sharpChatId, false);
                boolean isBannerOrder = outputFileName != null && outputFileName.startsWith("orig_");
                if (!isBannerOrder) {
                    String[] artScenes = {
                        ", golden sunrise over a vast sea of clouds, warm morning sunbeams",
                        ", starry twilight sky with silver crescent moonlight and glowing fireflies",
                        ", heavenly blooming cherry blossom garden bathed in soft morning sunlight",
                        ", dreamy pastel pink and purple sunset with floating sakura petals",
                        ", radiant crystal sanctuary under a glowing green and violet aurora sky",
                        ", majestic floating sky islands with waterfalls and rainbow mist",
                        ", enchanted glowing forest at dusk with luminescent blue butterflies",
                        ", grand marble celestial temple with golden pillars and divine light rays",
                        ", serene sunset beach with shimmering golden waves and pastel clouds",
                        ", magical snowy winter wonderland with sparkling ice crystals and warm lantern glow",
                        ", vibrant autumn maple grove with falling golden leaves and warm afternoon light",
                        ", dramatic crimson and gold sunset horizon with billowing cumulus clouds",
                        ", tranquil lotus pond under a glowing full moon with soft mist",
                        ", mystical waterfall oasis surrounded by glowing crystals and lush ferns",
                        ", royal rose garden archway with golden hour lens flare and floating petals",
                        ", ethereal cloud staircase leading up to a radiant celestial gate",
                        ", dynamic low-angle cinematic shot with wind blowing hair and flowing fabric",
                        ", soft dreamy pastel morning mist over rolling lavender fields",
                        ", ancient golden palace courtyard at sunset with towering columns and warm glow",
                        ", underwater coral kingdom bathed in shimmering turquoise sunbeams",
                        ", celestial observatory balcony overlooking a vibrant spiral galaxy",
                        ", sunlit bamboo forest with drifting golden leaves and serene atmosphere",
                        ", fairytale castle on a misty cliffside under a pastel rainbow sky",
                        ", glowing lantern festival night sky with warm golden bokeh lights",
                        ", majestic snow-capped mountain peak above golden clouds at dawn"
                    };
                    String[] cameraAngles = {
                        ", dramatic low-angle full body shot looking slightly upward, grand scale",
                        ", cinematic wide-angle full-length shot from a distance, sweeping horizon",
                        ", dynamic three-quarter angle full body view, graceful movement in the breeze",
                        ", elevated panoramic bird-eye perspective looking down at full figure and scenery",
                        ", dramatic side-profile full body silhouette against glowing backlighting",
                        ", sweeping diagonal composition full-length shot, dynamic flowing drapery",
                        ", serene eye-level wide full body framing centered in symmetrical scenery",
                        ", majestic over-the-shoulder wide perspective gazing out over vast landscape",
                        ", cinematic Dutch-angle full body action framing, swirling wind and particles",
                        ", ultra-wide environmental portrait showing tiny full figure amidst colossal architecture",
                        ", graceful walking pose captured in wide full-length tracking shot",
                        ", radiant backlit full body rim-light shot from head to toe, expansive sky"
                    };
                    enPrompt += cameraAngles[java.util.concurrent.ThreadLocalRandom.current().nextInt(cameraAngles.length)];
                    enPrompt += artScenes[java.util.concurrent.ThreadLocalRandom.current().nextInt(artScenes.length)];
                } else {
                    String[] bannerScenes = {
                        ", clean minimalist pastel studio backdrop with soft natural window shadows, empty space for text",
                        ", warm cozy wooden cafe counter with soft golden bokeh lights in background, clean layout",
                        ", luxury silk fabric waves in soft pastel tones, subtle studio lighting, minimal composition",
                        ", bright airy commercial product stage with soft floral border accents, clean center space",
                        ", modern aesthetic gradient backdrop with delicate floating light particles, high-end poster style",
                        ", sunlit marble tabletop background with soft blurred greenery, clean commercial photography",
                        ", dreamy pastel cloud aesthetic background with gentle warm glow, minimal poster layout",
                        ", elegant boutique display podium with soft diffused studio light, clean uncluttered background",
                        ", fresh morning sunlight rays on soft cream and pastel wall, minimalist commercial backdrop",
                        ", festive subtle golden sparkle bokeh on soft pastel background, clean text-friendly area",
                        ", Scandinavian minimalist studio backdrop with gentle geometric light shadows, no clutter",
                        ", soft watercolor pastel wash background with delicate botanical leaf shadows on edges"
                    };
                    enPrompt += bannerScenes[java.util.concurrent.ThreadLocalRandom.current().nextInt(bannerScenes.length)];
                }
                if (is3DStyle) enPrompt = "3D Pixar Disney animation style, 3D CGI animated character, vibrant volumetric 3D rendering, " + enPrompt;
        BufferedImage img = callCloudflareFlux(enPrompt);
        if (img == null) {
            img = generateAiBackground(enPrompt);
        }

        // Du phong 2 lop (flux -> turbo) neu Cloudflare het quota trong ngay
        if (img == null) {
            String shortEn = enPrompt.split(",")[0].replaceAll("[^a-zA-Z0-9 ]", " ").trim() + "" + (enPrompt.contains("no people") ? "" : ", " + (outputFileName != null && outputFileName.startsWith("orig_") ? "commercial product photography, no people, no humans" : "breathtaking fantasy illustration, radiant golden sunlight, intricate details, vibrant rich colors") + "") + ", safe for work, highly detailed, 8k masterpiece";
            if (shortEn.length() > 200) shortEn = shortEn.substring(0, 200);
                String[] models = {"flux", "turbo", "flux"};
            for (int i = 0; i < models.length; i++) {
                try {
                    if (i > 0) Thread.sleep(4000);
                    String pUrl = "https://" + "image.pollinations." + "ai/prompt/"
                            + java.net.URLEncoder.encode(shortEn, java.nio.charset.StandardCharsets.UTF_8)
                            + "?width=768&height=768&model=" + models[i] + "&nologo=true&safe=true&private=true&seed=" + ((System.currentTimeMillis() + i * 137) % 99999);
                    HttpRequest req = HttpRequest.newBuilder().uri(URI.create(pUrl)).header("User-Agent", "Mozilla/5.0").timeout(Duration.ofSeconds(45)).GET().build();
                    HttpResponse<byte[]> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofByteArray());
                    if (res.statusCode() == 200 && res.body() != null && res.body().length > 2000) {
                        img = ImageIO.read(new ByteArrayInputStream(res.body()));
                        if (img != null) break;
                    }
                } catch (Exception e) { System.err.println("[IMG API ERR]: " + e.getMessage()); }
            }
        }

        if (img == null) {
            try {
                img = callCloudflareFlux(baseEnPrompt);
            } catch (Exception cfEx) { System.err.println("[CF AI ERR]: " + cfEx.getMessage()); }
        }
        if (img == null) {
            if (outputFileName != null && outputFileName.startsWith("orig_")) {
                img = new BufferedImage(1024, 576, BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D gFb = img.createGraphics();
                gFb.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
                String lowP = baseEnPrompt.toLowerCase();
                java.awt.Color c1 = new java.awt.Color(255, 224, 232);
                java.awt.Color c2 = new java.awt.Color(255, 182, 203);
                if (lowP.contains("coffee") || lowP.contains("cafe") || lowP.contains("latte")) {
                    c1 = new java.awt.Color(245, 230, 211);
                    c2 = new java.awt.Color(210, 180, 140);
                } else if (lowP.contains("blue") || lowP.contains("royal")) {
                    c1 = new java.awt.Color(214, 234, 248);
                    c2 = new java.awt.Color(174, 214, 241);
                }
                gFb.setPaint(new java.awt.GradientPaint(0, 0, c1, 1024, 576, c2));
                gFb.fillRect(0, 0, 1024, 576);

                // Vong tron trang tri nen
                gFb.setColor(new java.awt.Color(255, 255, 255, 95));
                gFb.fillOval(50, 250, 340, 340);
                gFb.fillOval(680, -60, 380, 380);

                // Ve minh hoa ly tra sua / ca phe o goc duoi ben trai
                if (lowP.contains("milk tea") || lowP.contains("boba") || lowP.contains("tea") || lowP.contains("coffee") || lowP.contains("cafe")) {
                    // Ong hut
                    gFb.setColor(new java.awt.Color(231, 76, 60));
                    java.awt.Graphics2D gStraw = (java.awt.Graphics2D) gFb.create();
                    gStraw.rotate(Math.toRadians(18), 220, 330);
                    gStraw.fillRoundRect(212, 225, 18, 120, 8, 8);
                    gStraw.dispose();

                    // Than ly
                    int[] xCup = {155, 285, 265, 175};
                    int[] yCup = {320, 320, 515, 515};
                    gFb.setColor(new java.awt.Color(235, 195, 155));
                    gFb.fillPolygon(xCup, yCup, 4);
                    gFb.setColor(new java.awt.Color(255, 255, 255, 210));
                    gFb.setStroke(new java.awt.BasicStroke(5f));
                    gFb.drawPolygon(xCup, yCup, 4);

                    // Nap vom
                    gFb.setColor(new java.awt.Color(255, 255, 255, 180));
                    gFb.fillArc(155, 280, 130, 80, 0, 180);

                    // Tran chau duong den
                    gFb.setColor(new java.awt.Color(62, 39, 35));
                    int[][] pearls = {{185, 485}, {210, 490}, {235, 485}, {195, 465}, {222, 468}, {245, 465}};
                    for (int[] pt : pearls) {
                        gFb.fillOval(pt[0], pt[1], 18, 18);
                    }
                }
                gFb.dispose();
            } else {
                throw new Exception("May chu AI dang qua tai hoac het luot mien phi hom nay, vui long thu lai sau!");
            }
        }
                if (img.getHeight() > 200) {
            img = img.getSubimage(0, 0, img.getWidth(), img.getHeight() - 48);
        }
        String adminEnv = System.getenv("ADMIN_ID");
        boolean isBossUser = (adminEnv != null && adminEnv.equals(String.valueOf(sharpChatId)));
        if (isBossUser && QualitySelector.isAdminAutoRetouch() && AutoRetouch.isBlurry(img)) {
            System.out.println("[AutoRetouch] Anh hoi mo, tu dong tang net va ve lai 1 lan...");
            String boostedPrompt = SharpPrompt.enhance(baseEnPrompt, sharpChatId, true);
            BufferedImage retryImg = callCloudflareFlux(boostedPrompt);
            if (retryImg != null) {
                if (retryImg.getHeight() > 200) {
                    retryImg = retryImg.getSubimage(0, 0, retryImg.getWidth(), retryImg.getHeight() - 48);
                }
                img = retryImg;
            }
        }
        Graphics2D gMark = img.createGraphics();
        gMark.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gMark.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Font markFont = new Font("DejaVu Sans", Font.BOLD, 22);
        gMark.setFont(markFont);
        FontMetrics fmMark = gMark.getFontMetrics();
        String brandText = "ANGEL AI";
        int padX = 14, padY = 8;
        int boxW = fmMark.stringWidth(brandText) + padX * 2;
        int boxH = fmMark.getHeight() + padY;
        int bx = img.getWidth() - boxW - 18;
        int by = img.getHeight() - boxH - 18;

        gMark.setColor(new Color(15, 23, 42, 175));
        gMark.fillRoundRect(bx, by, boxW, boxH, 16, 16);
        gMark.setColor(new Color(253, 203, 110, 230));
        gMark.setStroke(new BasicStroke(2.0f));
        gMark.drawRoundRect(bx, by, boxW, boxH, 16, 16);
        gMark.setColor(Color.WHITE);
        gMark.drawString(brandText, bx + padX, by + fmMark.getAscent() + (padY / 2));
        gMark.dispose();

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
        if (f.exists() && f.length() > 5000) return;

        String[] prompts = {
            "Luxury aesthetic watercolor birthday greeting card background, pastel balloons, delicate floral border, golden bokeh lights, soft cream center space, no text, no letters, 8k",
            "Vietnamese Lunar New Year Tet greeting card background, blooming yellow apricot blossoms and pink peach flowers, red silk lanterns, golden sparkles, clean center, no text, no letters",
            "Peaceful wellness greeting card background, fresh green lotus leaves, morning dew drops, soft sunlight rays, serene pastel aesthetic, clean center space, no text, no letters",
            "Romantic luxury wedding greeting card background, white and blush pink roses, golden rings motif on border, soft silk drapery, dreamy watercolor, clean center, no text, no letters",
            "Elegant thank you greeting card background, warm golden sunlight, wildflowers and eucalyptus leaves frame, soft cream paper texture, clean center space, no text, no letters",
            "Solemn minimalist sympathy condolence card background, white lilies and gentle rain droplets on soft silver grey watercolor, peaceful, clean center space, no text, no letters",
            "Grand opening celebration card background, vibrant red and gold luxury background, festive golden confetti, auspicious peonies frame, clean center space, no text, no letters",
            "International Womens Day greeting card background, lush pastel pink peonies, roses and butterflies watercolor border, soft romantic glow, clean center space, no text, no letters",
            "Adorable cute kawaii cat and puppy illustration greeting card background, soft pastel clouds, paw prints border, warm cozy watercolor art, clean center space, no text, no letters",
            "Artistic botanical floral greeting card background, blooming cherry blossoms, lavender and wildflowers frame on soft cream watercolor paper, clean center space, no text, no letters",
            "Romantic wedding anniversary card background, starry twilight sky, glowing fairy lights, red roses border, dreamy watercolor aesthetic, clean center space, no text, no letters",
            "Inspiring graduation greeting card background, blue and gold watercolor sky, subtle confetti, laurel wreath border, bright hopeful atmosphere, clean center space, no text, no letters",
            "Warm housewarming greeting card background, cozy sunlit garden cottage border, blooming sunflowers and green vines watercolor, clean center space, no text, no letters",
            "Sweet baby milestone celebration card background, cute pastel teddy bear, soft clouds, stars and moon watercolor border, gentle cream center, no text, no letters",
            "Vietnamese Teachers Day greeting card background, delicate red and pink carnations, subtle golden sparkles, warm nostalgic watercolor border, clean center space, no text, no letters",
            "Cozy magical Christmas greeting card background, pine branches, red berries, golden bells and soft falling snow border, warm bokeh lights, clean center space, no text, no letters",
            "Enchanting Mid-Autumn Festival greeting card background, glowing full moon, traditional colorful lanterns, starry night blue and gold watercolor, clean center space, no text, no letters",
            "Gentle heartfelt apology card background, soft pastel blue forget-me-not flowers, delicate watercolor wash, peaceful calming aesthetic, clean center space, no text, no letters",
            "Passionate romantic love confession card background, floating glowing hearts, pink sunset clouds, soft rose petals border, dreamy aesthetic, clean center space, no text, no letters",
            "Dreamy good morning and good night greeting card background, pastel sunrise and starry crescent moon blend, soft clouds, serene watercolor, clean center space, no text, no letters"
        };

        int idx = (id >= 1 && id <= 20) ? (id - 1) : 0;
        try {
            java.awt.image.BufferedImage bg = generateAiBackground(prompts[idx]);
            int w = bg.getWidth();
            int h = bg.getHeight();
            java.awt.Graphics2D g = bg.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);

            // Lop khung kinh mo trang thanh lich o giua de chu luon ro net
            int marginX = (int)(w * 0.12);
            int marginY = (int)(h * 0.16);
            g.setColor(new java.awt.Color(255, 255, 255, 195));
            g.fillRoundRect(marginX, marginY, w - marginX * 2, h - marginY * 2, 40, 40);

            g.setColor(new java.awt.Color(212, 175, 55, 180));
            g.setStroke(new java.awt.BasicStroke(3));
            g.drawRoundRect(marginX + 8, marginY + 8, w - (marginX + 8) * 2, h - (marginY + 8) * 2, 32, 32);

            g.dispose();
            javax.imageio.ImageIO.write(bg, "jpg", f);
            System.out.println("AI da ve xong mau so " + id);
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("gen_all")) {
            for (int i = 1; i <= 20; i++) {
                System.out.println("Dang goi AI ve mau " + i + "/20...");
                ensureSingleTemplate(i);
            }
        }
    }

    public static java.io.File createFromTemplate(int templateId, String text, String outputFileName) throws Exception {
        String[] prompts = {
            "Luxury aesthetic watercolor birthday celebration, pastel balloons, cake, golden bokeh lights, 8k",
            "Vietnamese Lunar New Year Tet, blooming yellow apricot blossoms and pink peach flowers, red lanterns, golden sparkles",
            "Peaceful wellness nature, fresh green lotus leaves, morning dew drops, soft golden sunlight rays, serene aesthetic",
            "Romantic luxury wedding, white and blush pink roses, golden rings, soft silk drapery, dreamy watercolor",
            "Elegant thank you floral, warm golden sunlight, wildflowers and eucalyptus leaves, soft aesthetic",
            "Solemn minimalist sympathy condolence, white lilies and gentle rain droplets on soft silver grey watercolor",
            "Grand opening celebration, vibrant red and gold luxury festive golden confetti, blooming peonies",
            "International Womens Day celebration, lush pastel pink peonies, roses and butterflies watercolor, romantic glow",
            "Adorable cute kawaii cat and puppy playing together, soft pastel clouds, warm cozy watercolor illustration",
            "Artistic botanical floral garden, blooming cherry blossoms, lavender and wildflowers watercolor art",
            "Romantic wedding anniversary, starry twilight sky, glowing fairy lights, red roses, dreamy aesthetic",
            "Inspiring graduation celebration, blue and gold watercolor sky, golden confetti, laurel wreath, bright hopeful",
            "Warm housewarming celebration, cozy sunlit garden cottage, blooming sunflowers and green vines watercolor",
            "Sweet baby milestone celebration, cute pastel teddy bear, soft clouds, stars and crescent moon watercolor",
            "Vietnamese Teachers Day gratitude, delicate red and pink carnations, golden sparkles, warm watercolor",
            "Cozy magical Christmas, decorated pine tree, red berries, golden bells, soft falling snow and warm bokeh",
            "Enchanting Mid-Autumn Festival, glowing full moon, traditional colorful lanterns, starry night blue and gold",
            "Gentle heartfelt apology, soft pastel blue forget-me-not flowers, delicate watercolor wash, peaceful calming",
            "Passionate romantic love confession, floating glowing hearts, pink sunset clouds, soft rose petals",
            "Dreamy good night and good morning, starry crescent moon and pastel sunrise clouds, serene watercolor"
        };
        int idx = (templateId >= 1 && templateId <= 20) ? (templateId - 1) : 0;
        String cleanText = (text != null && (text.trim().equalsIgnoreCase("không") || text.trim().equalsIgnoreCase("khong") || text.trim().equals("0"))) ? "" : text;
        return createPostcard(prompts[idx], cleanText, outputFileName);
    }

    public static java.io.File createWatermarkedPreview(java.io.File originalFile, String chatId, String orderCode, String outPath) throws Exception {
        java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(originalFile);
        int targetW = 480;
        int targetH = Math.max(270, (int) ((double) src.getHeight() / src.getWidth() * targetW));
        java.awt.image.BufferedImage preview = new java.awt.image.BufferedImage(targetW, targetH, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = preview.createGraphics();
        g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(src, 0, 0, targetW, targetH, null);
        g.setColor(new java.awt.Color(255, 255, 255, 48));
        g.fillRect(0, 0, targetW, targetH);
        g.rotate(Math.toRadians(-28), targetW / 2.0, targetH / 2.0);
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 16));
        String wm1 = "CHUA THANH TOAN | ID:" + chatId + " | " + orderCode;
        for (int y = -targetH; y < targetH * 2; y += 52) {
            for (int x = -targetW; x < targetW * 2; x += 290) {
                g.setColor(new java.awt.Color(0, 0, 0, 115));
                g.drawString(wm1, x + 1, y + 1);
                g.setColor(new java.awt.Color(255, 220, 60, 145));
                g.drawString(wm1, x, y);
            }
        }
        g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 28));
        g.setColor(new java.awt.Color(220, 20, 20, 155));
        g.drawString("MAU XEM TRUOC - ANGEL AI", 35, targetH / 2);
        g.dispose();
        java.io.File outFile = new java.io.File(outPath);
        javax.imageio.ImageIO.write(preview, "jpg", outFile);
        return outFile;
    }

    public static void applyLuxuryBannerText(java.io.File imageFile, String brandText, String offerText) {
        applyLuxuryBannerText(imageFile, brandText, offerText, "");
    }

    public static void applyLuxuryBannerText(java.io.File imageFile, String brandText, String offerText, String styleHint) {
        if (imageFile == null || !imageFile.exists()) return;
        try {
            java.awt.image.BufferedImage orig = javax.imageio.ImageIO.read(imageFile);
            if (orig == null) return;

            int ow = orig.getWidth();
            int oh = orig.getHeight();
            java.awt.image.BufferedImage img = orig;
            if (oh >= ow * 0.75) {
                int targetH = (int)(ow * 0.56);
                int cropY = (oh - targetH) / 2;
                img = orig.getSubimage(0, cropY, ow, targetH);
            }

            int w = img.getWidth();
            int h = img.getHeight();
            java.awt.Graphics2D g2 = img.createGraphics();
            g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(java.awt.RenderingHints.KEY_RENDERING, java.awt.RenderingHints.VALUE_RENDER_QUALITY);

            String st = (styleHint == null ? "" : styleHint.toLowerCase());
            boolean isCute = st.contains("dễ thương") || st.contains("pastel") || st.contains("hồng") || st.contains("trà sữa") || st.contains("kute") || st.contains("bánh");
            boolean isRoyalGoldBg = (st.contains("màu vàng") || st.contains("tông vàng")) && !st.contains("đen");

            java.awt.Color cTop = new java.awt.Color(255, 246, 195);
            java.awt.Color cBot = new java.awt.Color(212, 152, 38);
            java.awt.Color cExtrude = new java.awt.Color(75, 42, 20);
            java.awt.Color cOutline = new java.awt.Color(255, 252, 245);
            java.awt.Color badgeBg = new java.awt.Color(225, 65, 95);

            if (isCute) {
                cTop = new java.awt.Color(255, 225, 235);
                cBot = new java.awt.Color(242, 118, 152);
                cExtrude = new java.awt.Color(125, 58, 52);
                cOutline = new java.awt.Color(255, 250, 252);
                badgeBg = new java.awt.Color(238, 82, 118);
            } else if (isRoyalGoldBg) {
                cTop = new java.awt.Color(155, 92, 12);
                cBot = new java.awt.Color(95, 48, 5);
                cExtrude = new java.awt.Color(255, 235, 180);
                cOutline = new java.awt.Color(255, 250, 240);
                badgeBg = new java.awt.Color(185, 35, 35);
            }

            // Phủ ánh sáng dịu góc trái để chữ nổi bật mà không che mất trung tâm
            java.awt.RadialGradientPaint leftGlow = new java.awt.RadialGradientPaint(
                new java.awt.geom.Point2D.Float(w * 0.25f, h * 0.42f),
                w * 0.45f,
                new float[]{0.0f, 0.7f, 1.0f},
                new java.awt.Color[]{
                    isCute ? new java.awt.Color(255, 238, 244, 85) : new java.awt.Color(0, 0, 0, 125),
                    isCute ? new java.awt.Color(255, 238, 244, 65) : new java.awt.Color(0, 0, 0, 45),
                    new java.awt.Color(0, 0, 0, 0)
                }
            );
            g2.setPaint(leftGlow);
            g2.fillRect(0, 0, w, h);

            String title = (brandText == null ? "" : brandText.trim().toUpperCase());
            if (!title.isEmpty()) {
                java.util.List<String> lines = new java.util.ArrayList<>();
                String[] words = title.split("\\s+");
                if (words.length >= 3) {
                    int mid = (words.length + 1) / 2;
                    lines.add(String.join(" ", java.util.Arrays.copyOfRange(words, 0, mid)));
                    lines.add(String.join(" ", java.util.Arrays.copyOfRange(words, mid, words.length)));
                } else if (words.length == 2 && title.length() > 8) {
                    lines.add(words[0]);
                    lines.add(words[1]);
                } else {
                    lines.add(title);
                }

                int fontSize = Math.max(42, w / 10);
                java.awt.Font titleFont = new java.awt.Font("SansSerif", java.awt.Font.BOLD, fontSize);
                g2.setFont(titleFont);
                java.awt.FontMetrics fm = g2.getFontMetrics();
                int maxLineW = 0;
                for (String ln : lines) maxLineW = Math.max(maxLineW, fm.stringWidth(ln));
                while (maxLineW > w * 0.42 && fontSize > 28) {
                    fontSize -= 2;
                    titleFont = new java.awt.Font("SansSerif", java.awt.Font.BOLD, fontSize);
                    g2.setFont(titleFont);
                    fm = g2.getFontMetrics();
                    maxLineW = 0;
                    for (String ln : lines) maxLineW = Math.max(maxLineW, fm.stringWidth(ln));
                }

                java.awt.geom.AffineTransform oldTx = g2.getTransform();
                double centerBlockX = w * 0.25;
                double startBlockY = (lines.size() > 1) ? h * 0.34 : h * 0.46;
                g2.rotate(Math.toRadians(-5.5), centerBlockX, startBlockY);

                java.awt.font.FontRenderContext frc = g2.getFontRenderContext();
                int lineH = (int)(fm.getHeight() * 0.92);

                for (int i = 0; i < lines.size(); i++) {
                    String ln = lines.get(i);
                    int lw = fm.stringWidth(ln);
                    float lx = (float)(centerBlockX - lw / 2.0);
                    float ly = (float)(startBlockY + i * lineH);

                    java.awt.font.TextLayout tl = new java.awt.font.TextLayout(ln, titleFont, frc);
                    java.awt.Shape sha = tl.getOutline(java.awt.geom.AffineTransform.getTranslateInstance(lx, ly));

                    // 1. Bóng đổ mềm phía xa
                    g2.setColor(new java.awt.Color(40, 15, 25, 95));
                    g2.fill(java.awt.geom.AffineTransform.getTranslateInstance(8, 11).createTransformedShape(sha));

                    // 2. Viền ngoài trắng kem dày dặn
                    g2.setStroke(new java.awt.BasicStroke(Math.max(10f, fontSize * 0.16f), java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    g2.setColor(cOutline);
                    g2.draw(sha);

                    // 3. Khối đùn 3D nhiều lớp
                    g2.setStroke(new java.awt.BasicStroke(Math.max(4f, fontSize * 0.06f), java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
                    g2.setColor(cExtrude);
                    for (int d = 6; d >= 1; d--) {
                        java.awt.Shape extSha = java.awt.geom.AffineTransform.getTranslateInstance(d * 0.7, d * 1.1).createTransformedShape(sha);
                        g2.draw(extSha);
                        g2.fill(extSha);
                    }

                    // 4. Bề mặt chữ Gradient 3D
                    java.awt.GradientPaint gp = new java.awt.GradientPaint(0, ly - fm.getAscent(), cTop, 0, ly + 8, cBot);
                    g2.setPaint(gp);
                    g2.fill(sha);

                    // 5. Viền sáng bóng trên mặt chữ
                    g2.setStroke(new java.awt.BasicStroke(1.8f));
                    g2.setColor(new java.awt.Color(255, 255, 255, 190));
                    g2.draw(sha);
                }
                g2.setTransform(oldTx);
            }

            // Vẽ cụm huy hiệu ưu đãi nổi bật ở góc phải (không che trung tâm)
            String offer = (offerText == null ? "" : offerText.trim().toUpperCase());
            if (!offer.isEmpty()) {
                int badgeSize = (int)(Math.min(w * 0.25, h * 0.46));
                int bx = (int)(w * 0.81 - badgeSize / 2.0);
                int by = (int)(h * 0.62 - badgeSize / 2.0);

                // Bóng huy hiệu
                g2.setColor(new java.awt.Color(45, 15, 25, 110));
                g2.fillOval(bx + 5, by + 8, badgeSize, badgeSize);

                // Vòng ngoài trắng kem
                g2.setColor(cOutline);
                g2.fillOval(bx - 8, by - 8, badgeSize + 16, badgeSize + 16);

                // Vòng nền hồng/đỏ pastel bên trong
                g2.setColor(isCute ? new java.awt.Color(255, 232, 240) : new java.awt.Color(255, 248, 225));
                g2.fillOval(bx, by, badgeSize, badgeSize);

                // Đường viền đứt nét trang trí bên trong huy hiệu
                g2.setColor(badgeBg);
                g2.setStroke(new java.awt.BasicStroke(3f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND, 0, new float[]{8f, 6f}, 0));
                g2.drawOval(bx + 8, by + 8, badgeSize - 16, badgeSize - 16);

                // Chữ nhỏ "ƯU ĐÃI" phía trên
                int subSize = Math.max(13, badgeSize / 10);
                g2.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, subSize));
                java.awt.FontMetrics fmSub = g2.getFontMetrics();
                String tag = "★ ƯU ĐÃI ★";
                g2.setColor(badgeBg);
                g2.drawString(tag, bx + (badgeSize - fmSub.stringWidth(tag)) / 2, by + (int)(badgeSize * 0.30));

                // Chữ ưu đãi chính ở giữa huy hiệu
                int offerSize = Math.max(20, badgeSize / 4);
                java.awt.Font offerFont = new java.awt.Font("SansSerif", java.awt.Font.BOLD, offerSize);
                g2.setFont(offerFont);
                java.awt.FontMetrics fm2 = g2.getFontMetrics();
                while (fm2.stringWidth(offer) > badgeSize * 0.84 && offerSize > 14) {
                    offerSize -= 2;
                    offerFont = new java.awt.Font("SansSerif", java.awt.Font.BOLD, offerSize);
g2.setFont(offerFont);
fm2 = g2.getFontMetrics();
}
int ox = bx + (badgeSize - fm2.stringWidth(offer)) / 2;
int oy = by + (int)(badgeSize * 0.62);
g2.setColor(new java.awt.Color(110, 35, 50, 120));
g2.drawString(offer, ox + 2, oy + 3);
g2.setColor(badgeBg);
g2.drawString(offer, ox, oy);
}
g2.dispose();
javax.imageio.ImageIO.write(img, "png", imageFile);
} catch (Exception e) {
e.printStackTrace();
}
}
}
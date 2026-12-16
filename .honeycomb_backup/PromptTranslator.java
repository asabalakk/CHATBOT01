import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class PromptTranslator {
    private static final String EN_DICT_FILE = "tudien_en.txt";

    // Dịch phần tiếng Việt còn lại sang tiếng Anh qua endpoint Google Translate
    private static String googleTranslateViToEn(String text) {
        if (text == null || text.trim().isEmpty()) return "";
        try {
            String encoded = URLEncoder.encode(text.trim(), StandardCharsets.UTF_8);
            String url = "https://" + "https://googleapis.com" + "/translate_a/single?client=gtx&sl=vi&tl=en&dt=t&q=" + encoded;
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
            HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());
            String body = resp.body();
            
            StringBuilder sb = new StringBuilder();
            Matcher m = Pattern.compile("\\[\\[\\[\"(.*?)\",\"").matcher(body);
            // Lấy tất cả các đoạn đã dịch
            Matcher mAll = Pattern.compile("\\[\"(.*?)\",\"(.*?)\",null,null").matcher(body);
            while (mAll.find()) {
                sb.append(mAll.group(1)).append(" ");
            }
            String res = sb.toString().trim();
            return res.isEmpty() ? text : res;
        } catch (Exception e) {
            return text;
        }
    }

    public static String translateAndBuild(String rawViInput) {
        // Bước 1: Chuẩn hóa tiếng Việt (GĐ 1)
        String normVi = VietnameseNormalizer.normalize(rawViInput);
        
        // Loại bỏ các từ ra lệnh thừa ("tạo ảnh", "làm ảnh", "vẽ", "chỉnh lại", "đi")
        String cleanVi = normVi.replaceAll("^(tạo ảnh|làm ảnh|vẽ ảnh|vẽ|chỉnh lại|sửa lại|làm lại)\\s*", "")
                               .replaceAll("\\s*(đi|giúp mình|cho mình|nhé|nha)$", "").trim();

        Map<String, String> phraseDict = new LinkedHashMap<>();
        Map<String, String> negativeRules = new LinkedHashMap<>();

        Path path = Paths.get(EN_DICT_FILE);
        if (Files.exists(path)) {
            try {
                for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                    String[] parts = line.split("=", 2);
                    String k = parts[0].trim().toLowerCase();
                    String v = parts[1].trim();
                    if (k.startsWith("ne:")) {
                        negativeRules.put(k.substring(3).trim(), v);
                    } else {
                        phraseDict.put(k, v);
                    }
                }
            } catch (IOException ignored) {}
        }

        // Bước 2: Thay thế các cụm từ chuyên ngành của Sếp trước
        List<Map.Entry<String, String>> sortedPhrases = new ArrayList<>(phraseDict.entrySet());
        sortedPhrases.sort((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()));

        String workingText = " " + cleanVi + " ";
        for (Map.Entry<String, String> entry : sortedPhrases) {
            String pattern = "(?<![\\p{L}\\p{N}])" + Pattern.quote(entry.getKey()) + "(?![\\p{L}\\p{N}])";
            workingText = workingText.replaceAll(pattern, " " + Matcher.quoteReplacement(entry.getValue()) + " ");
        }

        // Bước 3: Dịch các chữ tiếng Việt còn sót lại sang tiếng Anh
        String translatedEn = googleTranslateViToEn(workingText);
        translatedEn = translatedEn.replaceAll("\\s*,\\s*", ", ").replaceAll(",+", ",").replaceAll("^,\\s*|,\\s*$", "").trim();

        // Bước 4: Đẩy qua PromptRouter (GĐ 3) để thêm chất lượng & chặn lỗi theo chủ đề
        String finalEnPrompt = PromptRouter.buildEnPrompt(normVi, translatedEn);

        // Bước 5: Chèn thêm câu chặn lỗi chung + từ điển né lỗi học từ khách chê
        if (finalEnPrompt.contains("wearing modest") || finalEnPrompt.contains("fully dressed")) {
            finalEnPrompt += ", no deformed face, no extra limbs";
        }
        for (Map.Entry<String, String> neg : negativeRules.entrySet()) {
            if (normVi.contains(neg.getKey())) {
                finalEnPrompt += ", " + neg.getValue();
            }
        }

        return finalEnPrompt;
    }

    public static void main(String[] args) {
        String test1 = "tao anh mat thanh 12 thien than xung quanh, k tia laze";
        String test2 = "ve khung canh hoang hon tren bien";
        System.out.println("1. Khách gõ : " + test1);
        System.out.println("=> Prompt En: " + translateAndBuild(test1));
        System.out.println("--------------------------------------------------");
        System.out.println("2. Khách gõ : " + test2);
        System.out.println("=> Prompt En: " + translateAndBuild(test2));
    }
}

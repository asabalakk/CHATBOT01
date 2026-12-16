import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class VietnameseNormalizer {
    private static final String DICT_FILE = "tudien.txt";

    // Đọc từ điển và sắp xếp theo độ dài giảm dần (cụm từ dài thay trước)
    private static List<Map.Entry<String, String>> loadDictionary() {
        Map<String, String> dict = new LinkedHashMap<>();
        Path path = Paths.get(DICT_FILE);
        if (!Files.exists(path)) return new ArrayList<>();

        try {
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            for (String line : lines) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#") || !line.contains("=")) continue;
                String[] parts = line.split("=", 2);
                String key = parts[0].trim().toLowerCase();
                String val = parts[1].trim();
                if (!key.isEmpty()) {
                    dict.put(key, val);
                }
            }
        } catch (IOException e) {
            System.err.println("Lỗi đọc file từ điển: " + e.getMessage());
        }

        List<Map.Entry<String, String>> sortedList = new ArrayList<>(dict.entrySet());
        sortedList.sort((a, b) -> Integer.compare(b.getKey().length(), a.getKey().length()));
        return sortedList;
    }

    public static String normalize(String input) {
        if (input == null || input.trim().isEmpty()) return "";
        
        // Chuẩn hóa khoảng trắng và chữ thường để đối chiếu
        String result = " " + input.trim().toLowerCase().replaceAll("\\s+", " ") + " ";
        List<Map.Entry<String, String>> dict = loadDictionary();

        for (Map.Entry<String, String> entry : dict) {
            String key = entry.getKey();
            String val = entry.getValue();
            // Chỉ thay thế nguyên từ/cụm từ (tránh thay nhầm bên trong từ khác)
            String pattern = "(?<![\\p{L}\\p{N}])" + Pattern.quote(key) + "(?![\\p{L}\\p{N}])";
            result = result.replaceAll(pattern, Matcher.quoteReplacement(val));
        }

        return result.trim();
    }

    // Hàm main để Sếp test trực tiếp trên Termux
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        System.out.println("=== TEST CHUAN HOA TIENG VIET (Gõ 'thoat' de dung) ===");
        
        // Chạy thử vài câu mẫu tự động trước
        String[] samples = {
            "tao anh mat thanh 12 thien than xung quanh k tia laze",
            "lm anh co gai dep hon dc k",
            "chinh lai cho nay giup minh"
        };
        for (String s : samples) {
            System.out.println("Khách gõ : " + s);
            System.out.println("Bot hiểu : " + normalize(s));
            System.out.println("-----------------------------------");
        }

        // Cho Sếp tự gõ test
        while (true) {
            System.out.print("Sếp gõ thử câu không dấu: ");
            if (!scanner.hasNextLine()) break;
            String line = scanner.nextLine();
            if (line.equalsIgnoreCase("thoat")) break;
            System.out.println("=> Bot hiểu: " + normalize(line) + "\n");
        }
    }
}

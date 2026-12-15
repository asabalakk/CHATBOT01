import java.util.*;

public class KnowledgeAnswer {

    // Lệnh /hoi [câu hỏi]: Tìm kiếm trong 4 ngăn kiến thức của Não Mẹ
    public static String answerFromLibrary(String rawQuestion) {
        String normQ = VietnameseNormalizer.normalize(rawQuestion);
        if (normQ.isEmpty()) return "⚠️ Sếp muốn hỏi gì ạ? Ví dụ: `/hoi khách chê xấu làm sao`";

        Map<String, List<String>> map = KnowledgeBase.load4Compartments();
        String bestMatch = null;
        String bestSection = "";
        int bestScore = 0;

        String[] qWords = normQ.replaceAll("[?!.,]", "").split("\\s+");

        for (Map.Entry<String, List<String>> entry : map.entrySet()) {
            for (String item : entry.getValue()) {
                String lowerItem = item.toLowerCase();
                int score = 0;
                for (String w : qWords) {
                    if (w.length() >= 2 && lowerItem.contains(w)) {
                        score += w.length();
                    }
                }
                if (score > bestScore) {
                    bestScore = score;
                    bestMatch = item;
                    bestSection = entry.getKey();
                }
            }
        }

        if (bestMatch != null && bestScore >= 4) {
            return "🧠 *Trích xuất từ Thư Viện [" + bestSection + "]:*\n"
                 + "👉 Dạ theo kiến thức Sếp đã dạy: *" + bestMatch + "*";
        }

        return "🤔 Trong 4 ngăn kiến thức hiện tại chưa có mục khớp sát câu hỏi này. Sếp có thể dùng `/hoc [nội dung]` để dạy em ngay nhé!";
    }

// Tự động trả lời khách khi khách hỏi giá tự nhiên ("giá bao nhiêu", "giá nhiêu")
public static String autoReplyCustomerSalesQuestion(String rawText) {
String norm = VietnameseNormalizer.normalize(rawText);
if (norm.contains("giá bao nhiêu") || norm.contains("giá nhiêu") || norm.contains("mấy tiền") || norm.equals("giá")) {
return "Dạ 50k 1 ảnh, anh/chị lấy 2 ảnh em giảm còn 90k ạ ❤️";
}
return null;
}
}

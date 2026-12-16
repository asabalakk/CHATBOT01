import java.nio.charset.StandardCharsets;
import java.util.*;

public class IntentParser {

    public enum Intent {
        EDIT_IMAGE, // Sửa ảnh cũ
        NEW_IMAGE,  // Vẽ ảnh mới
        CHAT        // Hỏi chuyện / chém gió (không vẽ)
    }

    // 1. Từ khóa nhận diện ý định SỬA ẢNH (Ưu tiên cao nhất)
    private static final List<String> EDIT_KEYWORDS = Arrays.asList(
        "chỉnh lại", "sửa lại", "làm lại", "vẽ lại", "lại đi",
        "bỏ ", "xóa ", "xoá ", "thêm ", "bớt ", "đổi ", "thay ",
        "đẹp hơn", "rõ hơn", "sáng hơn", "tối hơn", "to hơn", "nhỏ hơn",
        "giống quá", "sai rồi", "không phải", "chưa đúng", "chỗ này"
    );

    // 2. Từ khóa nhận diện ý định VẼ MỚI
    private static final List<String> NEW_KEYWORDS = Arrays.asList(
        "vẽ", "tạo ảnh", "làm ảnh", "thiết kế", "làm cho", "tạo cho",
        "banner", "postcard", "poster", "logo", "hình nền", "chân dung"
    );

    public static Intent parse(String rawInput) {
        // Luôn đi qua Giai đoạn 1 để chuẩn hóa tiếng Việt trước
        String text = VietnameseNormalizer.normalize(rawInput);
        if (text.isEmpty()) return Intent.CHAT;

        // Loại trừ các câu hỏi thắc mắc thuần túy (VD: "tính làm kim tự tháp à", "cái gì vậy")
        boolean isQuestion = text.endsWith("?") || text.contains("cái gì") || text.contains("là sao")
                || text.contains("tính làm") || text.contains("bao nhiêu") || text.contains("mấy tiền")
                || text.contains("vậy trời") || text.contains("vậy hả") || text.contains("vay ha") || text.contains("kieu gi") || text.contains("ky cuc") || text.contains("kiểu gì")
                || text.endsWith(" à") || text.endsWith(" hả") || text.endsWith(" nhỉ");

        if ((text.startsWith("tạo ảnh") || text.startsWith("làm ảnh") || text.startsWith("vẽ ảnh"))
                && !text.contains("lại") && !text.contains("bỏ ") && !text.contains("sửa")) {
            return Intent.NEW_IMAGE;
        }
        // Bước 1: Kiểm tra ý định SỬA LẠI trước
        for (String kw : EDIT_KEYWORDS) {
            if (text.contains(kw)) {
                return Intent.EDIT_IMAGE;
            }
        }

        // Bước 2: Nếu là câu hỏi chém gió thì không vẽ mới
        if (isQuestion) {
            return Intent.CHAT;
        }

        // Bước 3: Kiểm tra ý định VẼ MỚI
        for (String kw : NEW_KEYWORDS) {
            if (text.contains(kw)) {
                return Intent.NEW_IMAGE;
            }
        }

        // Mặc định: Không rõ lệnh vẽ thì coi như đang trò chuyện/hỏi đáp
        return Intent.CHAT;
    }

    // Hàm main để Sếp test trực tiếp trên Termux
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8);
        System.out.println("=== TEST PHAN LOAI Y DINH KHACH (Gõ 'thoat' de dung) ===");

        String[] samples = {
            "tao anh mat thanh 12 thien than",
            "chinh lai di, bo tia laze di",
            "lam anh dep hon chut nua",
            "cai gi vay, tinh lam kim tu thap a",
            "lai di shop oi"
        };

        for (String s : samples) {
            String norm = VietnameseNormalizer.normalize(s);
            Intent intent = parse(s);
            System.out.println("Khách gõ  : " + s);
            System.out.println("Chuẩn hóa : " + norm);
            System.out.println("Phân loại : [" + intent + "]");
            System.out.println("-----------------------------------");
        }

        while (true) {
            System.out.print("Sếp gõ thử câu bất kỳ: ");
            if (!scanner.hasNextLine()) break;
            String line = scanner.nextLine();
            if (line.equalsIgnoreCase("thoat")) break;
            System.out.println("=> Chuẩn hóa: " + VietnameseNormalizer.normalize(line));
            System.out.println("=> Phân loại: [" + parse(line) + "]\n");
        }
    }
}

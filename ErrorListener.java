import java.util.*;

public class ErrorListener {

    public static class ErrorReport {
        public boolean isComplaint = false;
        public String rawComplaintVi = "";
        public List<String> detectedIssues = new ArrayList<>(); // Danh sách lỗi tách được
        public List<String> badEnTokensToRemove = new ArrayList<>(); // Từ tiếng Anh cần xóa khỏi prompt cũ
        public List<String> newForbiddenEnRules = new ArrayList<>(); // Câu cấm cần tiêm vào prompt
    }

    private static final List<String> COMPLAINT_TRIGGERS = Arrays.asList(
        "lại đi", "bỏ đi", "xấu quá", "xấu", "sai rồi", "sai", "chưa được", "kỳ quá",
        "giống", "bắn", "chọc", "nhọn", "bỏ ", "xóa ", "xoá ", "đừng ", "bớt ", "sửa", "chỉnh"
    );

    public static ErrorReport listen(String rawViInput) {
        ErrorReport report = new ErrorReport();
        String norm = VietnameseNormalizer.normalize(rawViInput);
        report.rawComplaintVi = norm;

        for (String trigger : COMPLAINT_TRIGGERS) {
            if (norm.contains(trigger)) {
                report.isComplaint = true;
                break;
            }
        }

        if (!report.isComplaint) return report;

        // Tách chi tiết từng loại lỗi khách đang phàn nàn
        if (norm.contains("laser") || norm.contains("tia") || norm.contains("bắn")) {
            report.detectedIssues.add("có tia laser");
            report.badEnTokensToRemove.addAll(Arrays.asList("laser", "laser beams", "beams", "shooting light"));
            report.newForbiddenEnRules.add("no laser beams");
        }
        if (norm.contains("kim tự tháp") || norm.contains("tam giác") || norm.contains("nhọn")) {
            report.detectedIssues.add("giống kim tự tháp / tam giác");
            report.badEnTokensToRemove.addAll(Arrays.asList("pyramid", "triangle", "triangular", "sharp edges", "cone"));
            report.newForbiddenEnRules.add("no triangle, no pyramid");
        }
        if (norm.contains("chọc") || norm.contains("đuôi mắt")) {
            report.detectedIssues.add("đuôi mắt bị chọc/sắc");
            report.badEnTokensToRemove.addAll(Arrays.asList("sharp", "piercing", "pointed"));
            report.newForbiddenEnRules.add("soft gentle eye corners, no sharp points");
        }
        if (norm.contains("thiên thần") || norm.contains("12") || norm.contains("thiếu") || norm.contains("thừa")) {
            report.detectedIssues.add("sai số lượng / bố cục thiên thần");
            report.newForbiddenEnRules.add("exactly 12 angels in circle, no extra limbs, no deformed face");
        }
        if (norm.contains("dữ") || norm.contains("ác") || norm.contains("sợ")) {
            report.detectedIssues.add("thần thái chưa hiền");
            report.badEnTokensToRemove.addAll(Arrays.asList("angry", "fierce", "scary", "dark"));
            report.newForbiddenEnRules.add("serene, gentle and peaceful expression");
        }

        // Nếu khách chỉ nói chung chung "lại đi", "xấu quá" mà chưa nêu cụ thể -> tự siết chặt chất lượng
        if (report.detectedIssues.isEmpty()) {
            report.detectedIssues.add("chưa ưng ý tổng thể");
            report.newForbiddenEnRules.add("masterpiece quality, balanced composition, no deformed, no artifacts");
        }

        return report;
    }
}

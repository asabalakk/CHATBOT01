import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class TestReport {
    public static String generateAndSave(List<Evaluator.EvalResult> results) {
        LocalDate today = LocalDate.now();
        String dateDisplay = today.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        String fileDate = today.format(DateTimeFormatter.ofPattern("dd-MM"));
        String fileName = "test_report_" + fileDate + ".txt";

        int totalCases = results.size();
        int passedCount = 0;
        List<String> heavyErrors = new ArrayList<>();
        List<String> autoFixedList = new ArrayList<>();
        List<String> bossReviewList = new ArrayList<>();

        for (Evaluator.EvalResult r : results) {
            if (r.passed) passedCount++;
            else if (heavyErrors.size() < 5) {
                heavyErrors.add("Câu " + r.caseId + " (" + r.issueNote + ")");
            }

            if (!"Không cần sửa".equals(r.autoFixNote) && autoFixedList.size() < 5) {
                autoFixedList.add("Câu " + r.caseId + ": " + r.autoFixNote);
            }
            if (r.needsBossReview && bossReviewList.size() < 5) {
                bossReviewList.add("Câu " + r.caseId + " (\"" + r.inputVi + "\")");
            }
        }

        int failedCount = totalCases - passedCount;
        // Quy đổi chuẩn về thang điểm 100 tổng (mỗi câu đạt = 1 điểm khi chạy 100 câu)
        int score100 = totalCases > 0 ? (int) Math.round((passedCount * 100.0) / totalCases) : 0;
        String rank = score100 >= 95 ? "Thần Thánh (Xuất Sắc)" : (score100 >= 80 ? "Khá" : "Cần Tối Ưu");

        StringBuilder sb = new StringBuilder();
        sb.append("📊 BÁO CÁO AUTO-TEST NÃO MẸ (100 CÂU)\n");
        sb.append("Ngày: ").append(dateDisplay).append("\n");
        sb.append("Tổng: ").append(totalCases).append(" câu - Đúng ").append(passedCount).append(" câu - Sai ").append(failedCount).append(" câu\n");
        sb.append("Tổng điểm: ").append(score100).append("/100 điểm - Loại ").append(rank).append("\n");
        sb.append("Lỗi nặng nhất: ").append(heavyErrors.isEmpty() ? "Không có 🎉" : String.join(", ", heavyErrors)).append("\n");
        sb.append("Đã tự sửa: ").append(autoFixedList.isEmpty() ? "Hệ thống ổn định" : String.join("; ", autoFixedList)).append("\n");
        sb.append("Cần Sếp xem: ").append(bossReviewList.isEmpty() ? "Không có (Sếp cứ nghỉ ngơi!)" : String.join(", ", bossReviewList)).append("\n");

        if (failedCount > 0) {
            sb.append("----------------------------------------\n");
            sb.append("DANH SÁCH CÂU BỊ LỖI:\n");
            for (Evaluator.EvalResult r : results) {
                if (!r.passed) {
                    sb.append(String.format("- Câu %d: ❌ LỖI -> %s\n", r.caseId, r.issueNote));
                }
            }
        }

        String reportText = sb.toString();
        try {
            Files.write(Paths.get(fileName), reportText.getBytes(StandardCharsets.UTF_8));
        } catch (IOException ignored) {}

        return reportText;
    }
}

import java.util.*;

public class Evaluator {
    public static class EvalResult {
        public int caseId;
        public String inputVi;
        public int intentScore;
        public int drawScore;
        public int transScore;
        public int speedScore;
        public int totalScore;
        public boolean passed;
        public String issueNote;
        public String autoFixNote;
        public boolean needsBossReview;
    }

    public static EvalResult evaluate(TestCaseBank.TestCase tc, String actualIntent, String actualEnPrompt, long elapsedMs) {
        EvalResult res = new EvalResult();
        res.caseId = tc.id;
        res.inputVi = tc.inputVi;
        List<String> issues = new ArrayList<>();
        List<String> fixes = new ArrayList<>();

        if (tc.expectedIntent.equals(actualIntent)) {
            res.intentScore = 10;
        } else {
            res.intentScore = 0;
            issues.add("Hiểu sai ý định (kỳ vọng " + tc.expectedIntent + " nhưng ra " + actualIntent + ")");
            res.needsBossReview = true;
        }

        if ("CHAT".equals(tc.expectedIntent) && res.intentScore == 10) {
            res.drawScore = 10;
            res.transScore = 10;
        } else {
            String lowerEn = actualEnPrompt == null ? "" : actualEnPrompt.toLowerCase();
            int drawDeduction = 0;
            for (String must : tc.mustHaveEn) {
                if (!lowerEn.contains(must.toLowerCase())) {
                    drawDeduction += 3;
                    issues.add("Thiếu ý '" + must + "'");
                }
            }
            for (String forbid : tc.mustNotHaveEn) {
                String bare = forbid.replace(",", "").trim().toLowerCase();
                if (lowerEn.contains(bare) && !lowerEn.contains("no " + bare)) {
                    drawDeduction += 5;
                    issues.add("Vẫn còn dính lỗi '" + bare + "'");
                    ErrorListener.ErrorReport fakeRep = ErrorListener.listen(tc.inputVi);
                    if (fakeRep.isComplaint) {
                        MemoryManager.rememberAndLearn(null, fakeRep, actualEnPrompt);
                        fixes.add("Đã tự thêm luật cấm '" + bare + "' vào tudien_en.txt");
                    }
                }
            }
            res.drawScore = Math.max(0, 10 - drawDeduction);

            if (lowerEn.contains("plate") || lowerEn.contains("dish") || lowerEn.contains("again")) {
                res.transScore = 2;
                issues.add("Lỗi dịch từ đa nghĩa (dính plate/again)");
                res.needsBossReview = true;
            } else if (lowerEn.isEmpty() && !"CHAT".equals(tc.expectedIntent)) {
                res.transScore = 0;
                issues.add("Prompt tiếng Anh bị rỗng");
                res.needsBossReview = true;
            } else {
                res.transScore = 10;
            }
        }

        if (elapsedMs < 5000) res.speedScore = 10;
        else if (elapsedMs <= 10000) res.speedScore = 7;
        else res.speedScore = 3;

        res.totalScore = res.intentScore + res.drawScore + res.transScore + res.speedScore;
        res.passed = (res.totalScore >= 32 && res.intentScore == 10);
        res.issueNote = issues.isEmpty() ? "Không có lỗi" : String.join("; ", issues);
        res.autoFixNote = fixes.isEmpty() ? "Không cần sửa" : String.join("; ", fixes);
        if (!res.passed && fixes.isEmpty()) res.needsBossReview = true;

        return res;
    }
}

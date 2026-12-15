import java.time.*;
import java.util.*;
import java.util.concurrent.*;

public class AutoTester {
    private static final String TEST_USER_ID = "auto_tester_virtual_user";
    private static boolean schedulerStarted = false;

    private static List<Evaluator.EvalResult> executeSinglePass(String mode) {
        PromptBuilder.isDryRunTest = true;
        try {
        List<TestCaseBank.TestCase> cases = TestCaseBank.getTestsByMode(mode);
        List<Evaluator.EvalResult> results = new ArrayList<>();

        for (TestCaseBank.TestCase tc : cases) {
            long start = System.currentTimeMillis();
            IntentParser.Intent intent = IntentParser.parse(tc.inputVi);
            String actualIntentStr = intent.name();
            String generatedEnPrompt = "";

            if (intent == IntentParser.Intent.NEW_IMAGE) {
                PromptExtractor.PromptSlots slots = PromptExtractor.extract(TEST_USER_ID, tc.inputVi, false);
                generatedEnPrompt = PromptBuilder.buildFromSlots(slots);
                MemoryManager.updateLastEnPrompt(TEST_USER_ID, generatedEnPrompt);
            } else if (intent == IntentParser.Intent.EDIT_IMAGE) {
                PromptExtractor.PromptSlots slots = PromptExtractor.extract(TEST_USER_ID, tc.inputVi, true);
                ErrorListener.ErrorReport rep = ErrorListener.listen(tc.inputVi);
                String oldEn = MemoryManager.getLastEnPrompt(TEST_USER_ID);
                generatedEnPrompt = AutoFixManager.findAndFixPrompt(oldEn, slots, rep);
                MemoryManager.updateLastEnPrompt(TEST_USER_ID, generatedEnPrompt);
            }

            long elapsed = System.currentTimeMillis() - start;
            results.add(Evaluator.evaluate(tc, actualIntentStr, generatedEnPrompt, elapsed));
        }
        return results;
        } finally { PromptBuilder.isDryRunTest = false; }
    }

    public static String runByMode(String mode) {
        String upperMode = mode.toUpperCase();

        // CHẾ ĐỘ CUỐI: ĐỊA NGỤC KHÔNG THOÁT (Lặp lại tối đa 5 vòng cho tới khi ĐẠT 100% không rớt câu nào mới thoát)
        if ("DIANGUC".equals(upperMode)) {
            int maxLoops = 5;
            int attempt = 0;
            List<Evaluator.EvalResult> results = new ArrayList<>();
            StringBuilder loopLog = new StringBuilder();

            while (attempt < maxLoops) {
                attempt++;
                results = executeSinglePass("DIANGUC");
                long failCount = results.stream().filter(r -> !r.passed).count();

                if (failCount == 0) {
                    loopLog.append("🔥 [CHẾ ĐỘ ĐỊA NGỤC KHÔNG THOÁT]\n")
                           .append("✅ Vượt ải thành công 100/100 câu ở vòng thi thứ ").append(attempt).append("!\n\n");
                    break;
                } else {
                    loopLog.append("⚠️ Vòng ").append(attempt).append(": Rớt ").append(failCount)
                           .append(" câu -> Não Mẹ đang tự sửa từ điển & ép thi lại...\n");
                }
            }

            long finalFails = results.stream().filter(r -> !r.passed).count();
            if (finalFails > 0) {
                loopLog.append("🚨 Đã ép chạy đủ ").append(maxLoops)
                       .append(" vòng Địa Ngục nhưng vẫn còn ").append(finalFails)
                       .append(" câu lỗi cứng cần Sếp ra tay!\n\n");
            }
            return loopLog.toString() + TestReport.generateAndSave(results);
        }

        // Các chế độ DỄ / THƯỜNG / KHÓ chạy 1 lượt chuẩn xác
        List<Evaluator.EvalResult> results = executeSinglePass(upperMode);
        return "🎯 [CHẾ ĐỘ TEST: " + upperMode + "]\n\n" + TestReport.generateAndSave(results);
    }

    public static String runDailyTestSuite() {
        return runByMode("DIANGUC");
    }

    public static synchronized void startDailyScheduler(String botToken, String adminChatId) {
        if (schedulerStarted) return;
        schedulerStarted = true;

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "AutoTest-6AM-Scheduler");
            t.setDaemon(true);
            return t;
        });

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next6AM = now.withHour(6).withMinute(0).withSecond(0).withNano(0);
        if (!now.isBefore(next6AM)) next6AM = next6AM.plusDays(1);
        long initialDelaySec = Duration.between(now, next6AM).getSeconds();
        long oneDaySec = TimeUnit.DAYS.toSeconds(1);

        scheduler.scheduleAtFixedRate(() -> {
            try {
                String report = runByMode("DIANGUC");
                ChatBot.sendTelegramMessage(botToken, adminChatId, "🌅 *BÁO CÁO ĐỊA NGỤC 6H SÁNG:*\n\n" + report);
            } catch (Exception e) {
                System.err.println("Lỗi AutoTest 6AM: " + e.getMessage());
            }
        }, initialDelaySec, oneDaySec, TimeUnit.SECONDS);

        System.out.println("✅ Đã bật lịch AutoTest Địa Ngục lúc 06:00 sáng mỗi ngày!");
    }

    public static void main(String[] args) {
        System.out.println(runByMode("DIANGUC"));
    }
}

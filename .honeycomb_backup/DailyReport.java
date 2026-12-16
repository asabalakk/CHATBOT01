import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
public class DailyReport {
private static boolean schedulerStarted = false;
public static String build9PMReport() {
LocalDate now = LocalDate.now();
String todayStr = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
String dateShort = now.format(DateTimeFormatter.ofPattern("dd/MM"));
String monthPrefix = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));
List<OrderManager.OrderRecord> all = OrderManager.loadAll();
int newOrders = 0, delivered = 0, undelivered = 0;
int collectedK = 0, debtK = 0, monthTotalK = 0;
for (OrderManager.OrderRecord r : all) {
if (todayStr.equals(r.createdDate)) {
newOrders++;
if ("ĐÃ GIAO".equals(r.workStatus)) delivered++;
else undelivered++;
if ("ĐÃ TRẢ".equals(r.payStatus)) collectedK += r.amountK;
else debtK += r.amountK;
}
if (r.createdDate != null && r.createdDate.startsWith(monthPrefix) && "ĐÃ TRẢ".equals(r.payStatus)) {
monthTotalK += r.amountK;
}
}
return "📊 BÁO CÁO DOANH THU " + dateShort + "\n"
+ "• Đơn mới: " + newOrders + " đơn\n"
+ "• Đã giao: " + delivered + " đơn\n"
+ "• Chưa giao: " + undelivered + " đơn\n"
+ "• Thu được: " + RevenueManager.formatMoneyK(collectedK) + "\n"
+ "• Còn nợ: " + RevenueManager.formatMoneyK(debtK) + "\n"
+ "• Tổng tháng: " + RevenueManager.formatMoneyK(monthTotalK) + "";
}
public static synchronized void start9PMScheduler(String botToken, String adminChatId) {
if (schedulerStarted) return;
schedulerStarted = true;
ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
Thread t = new Thread(r, "DailyReport-9PM-Scheduler");
t.setDaemon(true);
return t;
});
LocalDateTime now = LocalDateTime.now();
LocalDateTime next9PM = now.withHour(21).withMinute(0).withSecond(0).withNano(0);
if (!now.isBefore(next9PM)) next9PM = next9PM.plusDays(1);
long initialDelaySec = Duration.between(now, next9PM).getSeconds();
long oneDaySec = TimeUnit.DAYS.toSeconds(1);
scheduler.scheduleAtFixedRate(() -> {
try {
String report = build9PMReport();
ChatBot.sendTelegramMessage(botToken, adminChatId, report);
DebtReminder.checkAndRemindBoss(botToken, adminChatId);
} catch (Exception e) {
System.err.println("Lỗi DailyReport 9PM: " + e.getMessage());
}
}, initialDelaySec, oneDaySec, TimeUnit.SECONDS);
System.out.println("✅ Đã bật lịch Báo cáo Tiền & Nhắc nợ tự động lúc 21:00 (9h tối) mỗi ngày!");
}
}

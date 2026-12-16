import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.*;

public class CustomerCare {
    private static boolean schedulerStarted = false;
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static volatile String lastSuggestedCustomerChatId = null;
    private static volatile String lastSuggestedCustomerName = null;

    // Quét khách đặt 3 ngày trước chưa quay lại -> Nhắc Sếp
    public static void checkOldCustomersAndNotifyBoss(String botToken, String adminChatId) {
        LocalDate today = LocalDate.now();
        List<OrderManager.OrderRecord> all = OrderManager.loadAll();

        // Tìm ngày đặt gần nhất của từng khách
        Map<String, OrderManager.OrderRecord> latestByCustomer = new LinkedHashMap<>();
        for (OrderManager.OrderRecord r : all) {
            latestByCustomer.put(r.chatId, r);
        }

        for (OrderManager.OrderRecord r : latestByCustomer.values()) {
            try {
                long days = ChronoUnit.DAYS.between(LocalDate.parse(r.createdDate, DATE_FMT), today);
                if (days >= 3) {
                    lastSuggestedCustomerChatId = r.chatId;
                    lastSuggestedCustomerName = r.customerName;
                    String msg = "💝 *CHĂM SÓC KHÁCH CŨ:*\nSếp ơi, *" + r.customerName + "* *" + days
+ " ngày rồi* chưa đặt lại, Sếp có muốn nhắn không?\n👉 Gõ /nhac để em tự nhắn hỏi thăm khách ngay!";
ChatBot.sendTelegramMessage(botToken, adminChatId, msg);
break; // Nhắc từng khách một để Sếp dễ bấm /nhac
}
} catch (Exception ignored) {}
}
}
// Lệnh /nhac: Gửi tin nhắn chăm sóc tới khách cũ
public static String sendCareMessageNow(String botToken, String adminChatId) {
if (lastSuggestedCustomerChatId == null) {
// Nếu chưa chạy lịch 12h trưa thì chủ động tìm khách cũ nhất trong sổ
List<OrderManager.OrderRecord> all = OrderManager.loadAll();
if (!all.isEmpty()) {
OrderManager.OrderRecord r = all.get(0);
lastSuggestedCustomerChatId = r.chatId;
lastSuggestedCustomerName = r.customerName;
}
}
if (lastSuggestedCustomerChatId == null) {
return "📭 Hiện chưa có dữ liệu khách cũ nào trong sổ để nhắn hỏi thăm.";
}
String careText = "Anh/Chị ơi, ảnh hôm bữa còn muốn sửa không ạ?";
ChatBot.sendTelegramMessage(botToken, lastSuggestedCustomerChatId, careText);
String doneName = lastSuggestedCustomerName;
lastSuggestedCustomerChatId = null;
        return "✅ Đã gửi tin nhắn chăm sóc tới *" + doneName + "*:\n" + careText;
}
// Lịch 12:00 trưa mỗi ngày: Tự nhắc nợ + Tự kiểm tra khách cũ 3 ngày
public static synchronized void start12PMScheduler(String botToken, String adminChatId) {
if (schedulerStarted) return;
schedulerStarted = true;
ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
Thread t = new Thread(r, "Noon-CareAndDebt-12PM-Scheduler");
t.setDaemon(true);
return t;
});
LocalDateTime now = LocalDateTime.now();
LocalDateTime next12PM = now.withHour(12).withMinute(0).withSecond(0).withNano(0);
if (!now.isBefore(next12PM)) next12PM = next12PM.plusDays(1);
long initialDelaySec = Duration.between(now, next12PM).getSeconds();
long oneDaySec = TimeUnit.DAYS.toSeconds(1);
scheduler.scheduleAtFixedRate(() -> {
try {
DebtReminder.checkAndRemindBoss(botToken, adminChatId);
checkOldCustomersAndNotifyBoss(botToken, adminChatId);
} catch (Exception e) {
System.err.println("Lỗi Noon Scheduler 12PM: " + e.getMessage());
}
}, initialDelaySec, oneDaySec, TimeUnit.SECONDS);
System.out.println("✅ Đã bật lịch Nhắc nợ & Chăm sóc khách cũ lúc 12:00 trưa mỗi ngày!");
}
}
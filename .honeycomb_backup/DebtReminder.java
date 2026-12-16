import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.*;
public class DebtReminder {
private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");
// Lệnh /no: Coi danh sách tất cả khách đang nợ Sếp
public static String getAllDebtsSummary() {
LocalDate today = LocalDate.now();
List<OrderManager.OrderRecord> all = OrderManager.loadAll();
StringBuilder sb = new StringBuilder("📒 DANH SÁCH KHÁCH ĐANG NỢ SẾP:\n");
int totalDebtK = 0;
int count = 0;
for (OrderManager.OrderRecord r : all) {
if ("CHƯA TRẢ".equals(r.payStatus)) {
count++;
totalDebtK += r.amountK;
long days = 0;
try {
days = ChronoUnit.DAYS.between(LocalDate.parse(r.createdDate, DATE_FMT), today);
} catch (Exception ignored) {}
sb.append(String.format("• %s còn nợ %dk đơn %s (%s) — %s\n",
r.customerName, r.amountK, r.orderId, r.item,
days == 0 ? "hôm nay" : (days + " ngày rồi")));
}
}
if (count == 0) return "🎉 Tuyệt vời Sếp ơi! Hiện không có khách nào nợ tiền cả.";
sb.append("\n💵 Tổng công nợ chưa thu: " + RevenueManager.formatMoneyK(totalDebtK) + "");
sb.append("\n👉 Gõ /dadat MÃ_ĐƠN để gạch nợ khi khách trả tiền.");
return sb.toString();
}
// Quét tự động các đơn nợ >= 2 ngày để nhắc riêng cho Sếp
public static void checkAndRemindBoss(String botToken, String adminChatId) {
LocalDate today = LocalDate.now();
List<OrderManager.OrderRecord> all = OrderManager.loadAll();
boolean changed = false;
for (OrderManager.OrderRecord r : all) {
if ("CHƯA TRẢ".equals(r.payStatus) && !r.debtNotified) {
try {
long days = ChronoUnit.DAYS.between(LocalDate.parse(r.createdDate, DATE_FMT), today);
if (days >= 2) {
String msg = "🔔 NHẮC NỢ TỰ ĐỘNG:\nSếp ơi, " + r.customerName + " còn nợ "
+ r.amountK + "k đơn " + r.orderId + " (" + r.item + "), " + days + " ngày rồi.";
ChatBot.sendTelegramMessage(botToken, adminChatId, msg);
r.debtNotified = true;
changed = true;
}
} catch (Exception ignored) {}
}
}
if (changed) OrderManager.saveAll(all);
}
}

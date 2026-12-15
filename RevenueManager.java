import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class RevenueManager {
    public static String getRevenueReport() {
        LocalDate now = LocalDate.now();
        String todayStr = now.format(DateTimeFormatter.ofPattern("yyyy-MM-dd"));
        String monthPrefix = now.format(DateTimeFormatter.ofPattern("yyyy-MM"));

        List<OrderManager.OrderRecord> all = OrderManager.loadAll();
        int todayPaidCount = 0, todayPaidK = 0;
        int todayDebtCount = 0, todayDebtK = 0;
int monthPaidK = 0, monthDebtK = 0;
for (OrderManager.OrderRecord r : all) {
if (todayStr.equals(r.createdDate)) {
if ("ĐÃ TRẢ".equals(r.payStatus)) {
todayPaidCount++;
todayPaidK += r.amountK;
} else {
todayDebtCount++;
todayDebtK += r.amountK;
}
}
if (r.createdDate != null && r.createdDate.startsWith(monthPrefix)) {
if ("ĐÃ TRẢ".equals(r.payStatus)) monthPaidK += r.amountK;
else monthDebtK += r.amountK;
}
}
return "💰 BÁO CÁO DOANH THU KẾ TOÁN AI\n"
+ "📅 Hôm nay (" + now.format(DateTimeFormatter.ofPattern("dd/MM")) + "):\n"
+ "• Đã thu: " + todayPaidCount + " đơn = " + formatMoneyK(todayPaidK) + "\n"
+ "• Chưa trả (ghi nợ): " + todayDebtCount + " đơn = " + formatMoneyK(todayDebtK) + "\n"
+ "────────────────────\n"
+ "📆 Lũy kế tháng " + now.getMonthValue() + "/" + now.getYear() + ":\n"
+ "• Thực thu tháng: " + formatMoneyK(monthPaidK) + "\n"
+ "• Công nợ tháng: " + formatMoneyK(monthDebtK) + "";
}
public static String formatMoneyK(int k) {
if (k >= 1000) {
return String.format("%,dk", k).replace(",", ".");
}
return k + "k";
}
}

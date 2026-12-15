import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;

public class OrderManager {
    public static final String LEDGER_FILE = "orders_ledger.txt";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static class OrderRecord {
        public String orderId;      // VD: DH48291
        public String chatId;
        public String customerName; // @username hoặc ID khách
        public String item;         // Món đặt (VD: Ảnh mắt thánh 12 thiên thần)
        public int amountK;         // Giá tính theo nghìn đồng (VD: 50 = 50k)
        public String workStatus;   // CHƯA LÀM | ĐANG SỬA | ĐÃ GIAO
        public String payStatus;    // CHƯA TRẢ | ĐÃ TRẢ
        public String createdDate;  // yyyy-MM-dd
        public boolean debtNotified;// Đã nhắc nợ Sếp chưa

        public String toLine() {
            return String.join("|",
                orderId, chatId, customerName.replace("|", ""), item.replace("|", ""),
                String.valueOf(amountK), workStatus, payStatus, createdDate, String.valueOf(debtNotified));
        }

        public static OrderRecord fromLine(String line) {
            String[] p = line.split("\\|", -1);
            if (p.length < 9) return null;
            OrderRecord r = new OrderRecord();
            r.orderId = p[0];
            r.chatId = p[1];
            r.customerName = p[2];
            r.item = p[3];
            try { r.amountK = Integer.parseInt(p[4]); } catch (Exception e) { r.amountK = 50; }
            r.workStatus = p[5];
            r.payStatus = p[6];
            r.createdDate = p[7];
            r.debtNotified = Boolean.parseBoolean(p[8]);
            return r;
        }
    }

    public static synchronized List<OrderRecord> loadAll() {
        List<OrderRecord> list = new ArrayList<>();
        Path path = Paths.get(LEDGER_FILE);
        if (!Files.exists(path)) return list;
        try {
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                if (!line.trim().isEmpty()) {
                    OrderRecord r = OrderRecord.fromLine(line.trim());
                    if (r != null) list.add(r);
                }
            }
        } catch (IOException ignored) {}
        return list;
    }

    public static synchronized void saveAll(List<OrderRecord> list) {
        try {
            List<String> lines = new ArrayList<>();
            for (OrderRecord r : list) lines.add(r.toLine());
            Files.write(Paths.get(LEDGER_FILE), lines, StandardCharsets.UTF_8);
        } catch (IOException ignored) {}
    }

    private static String generateUniqueOrderId(List<OrderRecord> existing) {
        Random rnd = new Random();
        Set<String> used = new HashSet<>();
        for (OrderRecord r : existing) used.add(r.orderId);
        String code;
        do {
            code = "DH" + (10000 + rnd.nextInt(90000));
        } while (used.contains(code));
        return code;
    }

    // Tự động xử lý các câu nói liên quan đến đơn hàng của khách
    // Trả về thông báo phản hồi nếu khớp ý định đơn hàng, trả về null nếu không phải
    public static synchronized String processCustomerOrderMessage(String chatId, String customerLabel, String rawText) {
        String norm = VietnameseNormalizer.normalize(rawText);
        List<OrderRecord> all = loadAll();
        String today = LocalDate.now().format(DATE_FMT);

        // Tìm đơn gần nhất chưa xong của khách này
        OrderRecord activeOrder = null;
        for (int i = all.size() - 1; i >= 0; i--) {
            if (all.get(i).chatId.equals(chatId) && !"ĐÃ GIAO".equals(all.get(i).workStatus)) {
                activeOrder = all.get(i);
                break;
            }
        }

        // 1. Khách chốt đơn: "ok đẹp rồi, lấy", "chốt đơn", "ok lấy", "đẹp rồi lấy"
        if (norm.contains("ok lấy") || norm.contains("đẹp rồi, lấy") || norm.contains("đẹp rồi lấy")
                || norm.contains("chốt đơn") || norm.equals("lấy") || norm.equals("ok đẹp rồi")) {
            if (activeOrder != null) {
                activeOrder.workStatus = "ĐÃ GIAO";
                saveAll(all);
                return "✅ Đã chốt giao đơn *" + activeOrder.orderId + "* (" + activeOrder.item + " - " + activeOrder.amountK + "k)!\nTrạng thái: *ĐÃ GIAO* (" + activeOrder.payStatus + ").";
            }
        }

        // 2. Khách xin khất nợ: "để mai trả", "mai chuyển", "cho nợ"
        if (norm.contains("để mai trả") || norm.contains("mai trả") || norm.contains("cho nợ") || norm.contains("mai chuyển")) {
            OrderRecord target = activeOrder;
            if (target == null) {
                for (int i = all.size() - 1; i >= 0; i--) {
                    if (all.get(i).chatId.equals(chatId) && "CHƯA TRẢ".equals(all.get(i).payStatus)) {
                        target = all.get(i);
                        break;
                    }
                }
            }
            if (target != null) {
                saveAll(all);
                return "📝 Dạ oke bạn, hệ thống đã ghi nhận đơn *" + target.orderId + "* (" + target.amountK + "k) hẹn mai thanh toán ạ!";
            }
        }

        // 3. Khách yêu cầu sửa đơn đang có -> Đổi thành ĐANG SỬA (không tạo đơn mới)
        if (activeOrder != null && IntentParser.parse(rawText) == IntentParser.Intent.EDIT_IMAGE) {
            activeOrder.workStatus = "ĐANG SỬA";
            saveAll(all);
            return null; // Trả null để luồng Não Mẹ tiếp tục vẽ sửa ảnh cho khách
        }

        // 4. Khách đặt đơn mới: "đặt 1 ảnh mắt thánh, 50k" hoặc có chữ "đặt" + giá tiền ("50k")
        boolean isOrderCmd = norm.startsWith("đặt ") || norm.contains("đặt 1 ") || norm.contains("đặt ảnh")
                || (norm.contains("đặt") && norm.matches(".*\\d+\\s*k.*"));
        if (isOrderCmd) {
            int priceK = 50; // Giá mặc định 50k nếu khách không ghi giá
            Matcher mPrice = Pattern.compile("(\\d+)\\s*k").matcher(norm);
            if (mPrice.find()) {
                priceK = Integer.parseInt(mPrice.group(1));
            }

            String itemDesc = norm.replaceAll("^đặt\\s*(\\d+\\s*)?", "")
                                  .replaceAll("[,.;]?\\s*\\d+\\s*k.*$", "").trim();
            if (itemDesc.isEmpty()) itemDesc = "Ảnh thiết kế AI theo yêu cầu";
            itemDesc = itemDesc.substring(0, 1).toUpperCase() + itemDesc.substring(1);

            OrderRecord newOrd = new OrderRecord();
            newOrd.orderId = generateUniqueOrderId(all);
            newOrd.chatId = chatId;
            newOrd.customerName = (customerLabel == null || customerLabel.isEmpty()) ? ("Khách_" + chatId) : customerLabel;
            newOrd.item = itemDesc;
            newOrd.amountK = priceK;
            newOrd.workStatus = "CHƯA LÀM";
            newOrd.payStatus = "CHƯA TRẢ";
            newOrd.createdDate = today;
            newOrd.debtNotified = false;

            all.add(newOrd);
            saveAll(all);

            return "🧾 *ĐÃ GHI NHẬN ĐƠN HÀNG MỚI*\n"
                 + "• Mã đơn: *" + newOrd.orderId + "*\n"
                 + "• Khách: " + newOrd.customerName + "\n"
                 + "• Món: " + newOrd.item + "\n"
                 + "• Giá: *" + newOrd.amountK + "k*\n"
                 + "• Trạng thái: *CHƯA LÀM* | *CHƯA TRẢ*\n"
                 + "👉 Bạn chỉ cần nhắn mô tả để AI vẽ ngay nhé!";
        }

        return null;
    }

    // Sếp gõ /dadat DHxxxxx -> Đánh dấu ĐÃ TRẢ
    public static synchronized String markAsPaid(String orderCode) {
        String cleanCode = orderCode.trim().toUpperCase();
        List<OrderRecord> all = loadAll();
        for (OrderRecord r : all) {
            if (r.orderId.equalsIgnoreCase(cleanCode)) {
                r.payStatus = "ĐÃ TRẢ";
                saveAll(all);
                return "✅ *ĐÃ XÁC NHẬN THANH TOÁN!*\n"
                     + "• Mã đơn: *" + r.orderId + "* (" + r.customerName + ")\n"
                     + "• Món: " + r.item + "\n"
                     + "• Số tiền: *" + r.amountK + "k* -> Đã cộng vào doanh thu thực thu!";
            }
        }
        return "❌ Không tìm thấy mã đơn *" + cleanCode + "* trong sổ thu ngân.";
    }

    // Lệnh /donhang: Xem tất cả đơn hôm nay
    public static String getTodayOrdersSummary() {
        String today = LocalDate.now().format(DATE_FMT);
        List<OrderRecord> all = loadAll();
        StringBuilder sb = new StringBuilder("📋 *SỔ ĐƠN HÀNG HÔM NAY (" + today + "):*\n");
        int count = 0;
        for (OrderRecord r : all) {
            if (today.equals(r.createdDate) || !"ĐÃ GIAO".equals(r.workStatus) || "CHƯA TRẢ".equals(r.payStatus)) {
                count++;
                sb.append(String.format("• *%s* | %s | %s (%dk) -> [%s | %s]\n",
                        r.orderId, r.customerName, r.item, r.amountK, r.workStatus, r.payStatus));
            }
        }
        if (count == 0) return "📭 Hôm nay chưa có đơn vẽ ảnh nào phát sinh.";
        sb.append("\n💡 Sếp gõ `/dadat MÃ_ĐƠN` khi khách đã chuyển khoản.");
        return sb.toString();
    }
}

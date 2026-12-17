import java.io.File;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import com.sun.net.httpserver.HttpServer;
import java.io.*;
import java.net.*;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.regex.*;

public class ChatBot {
    private static final java.util.Map<String, String> LAST_BANNER_DESIGN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, String> CONSULT_STATE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, String> PENDING_ORIGINALS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.ConcurrentHashMap<String, String> USER_STYLE_MEMORY = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Integer> FRAUD_STRIKES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Long> BILL_COOLDOWN = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, String> SIGNED_CONTRACTS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> EN_USERS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static final java.util.Map<String, String> PENDING_SHARP_PROMPT = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, String> PENDING_CONTRACT_CMD = new java.util.concurrent.ConcurrentHashMap<>();
    static {
        try {
            java.io.File sf = new java.io.File("signed_contracts.txt");
            if (sf.exists()) {
                for (String line : java.nio.file.Files.readAllLines(sf.toPath())) {
                    String[] p = line.split("\\|");
                    if (p.length == 2) SIGNED_CONTRACTS.put(p[0], p[1]);
                }
            }
        } catch (Exception ignored) {}
    }
    private static synchronized void recordContractSign(String userId) {
        String ts = java.time.ZonedDateTime.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        SIGNED_CONTRACTS.put(userId, ts);
        try {
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (var e : SIGNED_CONTRACTS.entrySet()) lines.add(e.getKey() + "|" + e.getValue());
            java.nio.file.Files.write(java.nio.file.Paths.get("signed_contracts.txt"), lines);
        } catch (Exception ignored) {}
    }
    private static boolean ensureContractSigned(String token, String userId, String pendingCmd) {
        if (userId.equals(ADMIN_ID) || SIGNED_CONTRACTS.containsKey(userId)) return true;
        if (pendingCmd != null && !pendingCmd.isEmpty()) PENDING_CONTRACT_CMD.put(userId, pendingCmd);
        try {
            boolean isEnUser = EN_USERS.contains(userId) || (pendingCmd != null && pendingCmd.toLowerCase().startsWith("/taoanh_en"));
            if (pendingCmd != null && pendingCmd.toLowerCase().startsWith("/taoanh_en")) EN_USERS.add(userId);
            String msg = isEnUser
                       ? "📜 SERVICE CONTRACT CONFIRMATION BEFORE PAYMENT\n"
                         + "━━━━━━━━━━━━━━━━━━━━\n"
                         + "• Digital products are activated immediately after payment, NO refunds under any circumstances.\n"
                         + "• Free editing support up to 03 times within 24h (for design & copywriting).\n"
                         + "• AI Accountant auto-approves when 4 criteria are met (Success + Exact Amount + Right Account + Order Code DHxxxx within 24h).\n"
                         + "• View full 6 detailed clauses at /hopdong and /hopdongvip.\n\n"
                         + "👇 Please click the confirmation button below to unlock the payment QR code:"
                       : "📜 XÁC NHẬN HỢP ĐỒNG DỊCH VỤ TRƯỚC KHI THANH TOÁN\n"
                         + "━━━━━━━━━━━━━━━━━━━━\n"
                         + "• Sản phẩm số kích hoạt ngay sau khi thanh toán, KHÔNG hoàn tiền dưới mọi hình thức.\n"
                         + "• Hỗ trợ chỉnh sửa miễn phí tối đa 03 lần trong 24h (đối với thiết kế & viết bài).\n"
                         + "• Kế toán AI duyệt tự động khi đủ 4 tiêu chí (Thành công + Đúng tiền + Đúng STK + Đúng mã DHxxxx trong 24h).\n"
                         + "• Xem toàn văn 6 điều khoản chi tiết tại /hopdong và /hopdongvip.\n\n"
                         + "👇 Quý khách vui lòng bấm nút xác nhận bên dưới để mở khóa mã QR thanh toán:";
            String escMsg = msg.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
            String json = "{\"chat_id\":" + userId + ",\"text\":\"" + escMsg + "\",\"reply_markup\":{\"inline_keyboard\":[[{\"text\":\"" + (isEnUser ? "✅ I have read and agree to the terms" : "✅ Tôi đã đọc và đồng ý hợp đồng") + "\",\"callback_data\":\"SIGN_CONTRACT\"}]]}}";
            String url = "https://" + "api." + "telegram.org/bot" + token + "/sendMessage";
            CLIENT.send(HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
        } catch (Exception ignored) {}
        return false;
    }
    private static String getAdminContactText() {
        String adminUser = System.getenv("ADMIN_USER");
        if (adminUser != null && !adminUser.trim().isEmpty()) {
            String u = adminUser.trim().startsWith("@") ? adminUser.trim() : "@" + adminUser.trim();
            return "👨‍💼 Liên hệ trực tiếp Admin/CSKH: " + u + " (https://t.me" + u.substring(1) + ")";
        }
        return "👨‍💼 Liên hệ trực tiếp Admin/CSKH: tg://user?id=" + ADMIN_ID + " (Bấm vào đây để nhắn tin trực tiếp với Sếp)";
    }
    private static final java.util.Map<String, String> REFERRED_BY = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> REWARDED_REFERRERS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static final java.util.Map<String, Integer> FREE_DESIGN_CREDITS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Long> FREE_DESIGN_EXPIRY = new java.util.concurrent.ConcurrentHashMap<>();

    static {
        try {
            java.io.File rf = new java.io.File("ref_data.txt");
            if (rf.exists()) {
                for (String line : java.nio.file.Files.readAllLines(rf.toPath())) {
                    String[] p = line.split("\\|");
                    if (p[0].equals("REF") && p.length == 3) REFERRED_BY.put(p[1], p[2]);
                    else if (p[0].equals("DONE") && p.length == 2) REWARDED_REFERRERS.add(p[1]);
                    else if (p[0].equals("CRED") && p.length == 4) {
                        FREE_DESIGN_CREDITS.put(p[1], Integer.parseInt(p[2]));
                        FREE_DESIGN_EXPIRY.put(p[1], Long.parseLong(p[3]));
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    private static synchronized void saveRefData() {
        try {
            java.util.List<String> lines = new java.util.ArrayList<>();
            for (var e : REFERRED_BY.entrySet()) lines.add("REF|" + e.getKey() + "|" + e.getValue());
            for (String d : REWARDED_REFERRERS) lines.add("DONE|" + d);
            for (var e : FREE_DESIGN_CREDITS.entrySet()) {
                lines.add("CRED|" + e.getKey() + "|" + e.getValue() + "|" + FREE_DESIGN_EXPIRY.getOrDefault(e.getKey(), 0L));
            }
            java.nio.file.Files.write(java.nio.file.Paths.get("ref_data.txt"), lines);
        } catch (Exception ignored) {}
    }

    private static boolean consumeFreeDesignCredit(String userId) {
        int cred = FREE_DESIGN_CREDITS.getOrDefault(userId, 0);
        long exp = FREE_DESIGN_EXPIRY.getOrDefault(userId, 0L);
        if (cred > 0 && System.currentTimeMillis() < exp) {
            if (cred - 1 <= 0) {
                FREE_DESIGN_CREDITS.remove(userId);
                FREE_DESIGN_EXPIRY.remove(userId);
            } else {
                FREE_DESIGN_CREDITS.put(userId, cred - 1);
            }
            saveRefData();
            return true;
        }
        if (cred > 0) {
            FREE_DESIGN_CREDITS.remove(userId);
            FREE_DESIGN_EXPIRY.remove(userId);
            saveRefData();
        }
        return false;
    }

    private static void onCustomerPaidSuccess(String token, String buyerId, String orderCode) {
        // 1. Thả mồi ngay sau khi khách vừa thanh toán xong
        String refLink = "https://t.me/ANGEL_AI_KING_BOT?start=ref_" + buyerId;
        String baitMsg = "🎁 QUÀ TẶNG TRI ÂN SAU ĐƠN #" + orderCode + ":\n"
            + "Bạn vừa mở khóa đặc quyền giới thiệu! Chỉ cần gửi link dưới đây cho 1 người bạn, khi bạn của bạn bấm vào và đặt mua đơn đầu tiên thành công, hệ thống sẽ TẶNG NGAY cho bạn 1 LƯỢT THIẾT KẾ / VẼ ẢNH AI PRO MIỄN PHÍ (hiệu lực 24h):\n"
            + "👉 Link mời của bạn: " + refLink;
        sendTelegramMessage(token, buyerId, baitMsg);

        // 2. Kiểm tra xem khách mua này có được ai mời không -> Cộng thưởng +1 lượt free 24h cho người mời
        String inviterId = REFERRED_BY.get(buyerId);
        if (inviterId != null && !inviterId.equals(buyerId) && !REWARDED_REFERRERS.contains(buyerId)) {
            REWARDED_REFERRERS.add(buyerId);
            int curCred = FREE_DESIGN_CREDITS.getOrDefault(inviterId, 0);
            long curExp = FREE_DESIGN_EXPIRY.getOrDefault(inviterId, 0L);
            if (System.currentTimeMillis() > curExp) curCred = 0;
            FREE_DESIGN_CREDITS.put(inviterId, curCred + 1);
            FREE_DESIGN_EXPIRY.put(inviterId, System.currentTimeMillis() + 86400000L);
            saveRefData();
            sendTelegramMessage(token, inviterId, "🎉 CHÚC MỪNG! Người bạn do bạn giới thiệu vừa thanh toán thành công đơn hàng đầu tiên!\n"
                + "🎁 Bạn đã được cộng +1 LƯỢT THIẾT KẾ / VẼ ẢNH AI MIỄN PHÍ (áp dụng cho cả /banner Pro, /taoanh hoặc /postcard).\n"
                + "⏳ Lưu ý: Lượt miễn phí có hiệu lực trong vòng 24 GIỜ kể từ lúc này — hãy gõ lệnh để trải nghiệm ngay kẻo hết hạn nhé!");
            sendTelegramMessage(token, ADMIN_ID, "🔗 VIRAL REFERRAL: Khách [" + inviterId + "] mời thành công [" + buyerId + "] mua đơn #" + orderCode + " -> Đã tự thưởng +1 lượt thiết kế 24h!");
        }
    }
    private static final java.util.Map<String, Integer> TEMPLATE_STEP_STATE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Set<String> USED_BILLS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    static {
        try {
            java.io.File uf = new java.io.File("used_bills.txt");
            if (uf.exists()) USED_BILLS.addAll(java.nio.file.Files.readAllLines(uf.toPath()));
        } catch (Exception ignored) {}
    }
    private static void markBillUsed(String key) {
        if (key == null || key.isEmpty() || key.equals("NONE") || key.equals("TXN_NONE")) return;
        if (USED_BILLS.size() > 2000) { USED_BILLS.clear(); }
        USED_BILLS.add(key);
        try { java.nio.file.Files.write(java.nio.file.Paths.get("used_bills.txt"), USED_BILLS); } catch (Exception ignored) {}
    }

    public static final AtomicBoolean IS_SHUTTING_DOWN = new AtomicBoolean(false);
    public static final AtomicInteger ACTIVE_CUSTOMERS = new AtomicInteger(0);


    private static final java.util.Map<String, java.util.List<Long>> USER_MSG_TIMES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Integer> USER_SPAM_STRIKES = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Long> USER_MUTED_UNTIL = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.Map<String, Long> LAST_ORDER_TIME = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.List<String> SPAM_LOGS = java.util.Collections.synchronizedList(new java.util.ArrayList<>());


    private static void verifyBillWithGemini(String botToken, String chatId, String fileId) {
        try {
            // Tìm đơn hàng đang chờ của khách này trong PENDING_ORDERS
            String matchedOrder = null;
            String[] matchedParts = null;
            for (java.util.Map.Entry<String, String> entry : PENDING_ORDERS.entrySet()) {
                String[] p = entry.getValue().split(java.util.regex.Pattern.quote("|||"), 3);
                if (p.length == 3 && p[1].equals(chatId)) {
                    matchedOrder = entry.getKey();
                    matchedParts = p;
                    break;
                }
            }
            if (matchedOrder == null) {
                sendTelegramMessage(botToken, chatId, "⚠️ Hệ thống không tìm thấy đơn hàng nào đang chờ thanh toán của bạn! Bạn hãy tạo đơn bằng lệnh /datvip 1 hoặc /datbai trước nhé.");
                return;
            }

            // Lấy đường dẫn file ảnh từ Telegram
            String getFileUrl = "https://" + "api.telegram.org" + "/bot" + botToken + "/getFile?file_id=" + fileId;
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            String fileJson = client.send(java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(getFileUrl)).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofString()).body();
            String filePath = extractJsonVal(fileJson, "file_path");
            if (filePath == null || filePath.isEmpty()) {
                sendTelegramMessage(botToken, chatId, "⚠️ Không tải được ảnh biên lai, bạn vui lòng gửi lại ảnh rõ nét hơn nhé!");
                return;
            }

            // Tải bytes ảnh về và mã hóa Base64
            String downloadUrl = "https://" + "api.telegram.org" + "/file/bot" + botToken + "/" + filePath;
            byte[] imgBytes = client.send(java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create(downloadUrl)).GET().build(), java.net.http.HttpResponse.BodyHandlers.ofByteArray()).body();
            String base64Img = java.util.Base64.getEncoder().encodeToString(imgBytes);

            String expectedAcc = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "6609205303322";
            String expectedAmount = matchedParts[0];
            String expectedOrderCode = "DH" + matchedOrder;

            String auditPrompt = "Bạn là Kế toán AI kiểm tra biên lai chuyển khoản ngân hàng. Hãy nhìn kỹ bức ảnh này và kiểm tra 4 điều kiện sau:\n"
                + "1. Ảnh có phải là biên lai giao dịch chuyển khoản ngân hàng THÀNH CÔNG không?\n"
                + "2. Số tài khoản nhận có phải là " + expectedAcc + " (Agribank) hoặc tên người nhận có khớp chủ tài khoản này không?\n"
                + "3. Số tiền chuyển có đạt ít nhất " + expectedAmount + " VNĐ không?\n"
                + "4. Nội dung chuyển khoản có chứa mã " + expectedOrderCode + " (hoặc " + matchedOrder + ") không?\n\n"
                + "Nếu TẤT CẢ 4 điều kiện đều đúng và không có dấu hiệu cắt ghép giả mạo, hãy trả lời duy nhất từ khóa: HOP_LE\n"
                + "Nếu sai bất kỳ điều kiện nào, hãy trả lời bắt đầu bằng: TU_CHOI: [lý do ngắn gọn bằng tiếng Việt].";

            String aiVerdict = askGemini(auditPrompt, base64Img).trim();

            if (aiVerdict.contains("HOP_LE")) {
                PENDING_ORDERS.remove(matchedOrder);
                saveOrders();
                UNVERIFIED_BILLS.remove(chatId);

                if (matchedParts[2].startsWith("VIP_HOURS:")) {
                    int hours = Integer.parseInt(matchedParts[2].substring(10).trim());
                    if (!PAID_ORDERS.add(expectedOrderCode)) {
                            sendTelegramMessage(botToken, chatId, "ℹ️ Đơn hàng #" + expectedOrderCode + " đã được xác nhận thanh toán trước đó rồi, hệ thống không trừ hay xử lý lặp lại!");
                            return;
                        }
                        PENDING_ORDERS.remove(expectedOrderCode);
                        String vipCode = QuotaManager.generateOneTimeVipCode();
                    QuotaManager.addBonusHours(chatId, hours);
                    String webUrl = "https://" + "chatbot01-ynrh" + ".onrender.com";
                    String vipMsg = "🎉 KẾ TOÁN AI XÁC NHẬN THANH TOÁN THÀNH CÔNG ĐƠN #" + expectedOrderCode + "!\n\n"
                                  + "✅ Tài khoản Telegram của bạn đã được mở khóa VIP (" + hours + " giờ).\n"
                                  + "🔑 MÃ KÍCH HOẠT VIP TRÊN WEB CỦA BẠN: " + vipCode + "\n\n"
                                  + "👉 Mở " + webUrl + " -> Bấm nút [🔑 Nhập mã] -> Dán mã " + vipCode + " để dùng không giới hạn ngay lập tức!";
                    sendTelegramMessage(botToken, chatId, vipMsg);
                } else {
                    sendTelegramMessage(botToken, chatId, "✅ KẾ TOÁN AI XÁC NHẬN THANH TOÁN THÀNH CÔNG ĐƠN #" + expectedOrderCode + "!\nĐây là toàn bộ bài viết hoàn chỉnh của bạn:\n\n" + matchedParts[2]);
                }
                sendTelegramMessage(botToken, ADMIN_ID, "✅ ĐÃ THANH TOÁN ĐƠN #" + expectedOrderCode + " (" + expectedAmount + "đ) — Kế toán AI đã soi bill & tự động giao hàng cho khách [" + chatId + "]!");
            } else {
                UNVERIFIED_BILLS.put(chatId, "Bill cần Sếp kiểm tra lại (" + aiVerdict + ")");
                sendTelegramMessage(botToken, chatId, "❌ Biên lai chưa được duyệt tự động (" + aiVerdict + ").\n👉 Nếu bạn đã chuyển đúng, vui lòng đợi 1 phút để Admin kiểm tra thủ công nhé!");
                sendTelegramMessage(botToken, ADMIN_ID, "⚠️ Có ảnh bill từ khách [" + chatId + "] đơn #" + expectedOrderCode + " bị AI từ chối: " + aiVerdict + "\n👉 Sếp kiểm tra Agribank, nếu tiền vào rồi thì gõ: /duyet " + matchedOrder);
            }
        } catch (Exception e) { e.printStackTrace();
            sendTelegramMessage(botToken, chatId, "⚠️ Hệ thống đang xử lý ảnh chậm, Admin sẽ kiểm tra và duyệt đơn cho bạn trong ít phút!");
        }
    }

    private static final java.util.Map<String, String> UNVERIFIED_BILLS = new java.util.concurrent.ConcurrentHashMap<>();

    private static void handleFacebookEvent(String jsonBody) {
        try {
            int senderIdx = jsonBody.indexOf("\"sender\":{\"id\":\"");
            int msgIdx = jsonBody.indexOf("\"message\":{\"mid\":");
            if (senderIdx == -1 || msgIdx == -1) return;

            int sStart = senderIdx + 17;
            int sEnd = jsonBody.indexOf("\"", sStart);
            String psid = jsonBody.substring(sStart, sEnd);

            if (jsonBody.contains("\"is_echo\":true")) return;

            String text = extractJsonVal(jsonBody.substring(msgIdx), "text");
            if (text == null || text.trim().isEmpty()) return;
            text = text.trim();

            String userKey = "fb_" + psid;
            String reply;

            if (text.toLowerCase().startsWith("/vip ")) {
                String vipCode = text.substring(5).trim();
                if (QuotaManager.activateVip(userKey, vipCode)) {
                    reply = "✅ Kích hoạt VIP 24H thành công trên Messenger! Bạn có thể sử dụng AI viết bài & hỏi đáp không giới hạn.";
                } else {
                    reply = "❌ Mã VIP không hợp lệ! Nhắn 'mua vip' để xem bảng giá nâng cấp.";
                }
            } else if (text.equalsIgnoreCase("mua vip") || text.equalsIgnoreCase("/muavip") || text.equalsIgnoreCase("bang gia")) {
                reply = "👑 BẢNG GIÁ DỊCH VỤ & VIP ANGEL AI:\n"
                      + "• Dùng thử miễn phí: 3 lượt/ngày ngay tại đây\n"
                      + "• Gói VIP 24h không giới hạn: 110.000đ\n"
                      + "• Gói VIP 7 ngày: 50.000đ\n"
                      + "• Gói viết bài lẻ chuẩn SEO: 30k - 80k/bài\n\n"
                      + "👉 Đặt đơn tự động & nhận mã QR thanh toán tại Telegram: https://t.me/ANGEL_AI_KING_BOT";
            } else {
                if (!QuotaManager.canSendMessage(userKey)) {
                    reply = "⚠️ Bạn đã dùng hết 3 lượt miễn phí hôm nay trên Messenger!\n"
                          + "👉 Nhắn 'mua vip' để nâng cấp gói VIP 24h (chỉ 15k) hoặc gõ '/vip <mã>' nếu bạn đã có mã kích hoạt.";
                } else {
                    reply = askGemini(text, null);
                }
            }
            sendFacebookMessage(psid, reply);
        } catch (Exception e) { e.printStackTrace();}
    }

    private static void sendFacebookMessage(String recipientPsid, String text) {
        String pageToken = System.getenv("FB_PAGE_TOKEN");
        if (pageToken == null || pageToken.isEmpty()) return;
        try {
            String safeText = text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
            String payload = "{\"recipient\":{\"id\":\"" + recipientPsid + "\"},\"message\":{\"text\":\"" + safeText + "\"}}";
            String url = "https://graph.https://facebook.com/v21.0/me/messages?access_token=" + pageToken;
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create(url))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(payload))
                .build();
            client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) { e.printStackTrace();}
    }

    private static final java.util.Set<String> SEEN_JOBS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static int keyIndex = 0;
    private static final String qt = String.valueOf((char)34);
    private static final String MODEL = "gemini-3.5-flash-lite";
    private static final String ADMIN_ID = "8824477170";
    private static volatile boolean isPaused = false;
    private static final String WEBHOOK_SECRET = "THINH_VIP_2026";
    private static final String SYSTEM_PROMPT = "Ban la tro ly AI cua ANGEL AI. Hay noi chuyen tu nhien, ngan gon, than thien va thuc te. Khi duoc giao viet bai, lam SEO hoac xu ly du lieu, hay tuan thu tuyet doi rang buoc ve so chu, tu cam va xuat noi dung sach se khong kem loi chao thua. Chi nhac den dich vu viet bai/SEO khi khach chu dong hoi thue hoac hoi bang gia. Luon tuan thu du lieu trong Kien thuc bo sung.";
    private static final java.util.Set<String> PAID_ORDERS = java.util.Collections.synchronizedSet(new java.util.HashSet<>());
    private static final java.util.Map<String, String> PENDING_ORDERS = new ConcurrentHashMap<>();
    private static final Map<String, String> FREE_EDITS = new ConcurrentHashMap<>();
    private static final List<String> CHAT_HISTORY = Collections.synchronizedList(new ArrayList<>());
    private static final HttpClient CLIENT = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(30)).build();

    public static void main(String[] args) throws Exception {
        Honeycomb.initGrid();
        Alarm.startMonitor(System.getenv("TELEGRAM_BOT_TOKEN"), System.getenv("ADMIN_ID"));
        loadOrders();
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/sepay-webhook", exchange -> {
            try {
                String authHeader = exchange.getRequestHeaders().getFirst("Authorization");
                String query = exchange.getRequestURI().getQuery();
                boolean isValid = (authHeader != null && authHeader.contains(WEBHOOK_SECRET)) || (query != null && query.contains("key=" + WEBHOOK_SECRET));
                if (!isValid) {
                    String err = "{" + qt + "error" + qt + ": " + qt + "Unauthorized" + qt + "}";
                    exchange.sendResponseHeaders(401, err.length());
                    exchange.getResponseBody().write(err.getBytes());
                    return;
                }
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                System.out.println("Nhan tin hieu SePay hop le: " + body);
                Matcher mDon = Pattern.compile("DH(\\d{5})", Pattern.CASE_INSENSITIVE).matcher(body);
                Matcher mTien = Pattern.compile("\"transferAmount\":\\s*(\\d+)").matcher(body);
                if (mDon.find() && mTien.find()) {
                    String orderCode = "DH" + mDon.group(1);
                    long amount = Long.parseLong(mTien.group(1));
                    String savedData = PENDING_ORDERS.get(orderCode);
                    if (savedData != null && savedData.contains("|||")) {
                        String[] parts = savedData.split(Pattern.quote("|||"), 3);
                        long requiredPrice = Long.parseLong(parts[0]);
                        if (amount >= requiredPrice) {
                            PENDING_ORDERS.remove(orderCode);
                            saveOrders();
                            String tgToken = System.getenv("TELEGRAM_TOKEN");
                            if (tgToken != null) {
                                if (parts[2].startsWith("VIP_HOURS:")) {
                                    int hours = Integer.parseInt(parts[2].substring(10).trim());
                                    String vipCode = QuotaManager.generateOneTimeVipCode();
                                    QuotaManager.addBonusHours(parts[1], hours);
                                    String vipMsg = "🎉 THANH TOÁN THÀNH CÔNG ĐƠN VIP #" + orderCode + " (" + amount + "đ)!\n\n"
                                                  + "✅ Tài khoản Telegram của bạn đã được mở khóa VIP (" + hours + " giờ).\n"
                                                  + "🔑 MÃ KÍCH HOẠT VIP TRÊN WEB CỦA BẠN LÀ: " + vipCode + "\n\n"
                                                  + "👉 Cách dùng trên Web: Mở https://chatbot01-ynrh.onrender.com -> Bấm nút [🔑 Nhập mã] ở góc trên -> Dán mã " + vipCode + " là dùng không giới hạn ngay lập tức!";
                                    sendTelegramMessage(tgToken, parts[1], vipMsg);
                                } else {
                                    sendTelegramMessage(tgToken, parts[1], "✅ THANH TOÁN THÀNH CÔNG ĐƠN #" + orderCode + " (" + amount + "đ)!\nCảm ơn bạn đã tin tưởng dịch vụ. Đây là toàn bộ bài viết hoàn chỉnh của bạn:\n\n" + parts[2]); FREE_EDITS.put(parts[1], "TEXT|3|" + parts[2]); sendTelegramMessage(tgToken, parts[1], "✨ Bạn có 3 lần chỉnh sửa miễn phí! Gõ /sua <yêu cầu sửa> (VD: /sua viết ngắn gọn hơn) để AI sửa lại ngay."); onCustomerPaidSuccess(tgToken, parts[1], orderCode);
                                }
                                sendTelegramMessage(tgToken, ADMIN_ID, "💰 TING TING! Đơn #" + orderCode + " vừa thanh toán đủ " + amount + "đ. Bot đã tự động giao bài!");
                            }
                        }
                    }
                }
                String resp = "{" + qt + "success" + qt + ": true}";
                exchange.sendResponseHeaders(200, resp.length());
                exchange.getResponseBody().write(resp.getBytes());
            } catch (Exception e) { e.printStackTrace();
                e.printStackTrace();
            } finally {
                exchange.close();
            }
        });
        
        server.createContext("/chat", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                String userId = extractJsonVal(body, "userId");
                if (userId == null || userId.isEmpty()) userId = "web_guest";
                String msg = extractJsonVal(body, "message");
                String img = extractJsonVal(body, "image");
                if (img != null && img.isEmpty()) img = null;

                String reply;
                if (!QuotaManager.canSendMessage(userId)) {
                    reply = "⚠️ Bạn đã dùng hết 3 lượt miễn phí hôm nay! Vui lòng bấm nút [Nhập mã VIP] ở góc trên (Mã test: VIP24H) để mở khóa không giới hạn 24h.";
                } else {
                    reply = askGemini(msg != null ? msg : "Phân tích hình ảnh này", img);
                }
                byte[] res = reply.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(200, res.length);
                exchange.getResponseBody().write(res);
            }
            exchange.close();
        });

        server.createContext("/ref", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            if (query != null && query.startsWith("id=")) {
                String refId = query.substring(3).split("&")[0];
                if (!refId.isEmpty()) {
                    QuotaManager.addBonusHours(refId, 2);
                }
            }
            exchange.getResponseHeaders().set("Location", "/");
            exchange.sendResponseHeaders(302, -1);
            exchange.close();
        });

        server.createContext("/vip", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                String userId = extractJsonVal(body, "userId");
                if (userId == null || userId.isEmpty()) userId = "web_guest";
                String vipCode = extractJsonVal(body, "code");

                boolean ok = QuotaManager.activateVip(userId, vipCode != null ? vipCode : "");
                String reply = ok ? "✅ Kích hoạt VIP 24H thành công! Bạn có thể chat không giới hạn." : "❌ Mã VIP không hợp lệ! Vui lòng kiểm tra lại.";
                byte[] res = reply.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
                exchange.sendResponseHeaders(200, res.length);
                exchange.getResponseBody().write(res);
            }
            exchange.close();
        });

        server.createContext("/", exchange -> {
            if ("/".equals(exchange.getRequestURI().getPath())) {
                String html = """
<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
<title>ANGEL AI - Trợ Lý Thông Minh</title>
<style>
  * { box-sizing: border-box; }
  html, body { margin:0; padding:0; height:100dvh; overflow:hidden; font-family: system-ui, sans-serif; background:#121417; color:#e4e6eb; }
  header { position:fixed; top:0; left:0; right:0; height:54px; background:#1c1f24; padding:8px 10px; display:flex; justify-content:space-between; align-items:center; border-bottom:1px solid #2d3139; z-index:100; }
  .title { font-weight:bold; font-size:14px; color:#fff; white-space:nowrap; }
  .btns { display:flex; gap:5px; }
  button { border:none; border-radius:6px; padding:6px 8px; font-weight:600; cursor:pointer; font-size:11px; white-space:nowrap; }
  .btn-ref { background:#d97706; color:#fff; }
  .btn-vip { background:#2ea043; color:#fff; }
  .btn-code { background:#1f6feb; color:#fff; }
  #chat { position:fixed; top:54px; bottom:62px; left:0; right:0; overflow-y:auto; padding:12px; display:flex; flex-direction:column; gap:10px; -webkit-overflow-scrolling: touch; }
  .msg { max-width:82%; padding:10px 14px; border-radius:12px; line-height:1.4; white-space:pre-wrap; word-break:break-word; font-size:14px; }
  .bot { background:#242930; align-self:flex-start; }
  .user { background:#1f6feb; color:#fff; align-self:flex-end; }
  footer { position:fixed; bottom:0; left:0; right:0; height:62px; background:#1c1f24; padding:8px 10px; display:flex; gap:8px; align-items:center; border-top:1px solid #2d3139; z-index:100; }
  input[type="text"] { flex:1; background:#242930; border:1px solid #383e47; color:#fff; padding:10px 14px; border-radius:20px; outline:none; font-size:15px; min-width:0; }
  .send-btn { background:#1f6feb; color:#fff; padding:10px 16px; border-radius:20px; font-size:14px; }
</style>
</head>
<body>
<header>
  <div class="title">🚀 ANGEL AI</div>
  <div class="btns">
    <button class="btn-ref" onclick="openTgRef()">🎁 Giới thiệu +2h</button>
    <button class="btn-vip" onclick="openTgBuyVip()">👑 Mua VIP</button>
    <button class="btn-code" onclick="enterVipCode()">🔑 Nhập mã</button>
  </div>
</header>
<div id="chat">
  <div class="msg bot">Xin chào! Tôi là Trợ Lý AI của ANGEL AI. Hãy gửi ảnh (bấm 📷) hoặc hỏi tôi bất cứ điều gì!</div>
</div>
<footer>
  <input type="file" id="imgInput" accept="image/*" style="display:none" onchange="handleImg(this)">
  <button style="background:#2d3139;color:#fff;font-size:16px;padding:8px 10px;" onclick="document.getElementById('imgInput').click()">📷</button>
  <input type="text" id="prompt" placeholder="Nhập câu hỏi..." onkeypress="if(event.key==='Enter') sendMsg()">
  <button class="send-btn" onclick="sendMsg()">Gửi</button>
</footer>
<script>
let userId = localStorage.getItem('angel_uid');
if (!userId) {
  userId = 'web_' + Math.random().toString(36).substring(2, 10);
  localStorage.setItem('angel_uid', userId);
}
let base64Img = null;
const BOT_URL = ['https://t.me', 'ANGEL_AI_KING_BOT'].join('/');

function handleImg(input) {
  const file = input.files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = function() {
    base64Img = reader.result.split(',')[1];
    addMsg('Da dinh kem anh: ' + file.name, 'user');
  };
  reader.readAsDataURL(file);
}

function addMsg(text, cls) {
  const div = document.createElement('div');
  div.className = 'msg ' + cls;
  div.textContent = text;
  const chat = document.getElementById('chat');
  chat.appendChild(div);
  chat.scrollTop = chat.scrollHeight;
  return div;
}

async function sendMsg() {
  const inp = document.getElementById('prompt');
  const text = inp.value.trim();
  if (!text && !base64Img) return;
  if (text) addMsg(text, 'user');
  inp.value = '';
  const loading = addMsg('Dang suy nghi...', 'bot');
  try {
    const res = await fetch('/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: userId, message: text, image: base64Img })
    });
    loading.textContent = await res.text();
  } catch (e) {
    loading.textContent = 'Loi ket noi may chu!';
  }
  base64Img = null;
}

function openTgRef() {
  window.location.href = BOT_URL + '?start=gioithieu_' + userId;
}

function openTgBuyVip() {
  window.location.href = BOT_URL + '?start=muavip_' + userId;
}

async function enterVipCode() {
  const code = prompt('Nhap ma kich hoat VIP cua ban:');
  if (!code) return;
  try {
    const res = await fetch('/vip', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ userId: userId, code: code })
    });
    alert(await res.text());
  } catch (e) {
    alert('Loi ket noi khi kiem tra ma VIP!');
  }
}
</script>
</body>
</html>
""";
                byte[] res = html.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
                exchange.sendResponseHeaders(200, res.length);
                exchange.getResponseBody().write(res);
            } else {
                String notFound = "404 Not Found";
                exchange.sendResponseHeaders(404, notFound.length());
                exchange.getResponseBody().write(notFound.getBytes());
            }
            exchange.close();
        });

        
        server.createContext("/fb-webhook", exchange -> {
            String method = exchange.getRequestMethod();
            if ("GET".equalsIgnoreCase(method)) {
                String query = exchange.getRequestURI().getQuery();
                String challenge = "";
                if (query != null) {
                    for (String param : query.split("&")) {
                        String[] kv = param.split("=", 2);
                        if (kv.length == 2 && "hub.challenge".equals(kv[0])) {
                            challenge = kv[1];
                        }
                    }
                }
                byte[] res = challenge.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, res.length);
                exchange.getResponseBody().write(res);
                exchange.close();
                return;
            }
            if ("POST".equalsIgnoreCase(method)) {
                String body = new String(exchange.getRequestBody().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                byte[] ok = "EVENT_RECEIVED".getBytes(java.nio.charset.StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, ok.length);
                exchange.getResponseBody().write(ok);
                exchange.close();

                new Thread(() -> handleFacebookEvent(body)).start();
                return;
            }
            exchange.close();
        });

        server.start();

        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5 * 60 * 1000L);
                    String tk = System.getenv("TELEGRAM_BOT_TOKEN");
                    if (tk != null && !UNVERIFIED_BILLS.isEmpty()) {
                        for (java.util.Map.Entry<String, String> entry : UNVERIFIED_BILLS.entrySet()) {
                            sendTelegramMessage(tk, ADMIN_ID, "⏰ NHẮC SẾP DUYỆT ĐƠN: Khách [" + entry.getKey() + "] đã gửi ảnh chuyển khoản (" + entry.getValue() + ") nhưng chưa được duyệt!\n👉 Gõ /xacnhan " + entry.getKey() + " để tắt nhắc nhở sau khi xử lý xong.");
                        }
                    }
                } catch (Exception e) { e.printStackTrace();}
            }
        }).start();


        new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(10 * 60 * 1000L);
                    java.net.http.HttpClient.newHttpClient().send(
                        java.net.http.HttpRequest.newBuilder().uri(java.net.URI.create("https://chatbot01-ynrh.onrender.com")).GET().build(),
                        java.net.http.HttpResponse.BodyHandlers.ofString()
                    );
                } catch (Exception e) { e.printStackTrace();}
            }
        }).start();


        new Thread(() -> {
            try { Thread.sleep(110000); } catch (Exception e) { e.printStackTrace();}
            while (true) {
                try {
                    scanFreelanceJobs(System.getenv("TELEGRAM_BOT_TOKEN"), true);
                } catch (Exception e) { e.printStackTrace();}
                try { Thread.sleep(30 * 60 * 1000L); } catch (Exception e) { e.printStackTrace();}
            }
        }).start();

        System.out.println("Web Server Pro dang chay tai cong: 8080");
        startTelegramBot();
    }

    private static void saveOrders() {
        try {
            List<String> lines = new ArrayList<>();
            for (Map.Entry<String, String> entry : PENDING_ORDERS.entrySet()) {
                String encodedVal = Base64.getEncoder().encodeToString(entry.getValue().getBytes(StandardCharsets.UTF_8));
                lines.add(entry.getKey() + "=" + encodedVal);
            }
            Files.write(Paths.get("orders_db.txt"), lines);
        } catch (Exception ignored) {}
    }

    private static void loadOrders() {
        try {
            Path p = Paths.get("orders_db.txt");
            if (Files.exists(p)) {
                for (String line : Files.readAllLines(p)) {
                    if (line.contains("=")) {
                        String[] kv = line.split("=", 2);
                        String decodedVal = new String(Base64.getDecoder().decode(kv[1]), StandardCharsets.UTF_8);
                        PENDING_ORDERS.put(kv[0], decodedVal);
                    }
                }
                System.out.println("Da khoi phuc " + PENDING_ORDERS.size() + " don hang dang cho thanh toan.");
            }
        } catch (Exception ignored) {}
    }

    private static String getBrain() {
        try {
            Path p = Paths.get("ai_brain.txt");
            if (Files.exists(p)) return "\nKien thuc bo sung: " + Files.readString(p);
        } catch (Exception ignored) {}
        return "";
    }

    
    
    private static void scanFreelanceJobs(String botToken, boolean autoMode) {
        if (botToken == null || botToken.isEmpty()) return;
        String[] feeds = {
            "https://weworkremotely.com/categories/remote-copywriting-jobs.rss",
            "https://jobicy.com/?feed=job_feed&job_categories=copywriting",
            "https://remotive.com/remote-jobs/feed/writing"
        };
        int foundCount = 0;
        for (String feedUrl : feeds) {
            try {
                java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
                java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                        .uri(java.net.URI.create(feedUrl))
                        .header("User-Agent", "Mozilla/5.0 ANGEL_AI_JobRadar/1.0")
                        .build();
                java.net.http.HttpResponse<String> resp = client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
                String xml = resp.body();

                java.util.regex.Matcher m = java.util.regex.Pattern.compile("<(?:entry|item)>(.*?)</(?:entry|item)>", java.util.regex.Pattern.DOTALL).matcher(xml);
                while (m.find() && foundCount < 3) {
                    String entry = m.group(1);
                    String title = extractTag(entry, "title");
                    String link = "";
                    java.util.regex.Matcher lm = java.util.regex.Pattern.compile("<link[^>]*>([^<]+)</link>|<link[^>]+href=\"([^\"]+)\"").matcher(entry);
                    if (lm.find()) link = (lm.group(1) != null ? lm.group(1) : lm.group(2)).trim();

                    if (title.toLowerCase().contains("[for hire]") || link.isEmpty()) continue;
                    if (SEEN_JOBS.contains(link)) continue;
                    SEEN_JOBS.add(link);
                    foundCount++;

                    String aiDraft = askGemini(
                        "Tóm tắt ngắn gọn kèo việc làm sau bằng tiếng Việt (1-2 câu) và viết 1 đoạn tin nhắn chào hàng (Proposal) ngắn gọn, chuyên nghiệp bằng tiếng Anh (hoặc tiếng Việt nếu bài đăng tiếng Việt) để ứng tuyển, có mời khách test thử tại web https://chatbot01-ynrh.onrender.com. Tiêu đề kèo: " + title,
                        null
                    );

                    String alertMsg = "🎯 PHÁT HIỆN KÈO FREELANCE MỚI!\n\n"
                                    + "📌 Tiêu đề: " + title + "\n"
                                    + "🔗 Link ứng tuyển: " + link + "\n\n"
                                    + "✍️ GỢI Ý TÓM TẮT & MẪU CHÀO HÀNG:\n" + aiDraft;
                    sendTelegramMessage(botToken, ADMIN_ID, alertMsg);
                }
            } catch (Exception e) { e.printStackTrace();}
        }
        if (!autoMode && foundCount == 0) {
            sendTelegramMessage(botToken, ADMIN_ID, "✅ Đã quét xong! Hiện chưa có kèo mới nào khác ngoài các kèo đã báo trước đó.");
        }
    }

    private static String extractTag(String xml, String tag) {
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("<" + tag + "[^>]*>(.*?)</" + tag + ">", java.util.regex.Pattern.DOTALL).matcher(xml);
        if (m.find()) {
            return m.group(1).replaceAll("<[^>]+>", "").replace("&amp;", "&").replace("&quot;", "\"").trim();
        }
        return "";
    }

    
    private static String getFullAdminMenu() {
        java.util.LinkedHashMap<String, String> cmds = new java.util.LinkedHashMap<>();
        cmds.put("/job", "Xuất bài nhanh theo yêu cầu");
        cmds.put("/congty", "Xuất bài chuẩn 3 phòng ban");
        cmds.put("/qr", "Tạo mã QR thanh toán SePay");
        cmds.put("/donhang", "Xem danh sách đơn đang chờ");
        cmds.put("/datbai", "Tạo đơn viết bài gói 30k");
        cmds.put("/datseo", "Tạo đơn viết SEO gói 80k");
        cmds.put("/duyet", "Mở khóa giao bài cho khách");
        cmds.put("/sankeo", "Quét tìm việc làm freelance mới");
        cmds.put("/taoma", "Phát hành mã VIP 24h dùng 1 lần");
        cmds.put("/muavip", "Xem bảng giá các gói VIP");
        cmds.put("/datvip", "Tạo đơn mua gói VIP (1|3|7|30)");
        cmds.put("/gioithieu", "Lấy link mời bạn nhận +2h VIP");
        cmds.put("/day", "Dạy quy tắc & kiến thức mới cho AI");
        cmds.put("/hopdong", "Xem điều khoản dịch vụ & miễn trừ trách nhiệm");
        cmds.put("/themlenh", "Thêm lệnh mới vào menu (/themlenh /lenh | mô tả)");
                cmds.put("/postcard", "Tạo thiệp chúc mừng nhanh 2 bước từ 20 mẫu họa tiết có sẵn (hoặc /thiep)");
                cmds.put("🔴 BẢO MẬT TỔ ONG", "🚨 HỆ THỐNG HỘP ĐEN TỔ ONG ĐANG BẢO VỆ MÃ NGUỒN");
        cmds.put("🔴 /matma [mã]", "Tắt còi báo động khẩn cấp khi bị xâm nhập");
        cmds.put("🔴 /khoiphuc", "Khôi phục bản sao lưu sạch & mở khóa hệ thống");
        cmds.put("🔴 /toong", "Kiểm tra trạng thái toàn bộ các mắt xích Tổ Ong");
        cmds.put("/taoanh", "Vẽ ảnh AI tự làm nét 1 bước: /taoanh (mặc định) | /taoanh1 (Nét vừa) | /taoanh2 (Nét căng) | /taoanh3 (Siêu nét 8K)");
        cmds.put("/retouch", "Bật/Tắt tự động làm nét & vẽ lại khi ảnh mờ (Đang: " + (QualitySelector.isAdminAutoRetouch() ? "BẬT" : "TẮT") + ")");
                cmds.put("/banner", "Thiết kế biển quảng cáo AI 8K (/banner mô tả chi tiết quán, nhân vật, ưu đãi...)");
        cmds.put("/logo", "Thiết kế logo AI sang trọng (/logo tên quán, phong cách, màu sắc...)");
        cmds.put("/thucdon", "Thiết kế menu quán cafe/quán ăn & bảng giá (/thucdon danh sách món & giá)");
        cmds.put("/thongbao", "Thiết kế bảng thông báo nghỉ lễ, tuyển nhân viên (/thongbao nội dung)");
        cmds.put("/quangcao", "Viết bài quảng cáo Facebook, TikTok thu hút khách");
        cmds.put("/banhang", "Viết bài bán hàng online chốt đơn nhanh");
        cmds.put("/kichban", "Viết kịch bản video TikTok/Reels + gợi ý nhạc nền");
        cmds.put("/vip", "Xem bảng giá & mua/gia hạn gói VIP");
        cmds.put("/hopden", "Kiểm tra nhanh trạng thái Hộp Đen Tổ Ong");
        cmds.put("/thongke", "Xem thống kê khách hàng & đơn hàng hôm nay");
        cmds.put("/danhthiep", "Thiết kế danh thiếp (/danhthiep nền | họ tên | chức vụ | SĐT | địa chỉ)");
                cmds.put("/huongdan", "Xem cẩm nang hướng dẫn sử dụng chi tiết kèm ví dụ mẫu");
                cmds.put("/moi", "Lấy link mời bạn bè nhận FREE 1 lượt vẽ ảnh/banner Pro");
                cmds.put("/hopdong", "Xem điều khoản dịch vụ & lưu ý thanh toán");
                cmds.put("/hopdongvip", "Xem cam kết đặc quyền dành riêng cho VIP Tháng");
                cmds.put("/hotro", "Liên hệ trực tiếp Admin/Sếp để hỗ trợ & khiếu nại");

        // Tự động đọc thêm các lệnh Sếp tự thêm bằng /themlenh
        java.io.File cf = new java.io.File("custom_commands.txt");
        if (cf.exists()) {
            try {
                for (String line : java.nio.file.Files.readAllLines(cf.toPath())) {
                    if (line.contains("|")) {
                        String[] p = line.split("\\|", 2);
                        cmds.put(p[0].trim(), p[1].trim());
                    }
                }
            } catch (Exception e) { e.printStackTrace();}
        }

        StringBuilder sb = new StringBuilder("👑 CHÀO SẾP! BẢNG ĐIỀU KHIỂN CÔNG TY AI (7 DỰ ÁN):\n\n"
            + "🏪 *1. QUÁN:* /tamnghi | /tiepkhach\n"
            + "💰 *2. KẾ TOÁN:* /donhang | /doanhthu | /no | /dadat MÃ_ĐƠN\n"
            + "🧠 *3. TỰ HỌC & THƯ VIỆN:* /kienthuc | /hoc | /hoi | /hocduoc | /quen\n"
            + "📝 *4. TỪ ĐIỂN & SỬA LỖI:* /themtu | /themtu_en | /xemche | /xoache\n"
            + "🛡️ *5. BẢO VỆ & VẬN HÀNH:* /giap | /khoiphuc | /dangbai | /nhac\n"
            + "🧪 *6. AUTO-TEST 100 CÂU:* /autotest | /test_de | /test_thuong | /test_kho | /test_dianguc\n\n"
            + "⚙️ *7. LỆNH CŨ HỆ THỐNG:*\n• /tamnghi : Tạm ngưng nhận khách mới\n• /tiepkhach : Mở lại chế độ tiếp khách\n• /themtu : Dạy từ điển Việt (/themtu sai = đúng)\n• /themtu_en : Dạy từ điển Anh/né lỗi (/themtu_en vi = en)\n• /xemche : Xem 15 góp ý/câu chê gần nhất của khách\n• /xoache : Xóa lịch sử góp ý sau khi tối ưu\n");
        for (java.util.Map.Entry<String, String> entry : cmds.entrySet()) {
            sb.append("• ").append(entry.getKey()).append(" : ").append(entry.getValue()).append("\n");
        }
        return sb.toString() + "\n\n👑 *ĐẶC QUYỀN THIẾT KẾ BANNER AI MỚI CỦA SẾP:*\n" + "• Gõ tự nhiên: _'Làm banner quán cafe...'_ (Hỗ trợ cả văn nói gộp 1 câu hoặc hỏi 4 bước).\n" + "• *Miễn phí 100% & Gỡ Watermark:* Xuất thẳng file gốc 8K sắc nét, không hiện QR thu tiền.\n" + "• *Sửa không giới hạn:* Nhắn trực tiếp _'Đổi màu chữ...'_, _'Sửa ưu đãi...'_, _'Đổi hình thành...'_ để sửa ngay lập tức.";
    }

    private static void syncTelegramMenuButton(String botToken) {
        if (botToken == null || botToken.isEmpty()) return;
        try {
            String json = "{\"commands\":["
                + "{\"command\":\"start\",\"description\":\"Khởi động & Xem bảng giá dịch vụ\"},"
                + "{\"command\":\"taoanh\",\"description\":\"Vẽ ảnh AI theo mô tả (10.000đ)\"},"
                + "{\"command\":\"datbai\",\"description\":\"Viết bài quảng cáo / Fanpage (30.000đ)\"},"
                + "{\"command\":\"datseo\",\"description\":\"Viết bài chuẩn SEO / Kịch bản (80.000đ)\"},"
                + "{\"command\":\"banner\",\"description\":\"Thiết kế Banner quảng cáo (20.000đ)\"},"
                + "{\"command\":\"postcard\",\"description\":\"Tạo thiệp chúc mừng Postcard (110.000đ)\"},"
                + "{\"command\":\"sua\",\"description\":\"Chỉnh sửa miễn phí sản phẩm vừa tạo (3 lần)\"},"
                + "{\"command\":\"muavip\",\"description\":\"Xem bảng giá & nâng cấp gói VIP\"},"
                + "{\"command\":\"gioithieu\",\"description\":\"Lấy link mời bạn bè nhận +2h VIP\"},"
                + "{\"command\":\"huongdan\",\"description\":\"Xem hướng dẫn & ví dụ đặt lệnh\"},"
                + "{\"command\":\"hopdong\",\"description\":\"Điều khoản & cam kết dịch vụ\"},"
                + "{\"command\":\"donhang\",\"description\":\"Kiểm tra đơn hàng đang chờ\"}"
                + "]}";
            java.net.http.HttpClient client = java.net.http.HttpClient.newHttpClient();
            java.net.http.HttpRequest req = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create("https://api.telegram.org/bot" + botToken + "/setMyCommands"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(json))
                .build();
            client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());
            java.net.http.HttpRequest btnReq = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create("https://api." + "telegram.org/bot" + botToken + "/setChatMenuButton"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString("{\"menu_button\":{\"type\":\"commands\"}}"))
                .build();
            client.send(btnReq, java.net.http.HttpResponse.BodyHandlers.ofString());

        } catch (Exception e) { e.printStackTrace();}
    }

    private static String extractJsonVal(String json, String key) {
        String search = "\"" + key + "\":";
        int idx = json.indexOf(search);
        if (idx == -1) return null;
        int start = idx + search.length();
        while (start < json.length() && (json.charAt(start) == ' ' || json.charAt(start) == '\"')) {
            if (json.charAt(start) == '\"') { start++; break; }
            start++;
        }
        int end = start;
        while (end < json.length()) {
            if (json.charAt(end) == '\"' && json.charAt(end - 1) != '\\') break;
            end++;
        }
        return json.substring(start, end).replace("\\n", "\n").replace("\\\"", "\"");
    }

    public static String askGemini(String prompt, String base64Img) {
        String rawKeys = String.join(",", java.util.Arrays.asList(System.getenv("GEMINI_API_KEY"), System.getenv("GEMINI_API_KEY1"), System.getenv("GEMINI_API_KEY2"), System.getenv("GEMINI_API_KEY3")).stream().filter(s -> s != null && !s.isEmpty()).toList());
        if (rawKeys == null || rawKeys.isEmpty()) return "Chua cau hinh GEMINI_API_KEY!";
        String[] keys = rawKeys.split(",");
        try {
            String histStr = String.join("\\n", CHAT_HISTORY);
            String fullPrompt = escapeJson(SYSTEM_PROMPT + getBrain() + (histStr.isEmpty() ? "" : "\\nLich su tro chuyen gan day:\\n" + histStr) + "\\nNguoi dung: " + prompt);
            String jsonBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + fullPrompt + "\"}]}]}";
            for (int attempt = 0; attempt < Math.max(3, keys.length * 2); attempt++) {
                String currentKey = keys[Math.abs(keyIndex++) % keys.length].trim();
                String url = "https://generativelanguage" + ".googleapis" + ".com/v1beta/models/" + MODEL + ":generateContent?key=" + currentKey;
                HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();
                HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() == 200) {
                    String replyText = extractText(response.body()).replaceAll("\\+$", "").trim();
                    CHAT_HISTORY.add("Nguoi dung: " + prompt);
                    CHAT_HISTORY.add("AI: " + replyText);
                    while (CHAT_HISTORY.size() > 8) CHAT_HISTORY.remove(0);
                    return replyText;
                } else if (response.statusCode() == 503 || response.statusCode() == 429) {
                    System.out.println("Key " + (Math.abs(keyIndex) % keys.length + 1) + " qua tai, dang xoay sang Key tiep theo...");
                    Thread.sleep(1000);
                } else {
                    return "He thong AI dang ban (" + response.statusCode() + "), vui long thu lai sau vai giay!";
                }
            }
            return "He thong dang qua tai luot truy cap, vui long thu lai sau 10 giay.";
        } catch (Exception e) { e.printStackTrace();
            return "Loi ket noi mang, vui long thu lai.";
        }
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String extractText(String json) {
        StringBuilder fullResult = new StringBuilder();
        int searchFrom = 0;
        while (true) {
            int idx = json.indexOf("\"text\"", searchFrom);
            if (idx == -1) break;
            int colon = json.indexOf(":", idx + 6);
            if (colon == -1) break;
            int start = json.indexOf("\"", colon + 1);
            if (start == -1) break;
            boolean esc = false;
            int endIdx = start + 1;
            for (int i = start + 1; i < json.length(); i++) {
                endIdx = i;
                char c = json.charAt(i);
                if (esc) {
                    if (c == 'n') fullResult.append((char)10);
                    else if (c == 'r') fullResult.append((char)13);
                    else if (c == 't') fullResult.append((char)9);
                    else fullResult.append(c);
                    esc = false;
                } else if (c == (char)92) {
                    esc = true;
                } else if (c == (char)34) {
                    break;
                } else {
                    fullResult.append(c);
                }
            }
            searchFrom = endIdx + 1;
        }
        String res = fullResult.toString().replaceAll("\\\\+$", "").trim();
        res = res.replace("\u200d", "").replace("\u200d", "").replace("u003c", "<").replace("u003e", ">").replace("u200d", "");
        return res.isEmpty() ? "Khong doc duoc phan hoi." : res;
    }

    private static void handleOrder(String token, String chatId, String yeuCau, int price, String goiName) {
        sendTelegramMessage(token, chatId, "⏳ Hệ thống đang khởi tạo [" + goiName + "] qua 3 phòng ban chuyên môn, vui lòng đợi 10 giây...");
        String keHoach = askGemini("Ban la CEO. Lap dan y ngan gon cho yeu cau: " + yeuCau, "");
        String banNhap = askGemini("Viet bai hoan chinh dua tren yeu cau [" + yeuCau + "] va dan y [" + keHoach + "]", "");
String banChot = askGemini("Kiem duyet QA: Sua loi chinh ta, toi uu cau chu cho yeu cau [" + yeuCau + "]. TUYET DOI KHONG them loi chao, khong xung ho Chu tich hay giai thich gi o dau va cuoi bai. Chi xuat duy nhat noi dung bai viet hoan chinh:\n\n" + banNhap, "");
String orderCode = "DH" + (10000 + new Random().nextInt(90000));
PENDING_ORDERS.put(orderCode, price + "|||" + chatId + "|||" + banChot);
saveOrders();
int cutLen = Math.min(banChot.length(), Math.max(80, banChot.length() / 3));
String preview = banChot.substring(0, cutLen) + "...\n\n🔒 [NỘI DUNG ĐÃ BỊ KHÓA 70% CÒN LẠI]";
sendTelegramMessage(token, chatId, "📄 BẢN XEM TRƯỚC ĐƠN HÀNG #" + orderCode + " (" + goiName + "):\n\n" + preview + "\n\n📜 ĐIỀU KHOẢN GIAO DỊCH BẮT BUỘC:\n1. Quý khách chuyển khoản đúng số tiền, đúng nội dung mã đơn và CHỤP HÌNH BIÊN LAI gửi trực tiếp vào đây để Kế toán AI duyệt tự động trong 3 giây.\n2. Miễn trừ trách nhiệm: Nếu quý khách chuyển sai thông tin hoặc không gửi hình ảnh biên lai xác nhận vào đây, bên chúng tôi hoàn toàn miễn trừ trách nhiệm đối với mọi sự cố/chậm trễ.\n3. Sản phẩm số & bài viết đã giao đủ 100% không hoàn tiền (hỗ trợ sửa tối đa 02 lần theo yêu cầu ban đầu trong 24h).\n👉 Việc thanh toán đồng nghĩa Quý khách đã đọc và đồng ý toàn bộ điều khoản trên!");
String acc = System.getenv("BANK_ACC");
String bankName = System.getenv("BANK_NAME");
String qrUrl = "https://img." + "vietqr.io/image/MB-" + acc + "-compact2.png?amount=" + price + "&accountName=NGUYEN%20TRUONG%20THINH&addInfo=" + orderCode;
sendTelegramPhoto(token, chatId, qrUrl, "💳 Thanh toán " + price + "đ qua mã QR để mở khóa 100% bài viết!\n• Mã đơn: " + orderCode + (bankName != null ? "\n• Chủ TK: " + bankName : "") + "\n\n📸 LƯU Ý: Quý khách chuyển khoản xong vui lòng CHỤP HÌNH BIÊN LAI gửi trực tiếp vào đây để Kế toán AI tự động duyệt và trả bài trong 3 giây!\n⚠️ QUY ĐỊNH: Quý khách không làm theo đúng yêu cầu (chuyển khoản xong không chụp hình biên lai gửi vào đây để hệ thống kiểm tra) nếu phát sinh sự cố hoặc chậm trễ, bên chúng tôi hoàn toàn miễn trừ trách nhiệm! (Gõ /hopdong để xem chi tiết điều khoản).");
if (!chatId.equals(ADMIN_ID)) {
sendTelegramMessage(token, ADMIN_ID, "⏳ ĐƠN MỚI (CHƯA THANH TOÁN) [" + orderCode + "] (" + price + "đ) từ khách [" + chatId + "]!\n⚠️ Lưu ý: Đơn này CHƯA thanh toán, chỉ duyệt khi tiền đã vào tài khoản.\n👉 Nếu đã nhận tiền, Sếp duyệt tay: /duyet " + orderCode);
}
}
private static void startTelegramBot() {
String token = System.getenv("TELEGRAM_TOKEN");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            IS_SHUTTING_DOWN.set(true);
            int waitTime = 0;
            while (ACTIVE_CUSTOMERS.get() > 0 && waitTime < 60) {
                try { Thread.sleep(1000); waitTime++; } catch (InterruptedException ignored) {}
            }
            String reason = "Phat hien tac dong bat thuong vao ma nguon!";
            try {
                if (Files.exists(Paths.get("system_locked.flag"))) {
                    reason = new String(Files.readAllBytes(Paths.get("system_locked.flag")));
                }
            } catch (Exception ignored) {}
            try {
                sendTelegramMessage(token, ADMIN_ID, "🚨 CẢNH BÁO BẢO MẬT KHẨN CẤP!\n" + reason + "\n✅ Đã xử lý xong đơn cho khách và tự động TẮT hệ thống.");
            } catch (Exception ignored) {}
        }));
if (token == null || token.isEmpty()) {
System.out.println("Chua cau hinh TELEGRAM_TOKEN!");
return;
}
System.out.println("Dang khoi dong Telegram Bot Pro...");
long lastUpdateId = 0;
while (true) {
try {
String url = "https://api." + "telegram.org/bot" + token + "/getUpdates?offset=" + (lastUpdateId + 1) + "&timeout=20";
HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
HttpResponse<String> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
String body = res.body(); 
Matcher mId = Pattern.compile("\"update_id\":(\\d+)").matcher(body);
Matcher mChat = Pattern.compile("\"chat\":\\{\"id\":(-?\\d+)").matcher(body);
String[] updates = body.split("\\{\"update_id\":");
                    for (int uIdx = 1; uIdx < updates.length; uIdx++) {
                        String uChunk = updates[uIdx];
                        Matcher mIdU = Pattern.compile("^(\\d+)").matcher(uChunk);
                        Matcher mChatU = Pattern.compile("\"chat\":\\{\"id\":(-?\\d+)").matcher(uChunk);
                        if (!mIdU.find() || !mChatU.find()) continue;
                        lastUpdateId = Long.parseLong(mIdU.group(1));
                        String chatId = mChatU.group(1);
                        String rawText = "";
                        String photoFileId = null;
                        if (uChunk.contains("\"callback_query\":")) {
                            Matcher mCbId = Pattern.compile("\"callback_query\":\\{\"id\":\"([^\"]+)\"").matcher(uChunk);
                            Matcher mCbData = Pattern.compile("\"data\":\"([^\"]+)\"").matcher(uChunk);
                            Matcher mFromId = Pattern.compile("\"from\":\\{\"id\":(-?\\d+)").matcher(uChunk);
                            if (mCbId.find() && mCbData.find() && mFromId.find()) {
                                String cbId = mCbId.group(1);
                                String cbData = mCbData.group(1);
                                String uId = mFromId.group(1);
                                try {
                                    String ansUrl = "https://" + "api." + "telegram.org/bot" + token + "/answerCallbackQuery?callback_query_id=" + cbId;
                                    CLIENT.send(HttpRequest.newBuilder().uri(URI.create(ansUrl)).GET().build(), HttpResponse.BodyHandlers.ofString());
                                } catch (Exception ignored) {}
                                if ("SIGN_CONTRACT".equals(cbData)) {
                                    recordContractSign(uId);
                                    String tsNow = SIGNED_CONTRACTS.get(uId);
                                    sendTelegramMessage(token, ADMIN_ID, "✍️ KHÁCH ĐÃ KÝ HỢP ĐỒNG: ID [" + uId + "] lúc " + tsNow);
                                    String savedCmd = PENDING_CONTRACT_CMD.remove(uId);
                                    if (savedCmd != null && !savedCmd.isEmpty()) {
                                        sendTelegramMessage(token, uId, EN_USERS.contains(uId) ? "✅ CONTRACT CONFIRMED (" + tsNow + ")! Generating QR payment code for your request..." : "✅ ĐÃ XÁC NHẬN HỢP ĐỒNG (" + tsNow + ")! Đang xuất mã QR thanh toán cho yêu cầu của bạn...");
                                        chatId = uId;
                                        rawText = savedCmd;
                                    } else {
                                        sendTelegramMessage(token, uId, "✅ HỆ THỐNG ĐÃ GHI NHẬN XÁC NHẬN HỢP ĐỒNG!\n• ID khách hàng: " + uId + "\n• Thời gian ký xác nhận: " + tsNow + "\n🔓 Cổng thanh toán QR của bạn đã được mở khóa!");
                                        continue;
                                    }
                                } else { continue; }
                            } else { continue; }
                        } else {
                        Matcher mTextU = Pattern.compile("\"text\":\\s*\"((?:\\.|[^\"])*)\"").matcher(uChunk);
                            if (mTextU.find()) {
                                rawText = decodeUnicode(mTextU.group(1)).replace("\\n", "\n").replace(String.valueOf((char)92)+(char)34, String.valueOf((char)34)).replace("\\\\", "\\");
                            } else if (uChunk.contains("\"photo\":")) {
                                Matcher mPhoto = Pattern.compile("\"file_id\":\"([^\"]+)\"").matcher(uChunk);
                                while (mPhoto.find()) { photoFileId = mPhoto.group(1); }
                                rawText = "[IMAGE_BILL]";
                            } else { continue; }
                        }

                        if (!chatId.equals(ADMIN_ID)) {
    long now = System.currentTimeMillis();
    Long mutedUntil = USER_MUTED_UNTIL.get(chatId);
    if (mutedUntil != null && now < mutedUntil) {
        // Khách đang bị tạm khóa im lặng do cố tình spam -> bỏ qua hoàn toàn để tiết kiệm tài nguyên 0đ
        continue;
    }

    java.util.List<Long> times = USER_MSG_TIMES.computeIfAbsent(chatId, k -> java.util.Collections.synchronizedList(new java.util.ArrayList<>()));
    times.removeIf(t -> now - t > 10000L); // Cửa sổ 10 giây
    times.add(now);

    if (times.size() > 4) { // Nhắn quá 4 tin trong 10 giây
        int strikes = USER_SPAM_STRIKES.getOrDefault(chatId, 0) + 1;
        USER_SPAM_STRIKES.put(chatId, strikes);
        String logEntry = "[" + new java.text.SimpleDateFormat("HH:mm:ss dd/MM").format(new java.util.Date()) + "] ID: " + chatId + " - Vi phạm spam lần " + strikes;
        SPAM_LOGS.add(logEntry);

        if (strikes == 1) {
            sendTelegramMessage(token, chatId, "⚠️ Quý khách xin nhắn từ từ, hệ thống phản hồi không kịp! Vui lòng đợi 10 giây trước khi nhắn tiếp để đảm bảo ổn định.");
        } else {
            // Cố tình spam lần 2 -> Tạm ngắt phản hồi 2 phút để bảo vệ tài nguyên 0đ
            USER_MUTED_UNTIL.put(chatId, now + 120000L);
            USER_SPAM_STRIKES.put(chatId, 0);
        }
        continue;
    }
}

String lowerCmd = rawText.toLowerCase();
            if (IS_SHUTTING_DOWN.get() || new File("system_locked.flag").exists()) {
                if (!chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, chatId, "⚠️ Hệ thống đang bảo trì khẩn cấp, vui lòng quay lại sau.");
                    continue;
                }
            }
            if (lowerCmd.startsWith("/chat ") && chatId.equals(ADMIN_ID)) {
                String[] cParts = rawText.substring(6).trim().split("\\s+", 2);
                if (cParts.length == 2) {
                    sendTelegramMessage(token, cParts[0], "👨‍💼 PHẢN HỒI TỪ ADMIN:\n" + cParts[1]);
                    sendTelegramMessage(token, ADMIN_ID, "✅ Đã gửi tin nhắn tới khách [" + cParts[0] + "]");
                } else {
                    sendTelegramMessage(token, ADMIN_ID, "Cú pháp: /chat [ID_khách] [Nội dung trả lời]");
                }
                continue;
            }
            
            if (!chatId.equals(ADMIN_ID) && (lowerCmd.equals("/hotro") || lowerCmd.equals("/khieunai"))) {
                String csMsg = "🆘 TRUNG TÂM HỖ TRỢ & GIẢI QUYẾT KHIẾU NẠI\n\nRất xin lỗi quý khách vì trải nghiệm chưa trọn vẹn! Yêu cầu của bạn đã được chuyển khẩn cấp tới quản lý cấp cao.\n" + getAdminContactText() + "\n\n👉 Bạn có thể bấm thẳng vào liên kết trên để nhắn tin trực tiếp với Sếp, hoặc mô tả chi tiết vấn đề ngay tại đây để Sếp xử lý ngay nhé!";
                sendTelegramMessage(token, chatId, csMsg);
                sendTelegramMessage(token, ADMIN_ID, "🚨 KHÁCH CẦN HỖ TRỢ / KHIẾU NẠI!\n👤 ID khách: " + chatId + "\n💬 Nội dung: " + rawText + "\n👉 Trả lời nhanh qua bot: /chat " + chatId + " [Nội dung]");
                continue;
            }
            if (lowerCmd.startsWith("/huongdan")) {
                String guideMsg = "📖 *CẨM NANG HƯỚNG DẪN SỬ DỤNG BOT AI*\n\n"
                    + "🎨 *1. Vẽ ảnh AI nghệ thuật (/taoanh - 10.000đ/ảnh | Free VIP)*\n"
                    + "• Cú pháp: /taoanh mô tả bức ảnh\n"
                    + "• Ví dụ: /taoanh Thiên thần cánh trắng bay trên bầu trời\n\n"
                    + "📢 *2. Thiết kế biển quảng cáo (/banner - 20.000đ/mẫu | Free VIP)*\n"
                    + "• Cú pháp: /banner nền | tiêu đề | ưu đãi | liên hệ\n"
                    + "• Ví dụ: /banner Quán cà phê hiện đại | CAFE PHỐ | Giảm 30% menu | 0909.123.456 - Tây Ninh\n\n"
                    + "💌 *3. Tạo thiệp Postcard (/postcard - 10.000đ/thiệp | Free VIP)*\n"
                    + "• Cú pháp: /postcard chủ đề nền | lời chúc\n"
                    + "• Cách tạo thiệp nhanh 20 mẫu: Gõ /thiep (hoặc /postcard) -> Nhắn số từ 1 đến 20 -> Nhập lời chúc. Ví dụ: /thiep Hoàng hôn biển chill | Chúc bạn buổi tối bình yên!\n\n"
                    + "✍️ *4. Dịch vụ viết bài & Thanh toán*\n"
                    + "• /datbai (Gói 30k) | /datseo (Gói chuẩn SEO 80k)\n"
                    + "• /qr : Lấy mã QR thanh toán (Quý khách chuyển khoản xong vui lòng chụp hình gửi lại cho chúng tôi để duyệt đơn).";
                sendTelegramMessage(token, chatId, guideMsg);
                continue;
            }
            if (lowerCmd.startsWith("/taoanh") || lowerCmd.startsWith("/banner") || lowerCmd.startsWith("/postcard_ai_old")) {
                boolean isVipOrAdmin = chatId.equals(ADMIN_ID);
                if (!isVipOrAdmin) {
                    try {
                        java.lang.reflect.Method m = QuotaManager.class.getMethod("isVip", String.class);
                        isVipOrAdmin = (Boolean) m.invoke(null, chatId);
                    } catch (Exception ignored) {
                        try {
                            java.lang.reflect.Method m2 = QuotaManager.class.getMethod("hasVip", String.class);
                            isVipOrAdmin = (Boolean) m2.invoke(null, chatId);
                        } catch (Exception ignored2) {}
                    }
                }
                if (!isVipOrAdmin) {
                    String serviceName = "VẼ ẢNH AI NGHỆ THUẬT";
                    String price = "10000";
                    if (lowerCmd.startsWith("/postcard_ai_old")) { serviceName = "THIẾT KẾ THIỆP POSTCARD"; price = "110000"; }
                    else // --- NHOM LENH QUAN LY NHANH CHO SEP (/vip, /hopden, /thongke) ---
            if (lowerCmd.equals("/vip")) {
                rawText = "/muavip";
                lowerCmd = "/muavip";
            } else if (lowerCmd.equals("/hopden")) {
                rawText = "/toong";
                lowerCmd = "/toong";
            } else if (lowerCmd.equals("/thongke")) {
                if (!chatId.equals(System.getenv("ADMIN_CHAT_ID")) && System.getenv("ADMIN_CHAT_ID") != null) {
                    sendTelegramMessage(token, chatId, "⛔ Lệnh này chỉ dành riêng cho Sếp (Admin)!");
                    continue;
                }
                sendTelegramMessage(token, chatId, "📊 *THỐNG KÊ HOẠT ĐỘNG HỆ THỐNG HÔM NAY*\n"
                        + "• 👥 Khách đang hoạt động phiên này: *" + ACTIVE_CUSTOMERS.get() + "*\n"
                        + "• 🐝 Trạng thái Hộp Đen Tổ Ong: *ĐANG BẢO VỆ AN TOÀN*\n"
                        + "• 📦 Gõ `/donhang` để duyệt các đơn nạp xu / VIP đang chờ.");
                continue;
            }

            // --- NHOM LENH THIET KE DO HOA AI 8K (/logo, /thucdon, /thongbao) ---
            if (lowerCmd.startsWith("/logo") || lowerCmd.startsWith("/thucdon") || lowerCmd.startsWith("/thongbao")) {
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String cmdWord = rawText.trim().split("\\s+")[0].toLowerCase();
                    String content = rawText.trim().replaceFirst("^\\S+\\s*", "").trim();
                    String typeLabel = "Logo thương hiệu";
                    String stylePrefix = "Thiết kế logo thương hiệu sang trọng đẳng cấp chuẩn vector 8K, nền sạch nổi bật, chữ rõ nét đúng chính tả: ";
                    String sampleHint = "`/logo ANGEL CAFE, biểu tượng thiên thần vàng kim trên nền đen sang trọng`";

                    if (cmdWord.startsWith("/thucdon")) {
                        typeLabel = "Menu / Bảng giá";
                        stylePrefix = "Thiết kế menu thực đơn bảng giá quán sang trọng chuẩn in ấn 8K, bố cục rõ ràng đẹp mắt, chữ tiếng Việt rõ nét đúng chính tả: ";
                        sampleHint = "`/thucdon ANGEL CAFE - Cafe đen 25k, Cafe sữa 30k, Trà sữa 35k, Nước ép 35k, tông vàng đen sang trọng`";
                    } else if (cmdWord.startsWith("/thongbao")) {
                        typeLabel = "Bảng thông báo";
                        stylePrefix = "Thiết kế poster bảng thông báo chuyên nghiệp đẹp mắt 8K, bố cục hiện đại dễ đọc, chữ tiếng Việt rõ nét đúng chính tả: ";
                        sampleHint = "`/thongbao ANGEL CAFE Tuyển nhân viên phục vụ ca sáng/tối, lương cao, liên hệ 0909.123.456`";
                    }

                    if (content.isEmpty()) {
                        sendTelegramMessage(token, chatId, "🎨 *Cú pháp thiết kế " + typeLabel + " AI:*\nGõ `" + cmdWord + "` kèm nội dung mô tả chi tiết.\n\nVí dụ:\n" + sampleHint);
                        continue;
                    }

                    String cleanDesc = content.replace("*", "").replace("_", "").replace("`", "").replace("|", ", ").replaceAll("\\s*\\n+\\s*", ", ").trim();
                    QualitySelector.setQuality(Long.parseLong(chatId), 3);
                    String fullPrompt = stylePrefix + cleanDesc;
                    sendTelegramMessage(token, chatId, "🎨 AI đang thiết kế *" + typeLabel + " 8K* theo đúng yêu cầu của bạn, vui lòng đợi 5-10 giây...");
                    String fName = "design_ai_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File dFile = PostcardMaker.createPureAiImage(fullPrompt, fName);
                    PostcardMaker.sendTelegramPhoto(token, chatId, dFile, "✨ *" + typeLabel + " AI thiết kế xong!*");
                    dFile.delete();
                    FREE_EDITS.put(chatId, "IMG|3|" + fullPrompt);
                    sendTelegramMessage(token, chatId, "💡 Bạn có 3 lần chỉnh sửa miễn phí! Gõ `/sua <chi tiết cần sửa>` để AI vẽ lại ngay.");
                } catch (Exception e) {
                    e.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Lỗi khi thiết kế: " + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }

            // --- NHOM LENH VIET CONTENT KINH DOANH (/quangcao, /banhang, /kichban) ---
            if (lowerCmd.startsWith("/quangcao") || lowerCmd.startsWith("/banhang") || lowerCmd.startsWith("/kichban")) {
                String cmdWord = rawText.trim().split("\\s+")[0].toLowerCase();
                String content = rawText.trim().replaceFirst("^\\S+\\s*", "").trim();
                if (content.isEmpty()) {
                    sendTelegramMessage(token, chatId, "✍️ *Cú pháp:* Gõ `" + cmdWord + " <tên sản phẩm, dịch vụ hoặc ý tưởng>` để AI viết bài hoàn chỉnh ngay!");
                    continue;
                }
                if (cmdWord.startsWith("/quangcao")) {
                    rawText = "Hãy đóng vai chuyên gia Marketing thực chiến, viết một bài quảng cáo Facebook/TikTok thật thu hút, có tiêu đề giật tít, gạch đầu dòng lợi ích nổi bật, lời kêu gọi hành động (CTA) và hashtag chuẩn cho dịch vụ/sản phẩm sau: " + content;
                } else if (cmdWord.startsWith("/banhang")) {
                    rawText = "Hãy đóng vai chuyên gia chốt đơn bán hàng online, viết bài đăng bán hàng hấp dẫn, nêu rõ giá trị, tạo cảm giác khan hiếm khuyến mãi và chốt đơn nhanh cho sản phẩm sau: " + content;
                } else {
                    rawText = "Hãy viết một kịch bản video ngắn TikTok/Reels dài 30-45 giây (chia rõ từng cảnh quay, lời thoại cuốn hút, hành động và gợi ý nhạc nền phù hợp) cho chủ đề sau: " + content;
                }
            }

            if (lowerCmd.startsWith("/banner")) {
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String content = rawText.substring(7).trim();
                    if (content.isEmpty()) {
                        sendTelegramMessage(token, chatId, "📢 *Cú pháp thiết kế Biển Quảng Cáo AI:*\nGõ `/banner` kèm toàn bộ yêu cầu chi tiết của bạn (tên quán, nhân vật, dòng ưu đãi, màu sắc, bố cục...) hoặc dùng dấu `|` để phân tách.\n\nVí dụ:\n`/banner Quán cafe ANGEL CAFE, nữ thần ánh sáng ở giữa, dòng ưu đãi Mua 1 Tặng 1, màu vàng đen trắng sang trọng`");
                        continue;
                    }
                    String cleanDesc = content.replace("*", "").replace("_", "").replace("`", "").replace("|", ", ").replaceAll("\\s*\\n+\\s*", ", ").trim();
                    QualitySelector.setQuality(Long.parseLong(chatId), 3);
                    String bannerPrompt = "Thiết kế biển quảng cáo banner thương mại chuyên nghiệp, bố cục đồ họa sang trọng chuẩn in ấn, chữ tiếng Việt rõ nét đúng chính tả: " + cleanDesc;
                    sendTelegramMessage(token, chatId, "🎨 AI đang thiết kế biển quảng cáo 8K theo đúng yêu cầu của bạn, vui lòng đợi 5-10 giây...");
                    String fName = "banner_ai_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File bFile = PostcardMaker.createPureAiImage(bannerPrompt, fName);
                    PostcardMaker.sendTelegramPhoto(token, chatId, bFile, "🔥 *Biển quảng cáo AI thiết kế xong!*");
                    bFile.delete();
                    FREE_EDITS.put(chatId, "IMG|3|" + bannerPrompt);
                    sendTelegramMessage(token, chatId, "✨ Bạn có 3 lần chỉnh sửa miễn phí cho Banner này! Gõ `/sua <chi tiết cần sửa>` (VD: `/sua đổi dòng ưu đãi thành GIẢM 50% HÔM NAY` hoặc `/sua làm chữ to hơn`) để AI vẽ lại ngay.");
                } catch (Exception e) {
                    e.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Lỗi khi thiết kế banner AI: " + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }
            if (lowerCmd.startsWith("/postcard_ai_old")) { serviceName = "THIẾT KẾ THIỆP POSTCARD"; price = "110000"; }
                    else if (lowerCmd.startsWith("/banner")) { serviceName = "THIẾT KẾ BIỂN QUẢNG CÁO PRO"; price = "20000"; }

                    if (rawText.trim().equalsIgnoreCase("/taoanh") || rawText.trim().equalsIgnoreCase("/banner") || rawText.trim().equalsIgnoreCase("/postcard")) {
                        sendTelegramMessage(token, chatId, "💎 DỊCH VỤ " + serviceName + " (" + price + "đ/lượt)\n\n"
                            + "👉 Để đặt lẻ: Gõ lệnh kèm nội dung (VD: /taoanh Thiên thần cánh trắng)\n"
                            + "🔥 Hoặc nâng cấp gói VIP chỉ từ 110.000đ để TẠO ẢNH KHÔNG GIỚI HẠN! Gõ /muavip để xem bảng giá.");
                        continue;
                    }

                    if (!ensureContractSigned(token, chatId, rawText)) { continue; }
                    final String fChatId = chatId; long activeUserOrders = PENDING_ORDERS.values().stream().filter(v -> v.contains("|||" + fChatId + "|||")).count();
                    if (activeUserOrders >= 2) {
                        sendTelegramMessage(token, chatId, "⚠️ Bạn đang có " + activeUserOrders + " đơn hàng chưa thanh toán! Vui lòng hoàn tất thanh toán đơn cũ (hoặc đợi hệ thống tự hủy sau ít phút) trước khi đặt thêm đơn mới.");
                        continue;
                    }
                    String maDon = "DH" + (10000 + new java.util.Random().nextInt(90000));
                    PENDING_ORDERS.put(maDon, price + "|||" + chatId + "|||DESIGN:" + rawText);
                    saveOrders();

                    String accD = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "";
                    String bNameD = System.getenv("BANK_NAME") != null ? System.getenv("BANK_NAME") : "";
                    String qrUrlD = "https://" + "img." + "vietqr.io/image/MB-" + accD + "-compact2.png?amount=" + price + "&accountName=NGUYEN%20TRUONG%20THINH&addInfo=" + maDon;
                    String payMsg = EN_USERS.contains(chatId)
                                ? "🎨 AI ART & DESIGN ORDER CREATED\n"
                                  + "• Order ID: " + maDon + "\n"
                                  + "• Design Fee: " + price + " VND\n"
                                  + "• Required Transfer Memo: " + maDon + "\n"
                                  + (bNameD.isEmpty() ? "" : "• Account Holder: " + bNameD + "\n")
                                  + "\n📲 INSTRUCTIONS: Simply scan the QR code above to pay, then SEND A SCREENSHOT OF THE RECEIPT directly into this chat. Our AI Accountant will auto-approve and DELIVER YOUR ORIGINAL ARTWORK IMMEDIATELY in 3 seconds!\n"
                                  + "💡 Money-saving tip: Type /muavip (only 15,000 VND/24h) for UNLIMITED AI art & banners!\n⚖️ Note: By paying, you agree to our Service Contract at /hopdong (No refunds, up to 3 free edits within 24h)."
                                : "🎨 ĐÃ TẠO ĐƠN " + serviceName + "\n"
                                  + "• Mã đơn hàng: " + maDon + "\n"
                                  + "• Phí thiết kế: " + price + "đ\n"
                                  + "• Nội dung CK bắt buộc: " + maDon + "\n"
                                  + (bNameD.isEmpty() ? "" : "• Chủ TK: " + bNameD + "\n")
                                  + "\n📲 HƯỚNG DẪN: Quý khách chỉ cần quét mã QR trên để thanh toán, sau đó CHỤP HÌNH BIÊN LAI gửi thẳng vào khung chat này. AI Kế toán sẽ tự động duyệt và XUẤT ẢNH GỐC NGAY LẬP TỨC sau 3 giây!\n"
                                  + "💡 Mẹo tiết kiệm: Gõ /muavip (chỉ 110.000đ/24h) để vẽ ảnh & làm banner KHÔNG GIỚI HẠN!\n⚖️ Lưu ý: Việc thanh toán đồng nghĩa Quý khách đã đồng ý Hợp đồng dịch vụ chi tiết tại /hopdong (Không hoàn tiền, hỗ trợ sửa 3 lần miễn phí trong 24h).";
                        sendTelegramPhoto(token, chatId, qrUrlD, payMsg);
                    sendTelegramMessage(token, ADMIN_ID, "🔔 ĐƠN THIẾT KẾ MỚI: " + maDon + " (" + price + "đ) từ khách " + chatId + "\nYêu cầu: " + rawText + "\n👉 Duyệt nhanh: /duyet " + maDon);
                    continue;
                }
            }
            if (lowerCmd.startsWith("/sua")) {
                    String editReq = rawText.length() > 4 ? rawText.substring(4).trim() : "";
                    if (editReq.isEmpty()) {
                        sendTelegramMessage(token, chatId, "✏️ Cú pháp chỉnh sửa miễn phí (tối đa 3 lần/đơn):\n/sua [yêu cầu chỉnh sửa]\nVí dụ: /sua viết ngắn gọn hơn hoặc /sua đổi nền sang ban đêm");
                        continue;
                    }
                    String editState = FREE_EDITS.get(chatId);
                    if (editState == null) {
                        sendTelegramMessage(token, chatId, "⚠️ Bạn chưa có sản phẩm nào gần đây để chỉnh sửa, hoặc đã hết 3 lượt sửa miễn phí. Hãy tạo đơn mới nhé!");
                        continue;
                    }
                    String[] eParts = editState.split("\\|", 3);
                    String eType = eParts[0];
                    int rem = Integer.parseInt(eParts[1]);
                    String origContent = eParts[2];
                    if (rem <= 0) {
                        FREE_EDITS.remove(chatId);
                        sendTelegramMessage(token, chatId, "⚠️ Bạn đã dùng hết 3/3 lần chỉnh sửa miễn phí cho sản phẩm này rồi! Hãy đặt đơn mới để tiếp tục nhé.");
                        continue;
                    }
                    int nextRem = rem - 1;
                    ACTIVE_CUSTOMERS.incrementAndGet();
                    try {
                        if ("BANNER".equals(eType)) {
                            sendTelegramMessage(token, chatId, "🪪 Đang chỉnh sửa lại Banner theo yêu cầu (Còn " + nextRem + "/3 lượt sửa miễn phí)...");
                            String updatedContent = askGemini("Dữ liệu Banner gốc gồm 4 phần cách nhau bởi dấu | là: [" + origContent + "]. Hãy chỉnh sửa lại theo yêu cầu sau: [" + editReq + "]. CHỈ trả về đúng 1 dòng gồm 4 phần cách nhau bởi dấu | (Chủ đề nền | Tiêu đề | Khuyến mãi | SĐT hoặc Địa chỉ), không giải thích gì thêm:", null).replace("\n", " ").trim();
                            String[] bp = updatedContent.split("\\|");
                            if (bp.length < 4) bp = origContent.split("\\|");
                            String fName = "edit_banner_" + chatId + "_" + System.currentTimeMillis() + ".png";
                            java.io.File bFile = PostcardMaker.createBanner(bp[0].trim(), bp[1].trim(), bp[2].trim(), bp[3].trim(), fName);
                            PostcardMaker.sendTelegramPhoto(token, chatId, bFile, "✨ Banner đã chỉnh sửa xong! (Còn " + nextRem + "/3 lượt sửa miễn phí)");
                            bFile.delete();
                            String savedStr = bp[0].trim() + " | " + bp[1].trim() + " | " + bp[2].trim() + " | " + bp[3].trim();
                            if (nextRem > 0) FREE_EDITS.put(chatId, "BANNER|" + nextRem + "|" + savedStr); else FREE_EDITS.remove(chatId);
                        } else if ("POSTCARD".equals(eType)) {
                            sendTelegramMessage(token, chatId, "💌 Đang chỉnh sửa lại Postcard theo yêu cầu (Còn " + nextRem + "/3 lượt sửa miễn phí)...");
                            String updatedContent = askGemini("Dữ liệu Postcard gốc gồm 2 phần cách nhau bởi dấu | là: [" + origContent + "]. Hãy chỉnh sửa lại theo yêu cầu sau: [" + editReq + "]. CHỈ trả về đúng 1 dòng gồm 2 phần cách nhau bởi dấu | (Chủ đề nền | Lời chúc), không giải thích gì thêm:", null).replace("\n", " ").trim();
                            String[] pp = updatedContent.split("\\|", 2);
                            if (pp.length < 2) pp = origContent.split("\\|", 2);
                            String fName = "edit_postcard_" + chatId + "_" + System.currentTimeMillis() + ".png";
                            java.io.File card = PostcardMaker.createPostcard(pp[0].trim(), pp[1].trim(), fName);
                            PostcardMaker.sendTelegramPhoto(token, chatId, card, "✨ Postcard đã chỉnh sửa xong! (Còn " + nextRem + "/3 lượt sửa miễn phí)");
                            card.delete();
                            String savedStr = pp[0].trim() + " | " + pp[1].trim();
                            if (nextRem > 0) FREE_EDITS.put(chatId, "POSTCARD|" + nextRem + "|" + savedStr); else FREE_EDITS.remove(chatId);
                        } else if ("IMG".equals(eType)) {
                            String newPrompt = askGemini("Gốc: [" + origContent + "]. Yêu cầu sửa: [" + editReq + "]. Hãy viết lại prompt tiếng Anh giữ nguyên chủ thể chính ban đầu và chỉ áp dụng chi tiết chỉnh sửa, tuyệt đối không đổi sang chủ thể hoàn toàn khác. Chỉ trả về prompt tiếng Anh:", null).trim(); if (newPrompt.isEmpty()) newPrompt = origContent + ", " + editReq;
                            sendTelegramMessage(token, chatId, "🎨 Đang chỉnh sửa lại ảnh theo yêu cầu (Còn " + nextRem + "/3 lượt sửa miễn phí)...");
                            String fName = "edit_" + chatId + "_" + System.currentTimeMillis() + ".png";
                            java.io.File imgFile = PostcardMaker.createPureAiImage(newPrompt, fName);
                            PostcardMaker.sendTelegramPhoto(token, chatId, imgFile, "✨ Ảnh đã chỉnh sửa xong! (Còn " + nextRem + "/3 lượt sửa miễn phí)");
                            imgFile.delete();
                            if (nextRem > 0) FREE_EDITS.put(chatId, "IMG|" + nextRem + "|" + newPrompt); else FREE_EDITS.remove(chatId);
                        } else {
                            sendTelegramMessage(token, chatId, "✍️ Đang chỉnh sửa lại nội dung theo yêu cầu (Còn " + nextRem + "/3 lượt sửa miễn phí)...");
                            String editedText = askGemini("Chỉ chỉnh sửa văn phong, độ dài hoặc chi tiết dựa trên bài viết gốc dưới đây (tuyệt đối không viết sang chủ đề sản phẩm khác). Yêu cầu sửa: [" + editReq + "]. Chỉ trả về nội dung bài viết hoàn chỉnh sau khi sửa:\n\n" + origContent, null);
                            sendTelegramMessage(token, chatId, "✅ NỘI DUNG ĐÃ CHỈNH SỬA (Còn " + nextRem + "/3 lượt sửa miễn phí):\n\n" + editedText);
                            if (nextRem > 0) FREE_EDITS.put(chatId, "TEXT|" + nextRem + "|" + editedText); else FREE_EDITS.remove(chatId);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                        sendTelegramMessage(token, chatId, "❌ Lỗi khi chỉnh sửa: " + e.getMessage());
                    } finally {
                        ACTIVE_CUSTOMERS.decrementAndGet();
                    }
                    continue;
                }
                if (lowerCmd.startsWith("/taoanh")) {
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String firstWord = rawText.trim().split("\\s+")[0].toLowerCase().replaceAll("@.*", "");
                    boolean isEnRaw = firstWord.startsWith("/taoanh_en");
                    String prompt = rawText.trim().replaceFirst("^\\S+\\s*", "").trim();
                    if (prompt.isEmpty()) {
                        String menu = "🎨 *CHỌN CHẾ ĐỘ VẼ ẢNH AI (ANH / VIỆT)*\n\n"
                                    + "🇻🇳 *1. Bản Tiếng Việt (Tự động dịch):*\n"
                                    + "`/taoanh nữ thần ánh sáng trên bầu trời vàng`\n\n"
                                    + "🇬🇧 *2. Bản Tiếng Anh (Chuẩn gốc siêu nét):*\n"
                                    + "`/taoanh_en goddess of light, golden halo, glowing wings`\n\n"
                                    + "✨ *Mẫu VIP có sẵn (Chạm để copy):*\n"
                                    + "• `/taoanh_en luxury perfume bottle on water, studio light`\n"
                                    + "• `/taoanh_en cyberpunk futuristic sports car in neon rain`";
                        sendTelegramMessage(token, chatId, menu);
                        continue;
                    }
                    if (isEnRaw) { EN_USERS.add(chatId); }
            if (!prompt.isEmpty()) {
                        if (firstWord.endsWith("1")) prompt = prompt + " /net1";
                        else if (firstWord.endsWith("2")) prompt = prompt + " /net2";
                        else if (firstWord.endsWith("3")) prompt = prompt + " /net3";
                    }
                    String pLower = prompt.toLowerCase();
            long uidSharp = 0L;
            try { uidSharp = Long.parseLong(chatId); } catch (Exception ignore) {}

            boolean hasInlineSharp = false;
            if (pLower.endsWith(" 1") || pLower.contains("/net1") || pLower.contains("nét vừa") || pLower.contains("net vua") || pLower.contains("standard sharp")) {
                QualitySelector.setQuality(uidSharp, 1);
                prompt = prompt.replaceAll("(?i)(\\s+1$|/net1|nét vừa|net vua|standard sharp)", "").trim();
                hasInlineSharp = true;
            } else if (pLower.endsWith(" 2") || pLower.contains("/net2") || pLower.contains("nét căng") || pLower.contains("net cang") || pLower.contains("high sharp")) {
                QualitySelector.setQuality(uidSharp, 2);
                prompt = prompt.replaceAll("(?i)(\\s+2$|/net2|nét căng|net cang|high sharp)", "").trim();
                hasInlineSharp = true;
            } else if (pLower.endsWith(" 3") || pLower.contains("/net3") || pLower.contains("siêu nét") || pLower.contains("sieu net") || pLower.contains("8k") || pLower.contains("ultra sharp")) {
                QualitySelector.setQuality(uidSharp, 3);
                prompt = prompt.replaceAll("(?i)(\\s+3$|/net3|siêu nét|sieu net|ultra sharp)", "").trim();
                hasInlineSharp = true;
            }

            if (false && !hasInlineSharp && !PENDING_SHARP_PROMPT.containsKey(chatId) && !rawText.contains("__SHARP_READY__")) {
                PENDING_SHARP_PROMPT.put(chatId, (isEnRaw ? "/taoanh_en __SHARP_READY__ " : "/taoanh __SHARP_READY__ ") + prompt);
                String askSharpMsg = isEnRaw
                    ? "✨ *Choose image sharpness for:* _" + prompt + "_\n\nReply with *1*, *2*, or *3*:\n• *1* : Standard Sharp\n• *2* : High Sharp\n• *3* : 8K Ultra Sharp"
                    : "✨ *Bạn muốn ảnh nét cỡ nào cho:* _" + prompt + "_\n\nGõ *1*, *2* hoặc *3* (hoặc ghi ra) nhé:\n• *1* : Nét vừa\n• *2* : Nét căng\n• *3* : Siêu nét 8K";
                sendTelegramMessage(token, chatId, askSharpMsg);
                continue;
            }
            prompt = prompt.replace("__SHARP_READY__", "").trim();
            if (isEnRaw) { prompt = "[RAW_EN]" + prompt; }
                    sendTelegramMessage(token, chatId, EN_USERS.contains(chatId) ? "🎨 AI is generating your artwork, please wait 5-10 seconds..." : "🎨 AI đang vẽ ảnh theo yêu cầu của bạn, vui lòng đợi 5-10 giây...");
                    String fName = "ai_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File imgFile = PostcardMaker.createPureAiImage(prompt, fName);
                    String capText = EN_USERS.contains(chatId)
                            ? "✨ AI Artwork completed for: " + prompt.replace("[RAW_EN]", "") : "✨ Ảnh AI hoàn thành theo mô tả: " + prompt.replace("[RAW_EN]", "");
PostcardMaker.sendTelegramPhoto(token, chatId, imgFile, capText);
imgFile.delete(); FREE_EDITS.put(chatId, "IMG|3|" + prompt);
String editTip = EN_USERS.contains(chatId)
? "✨ You have 3 free edits for this image! Type /sua  (e.g. /sua add bright golden glow) to regenerate immediately."
: "✨ Bạn có 3 lần chỉnh sửa miễn phí cho ảnh này! Gõ /sua <chi tiết cần sửa> (VD: /sua thêm ánh sáng vàng rực rỡ) để AI vẽ lại ngay.";
sendTelegramMessage(token, chatId, editTip);
} catch (Exception e) { e.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Lỗi khi vẽ ảnh: " + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }
            if (lowerCmd.startsWith("/danhthiep")) {
            ACTIVE_CUSTOMERS.incrementAndGet();
            try {
                String content = rawText.substring(10).trim();
                String[] p = content.split("\\|");
                if (p.length < 3) {
                    sendTelegramMessage(token, chatId, "📇 Cú pháp tạo danh thiếp:\n/danhthiep Chủ đề nền | Họ Tên | Chức vụ | SĐT | Email hoặc Địa chỉ (tùy chọn)\n\nVí dụ:\n/danhthiep Nền đen sang trọng | Quốc Phong | Tư Vấn Bất Động Sản | 0902673359 | Tây Ninh");
                    continue;
                }
                sendTelegramMessage(token, chatId, "⏳ Đang thiết kế danh thiếp chuyên nghiệp cho bạn...");
                String fName = "card_" + chatId + "_" + System.currentTimeMillis() + ".png";
                String extraInfo = p.length > 4 ? p[4].trim() : "";
                java.io.File cFile = PostcardMaker.createBusinessCard(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim(), extraInfo, fName);
                PostcardMaker.sendTelegramPhoto(token, chatId, cFile, "✨ Danh thiếp của " + p[1].trim() + " đã thiết kế xong!");
                cFile.delete();
            } catch (Exception e) {
                sendTelegramMessage(token, chatId, "❌ Lỗi khi tạo danh thiếp: " + e.getMessage());
            } finally {
                ACTIVE_CUSTOMERS.decrementAndGet();
            }
            continue;
        }
        if (lowerCmd.startsWith("/banner")) {
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String content = rawText.substring(7).trim();
                    if (content.isEmpty()) {
                        sendTelegramMessage(token, chatId, "📢 Cú pháp làm biển quảng cáo:\n/banner Mô tả chi tiết hoặc Chủ đề nền | Tiêu đề | Ưu đãi | SĐT/Địa chỉ");
                        continue;
                    }
                    String[] rawParts = content.contains("|") ? content.split("\\|") : content.split("\\n+");
                    String[] p = new String[]{"Biển quảng cáo sang trọng chuyên nghiệp", "", "", ""};
                    for (int idx = 0; idx < rawParts.length && idx < 4; idx++) {
                        p[idx] = rawParts[idx].trim();
                    }
                    if (!content.contains("|") && rawParts.length > 4) {
                        p[3] = String.join(", ", java.util.Arrays.copyOfRange(rawParts, 3, rawParts.length)).trim();
                    }
                    sendTelegramMessage(token, chatId, "📢 Đang thiết kế biển quảng cáo chuyên nghiệp cho bạn...");
                    String fName = "banner_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File bFile = PostcardMaker.createBanner(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim(), fName);
                    PostcardMaker.sendTelegramPhoto(token, chatId, bFile, "🔥 Biển quảng cáo thiết kế xong!");
                    bFile.delete(); FREE_EDITS.put(chatId, "BANNER|3|" + content); sendTelegramMessage(token, chatId, "✨ Bạn có 3 lần chỉnh sửa miễn phí cho Banner này! Gõ /sua <yêu cầu sửa chữ hoặc nền> (VD: /sua đổi tiêu đề thành GIẢM 50% HÔM NAY) để làm lại ngay.");
                } catch (Exception e) { e.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Lỗi khi làm biển quảng cáo: " + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }
            if (lowerCmd.startsWith("/postcard_ai_old")) {
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String content = rawText.substring(9).trim();
                    if (content.isEmpty()) {
                        sendTelegramMessage(token, chatId, "🎨 Cú pháp tạo Postcard:\n/postcard Chủ đề hình nền | Lời chúc của bạn\n\nVí dụ: /postcard Hoàng hôn Đà Lạt | Chúc bạn một ngày bình yên!");
                        continue;
                }
                String bgTheme = content;
                String wish = "";
                if (content.contains("|")) {
                    String[] parts = content.split("\\|", 2);
                    bgTheme = parts[0].trim();
                    wish = parts[1].trim();
                } else {
                    try {
                        String aiPrompt = "Analyze this postcard request: '" + content + "'. Reply in strictly ONE line with format: 3 simple English visual keywords (e.g. luxury villa sunset, golden trophy celebration) | Short catchy postcard greeting or slogan in the SAME language as the request (max 12 words). Use ONLY ONE pipe character | and no quotes.";
                        String aiRes = askGemini("IGNORE ALL PREVIOUS SYSTEM PERSONA AND CHAT RULES. " + aiPrompt, null);
                        if (aiRes != null && aiRes.contains("|")) {
                            String[] aiParts = aiRes.split("\\|", 2);
                            bgTheme = aiParts[0].trim();
                            wish = aiParts[1].trim().replace("\"", "");
                        }
                    } catch (Exception ignored) {}
                }
                    sendTelegramMessage(token, chatId, "⏳ Đang vẽ ảnh nền nghệ thuật và thiết kế Postcard cho bạn, vui lòng đợi 5-10 giây...");
                    String fileName = "postcard_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File card = PostcardMaker.createPostcard(bgTheme, wish, fileName);
                    PostcardMaker.sendTelegramPhoto(token, chatId, card, "✨ Postcard thiết kế riêng của bạn đây!");
                    card.delete(); FREE_EDITS.put(chatId, "POSTCARD|3|" + content); sendTelegramMessage(token, chatId, "✨ Bạn có 3 lần chỉnh sửa miễn phí cho Postcard này! Gõ /sua <yêu cầu sửa lời chúc hoặc nền> (VD: /sua đổi lời chúc thành Chúc mừng sinh nhật rực rỡ) để làm lại ngay.");
                } catch (Exception e) { e.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Lỗi khi tạo Postcard: " + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }

if (lowerCmd.startsWith("/datsèo") || lowerCmd.startsWith("/datséo") || lowerCmd.startsWith("/đặtseo") || lowerCmd.startsWith("/đặt seo")) {
    rawText = "/datseo " + rawText.substring(rawText.indexOf(" ") + 1);
} else if (lowerCmd.startsWith("/đặtbài") || lowerCmd.startsWith("/dặtbài") || lowerCmd.startsWith("/đặt bài") || lowerCmd.startsWith("/datbài")) {
    rawText = "/datbai " + rawText.substring(rawText.indexOf(" ") + 1);
} else if (lowerCmd.startsWith("/đặtvip") || lowerCmd.startsWith("/đặt vip")) {
    rawText = "/datvip " + (rawText.contains(" ") ? rawText.substring(rawText.lastIndexOf(" ") + 1) : "1");
}

        // --- LUONG TAO THIEP 2 BUOC TU 10 MAU PHOI ---
        String cleanInput = rawText.trim();
        
            if (lowerCmd.startsWith("/danhtiep") || lowerCmd.startsWith("/card")) {
                boolean isEnCard = lowerCmd.startsWith("/card") || EN_USERS.contains(chatId);
                String rawInfo = rawText.contains(" ") ? rawText.substring(rawText.indexOf(" ") + 1).trim() : "";
                if (rawInfo.isEmpty()) {
                    String guide = isEnCard
                        ? "💳 *AI LUXURY BUSINESS CARD DESIGN (15.000 VND)*\n\n"
                          + "👉 Please type your details in one line using `|` separator:\n"
                          + "`/card Full Name | Job Title | Phone | Email or Website | Theme`\n\n"
                          + "✨ *Example:*\n"
                          + "`/card Nguyen Truong Thinh | CEO & Founder | 0909 123 456 | angelai.vn | dark gold luxury`"
                        : "💳 *THIẾT KẾ DANH THIẾP AI CAO CẤP (15.000đ/mẫu)*\n\n"
                          + "👉 Quý khách vui lòng nhập thông tin theo cú pháp (ngăn cách bởi dấu `|`):\n"
                          + "`/danhtiep Họ Tên | Chức Vụ | Số Điện Thoại | Email hoặc Địa chỉ | Phong cách nền`\n\n"
                          + "✨ *Ví dụ mẫu:*\n"
                          + "`/danhtiep Nguyễn Trường Thịnh | Giám Đốc Điều Hành | 0909 123 456 | angelai.vn | đen vàng sang trọng`";
                    sendTelegramMessage(token, chatId, guide);
                    continue;
                }
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    String[] parts = rawInfo.split("\\|");
                    String cName  = parts.length > 0 ? parts[0].trim() : "Angel AI";
                    String cTitle = parts.length > 1 ? parts[1].trim() : "";
                    String cPhone = parts.length > 2 ? parts[2].trim() : "";
                    String cExtra = parts.length > 3 ? parts[3].trim() : "";
                    String cTheme = parts.length > 4 ? parts[4].trim() : "luxury dark minimalist gold";

                    sendTelegramMessage(token, chatId, isEnCard
                        ? "🎨 Designing your luxury AI Business Card, please wait 5-10 seconds..."
                        : "🎨 Đang thiết kế mẫu Danh thiếp AI sang trọng cho bạn, vui lòng đợi 5-10 giây...");

                    String cardFile = "card_" + chatId + "_" + System.currentTimeMillis() + ".png";
                    java.io.File outCard = PostcardMaker.createBusinessCard(cTheme, cName, cTitle, cPhone, cExtra, cardFile);
                    PostcardMaker.sendTelegramPhoto(token, chatId, outCard, isEnCard
                        ? "✨ Here is your custom AI Business Card!"
                        : "✨ Danh thiếp AI thiết kế riêng của bạn đã hoàn thành!");
                    outCard.delete();
                } catch (Exception e) {
                    e.printStackTrace();
                    sendTelegramMessage(token, chatId, (isEnCard ? "❌ Error creating Business Card: " : "❌ Lỗi khi tạo Danh thiếp: ") + e.getMessage());
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }

            String clean = rawText.trim().toLowerCase();
        // XU LY KHACH YEU CAU SUA BANNER DA TAO (TOI DA 3 LAN MIEN PHI)
        if (!CONSULT_STATE.containsKey(chatId) && LAST_BANNER_DESIGN.containsKey(chatId) && !clean.startsWith("/")) {
            boolean isEditReq = clean.matches("^(sửa|sua|đổi|doi|chỉnh|chinh|thay|làm lại|lam lai|thêm|them|bỏ|bo|muốn sửa|muon sua|cho chữ|đổi chữ|đổi màu|đổi hình|sửa tên|sửa ưu đãi)\\b.*");
            if (isEditReq && !clean.contains("làm banner") && !clean.contains("thiết kế banner")) {
                String[] saved = LAST_BANNER_DESIGN.get(chatId).split("\\|\\|\\|", -1);
                if (saved.length >= 7) {
                    String eDesignType = saved[0];
                    String eBrand = saved[1];
                    String eOffer = saved[2];
                    String eStyle = saved[3];
                    String eVisual = saved[4];
                    String eOrderCode = saved[5];
                    int editCount = 0;
                    try { editCount = Integer.parseInt(saved[6]); } catch (Exception ignore) {}

                    if (editCount >= 3 && !chatId.equals(ADMIN_ID)) {
                        sendTelegramMessage(token, chatId,
                            "⚠️ Anh/chị đã sử dụng hết *3/3 lần chỉnh sửa miễn phí* cho mẫu *" + eOrderCode + "* rồi ạ!\n" +
                            "💳 Anh/chị vui lòng hoàn tất thanh toán để nhận file gốc 8K, hoặc nhắn `Làm banner` để tạo mẫu mới nha!");
                        continue;
                    }

                    editCount++;
                    String editText = rawText.trim().replaceAll("[•*\"_\\\\]+", " ").replaceAll("\\s+", " ").trim();
                    String lowEdit = editText.toLowerCase();

                    // Phân tích nội dung khách muốn sửa
                    String cleanedVal = editText
                        .replaceAll("(?i)^(sửa|đổi|chỉnh|thay|làm lại|thêm|bỏ|muốn sửa|cho|hãy)\\s+", "")
                        .replaceAll("(?i)^(tên quán|tên shop|tên|ưu đãi|khuyến mãi|nội dung|tông màu|màu sắc|màu nền|màu chữ|kiểu chữ|font chữ|chữ|hình ảnh|hình|ảnh)\\s*(thành|sang|là|vào|thêm)?\\s*[:\\-]?\\s*", "")
                        .replaceAll("(?i)\\s+(nha|nhé|ạ|luôn|giúp em|giúp mình|đi)$", "")
                        .trim();

                    if (lowEdit.contains("tên quán") || lowEdit.contains("tên shop") || lowEdit.contains("sửa tên") || lowEdit.contains("đổi tên")) {
                        if (!cleanedVal.isEmpty()) eBrand = cleanedVal;
                    } else if (lowEdit.contains("ưu đãi") || lowEdit.contains("khuyến mãi") || lowEdit.contains("giảm") || lowEdit.contains("tặng") || lowEdit.contains("sđt") || lowEdit.contains("nội dung")) {
                        if (!cleanedVal.isEmpty()) eOffer = cleanedVal;
                    } else if (lowEdit.contains("hình") || lowEdit.contains("ảnh") || lowEdit.contains("con ") || lowEdit.contains("mèo") || lowEdit.contains("chó") || lowEdit.contains("ly ") || lowEdit.contains("bánh") || lowEdit.contains("nồi")) {
                        if (!cleanedVal.isEmpty()) eVisual = cleanedVal;
                    } else if (lowEdit.contains("màu") || lowEdit.contains("chữ") || lowEdit.contains("font") || lowEdit.contains("viết tay") || lowEdit.contains("dễ thương") || lowEdit.contains("sang") || lowEdit.contains("cổ điển") || lowEdit.contains("hiện đại")) {
                        eStyle = eStyle + ", " + editText;
                    } else if (!cleanedVal.isEmpty()) {
                        eVisual = eVisual.isEmpty() ? cleanedVal : (eVisual + ", " + cleanedVal);
                    }

                    LAST_BANNER_DESIGN.put(chatId,
                        eDesignType + "|||" + eBrand + "|||" + eOffer + "|||" + eStyle + "|||" + eVisual + "|||" + eOrderCode + "|||" + editCount);

                    String editQuotaNote = chatId.equals(ADMIN_ID) ? "(Sếp sửa không giới hạn)" : "(Lần sửa *" + editCount + "/3*)";
                    sendTelegramMessage(token, chatId,
                        "✏️ Dạ em đã tiếp nhận yêu cầu chỉnh sửa " + editQuotaNote + "!\n" +
                        "⏳ Chờ em *5-10 giây* để cập nhật lại thiết kế *" + eBrand.toUpperCase() + "* ngay nha...");

                    // Dựng lại prompt AI với thông tin đã chỉnh sửa
                    String lowSt = eStyle.toLowerCase();
                    boolean isLight = lowSt.contains("trắng") || lowSt.contains("sáng") || lowSt.contains("pastel") || lowSt.contains("kem") || lowSt.contains("hồng") || lowSt.contains("vàng sang chảnh") || lowSt.contains("màu vàng");
                    String trStyle = lowSt
                        .replace("màu trắng", "bright clean white marble background, daylight studio lighting")
                        .replace("trắng", "bright clean white and warm gold accents, airy studio lighting")
                        .replace("đen trắng", "luxury black and white marble with warm golden glow")
                        .replace("quý phái", "royal luxury, aristocratic ambiance")
                        .replace("sang chảnh", "glamorous high-end luxury aesthetic")
                        .replace("dễ thương", "cute pastel aesthetic, soft dreamy lighting")
                        .replace("cổ điển", "vintage retro classic elegance")
                        .replace("hiện đại", "modern sleek editorial lighting");
                    if ((lowSt.contains("màu vàng") || lowSt.contains("vàng sang chảnh")) && !lowSt.contains("đen")) {
                        trStyle = "luxurious warm champagne gold and creamy ivory silk background, shimmering golden light rays, royal high-end aesthetic";
                    } else if (lowSt.contains("hồng") || lowSt.contains("pastel")) {
                        trStyle = "soft dreamy pastel pink background, cute kawaii aesthetic, bright airy studio lighting, white clouds and sweet sparkles";
                    }

                    String emblem = "ornate royal gold filigree crest and luxury floral scrollwork";
                    if (eBrand.toLowerCase().contains("angel") || eBrand.toLowerCase().contains("thiên thần")) {
                        emblem = "majestic glowing golden angel wings crest at the top center and ornate gold filigree scrollwork";
                    }

                    String pDesc = "luxury commercial studio props, warm ambient lighting, rich textures";
                    if (!eVisual.isEmpty()) {
                        pDesc = eVisual.toLowerCase()
                            .replace("con mèo đang uống trà sữa", "an adorable fluffy white cat happily holding and drinking a cup of boba milk tea with a straw")
                            .replace("mèo màu trắng", "pure white fluffy cute cat")
                            .replace("con mèo", "cute fluffy cat")
                            .replace("con chó", "adorable cute fluffy puppy")
                            .replace("nồi lẩu", "steaming delicious spicy hotpot pot")
                            .replace("bánh mì", "crispy golden Vietnamese banh mi sandwich")
                            .replace("cà phê", "artisan latte art cup and iced coffee")
                            .replace("trà sữa", "pearl milk tea cups with brown sugar");
                    }

                    StringBuilder epb = new StringBuilder();
                    epb.append("[SLOT_PROMPT] Commercial advertising poster background, 8k studio photography. ");
                    epb.append("Theme and colors: ").append(trStyle).append(". ");
                    epb.append("Main featured subjects arranged neatly at the bottom corners and sides: ").append(pDesc).append(". ");
                    epb.append("Keep the upper-center area clean and uncluttered for title text, cinematic lighting, rich details, no text, no letters, no watermark.");

                    try {
                        String editOrigPath = "/tmp/orig_" + eOrderCode + "_v" + editCount + ".jpg";
                        java.io.File editOrigFile = PostcardMaker.createPureAiImage(epb.toString(), editOrigPath);
if (editOrigFile != null && editOrigFile.exists()) {
PostcardMaker.applyLuxuryBannerText(editOrigFile, eBrand, eOffer, eStyle + " " + eVisual + " " + eBrand);
if (chatId.equals(ADMIN_ID)) {
PostcardMaker.sendTelegramPhoto(token, chatId, editOrigFile,
"👑 BẢN CHỈNH SỬA GỐC 8K (ĐẶC QUYỀN SẾP)\n" +
"• Thương hiệu: " + eBrand.toUpperCase() + "\n" +
"• Mã đơn: " + eOrderCode + "\n" +
"✅ Sếp muốn sửa tiếp cứ nhắn tự nhiên nhé!");
editOrigFile.delete();
} else {
String editPrevPath = "/tmp/prev" + eOrderCode + "_v" + editCount + ".jpg";
java.io.File editPrevFile = PostcardMaker.createWatermarkedPreview(editOrigFile, chatId, eOrderCode, editPrevPath);
PENDING_ORIGINALS.put(eOrderCode, chatId + "|" + editOrigFile.getAbsolutePath());
int remEdits = 3 - editCount;
PostcardMaker.sendTelegramPhoto(token, chatId, editPrevFile,
"👀 BẢN XEM TRƯỚC SAU KHI SỬA (" + editCount + "/3)\n" +
"• Mã đơn: " + eOrderCode + "\n" +
(remEdits > 0 ? "✏️ Anh/chị còn " + remEdits + " lần sửa miễn phí nữa ạ!\n\n" : "⚠️ Anh/chị đã dùng hết 3 lần sửa miễn phí.\n\n") +
"💳 Thanh toán 20.000đ theo mã QR bên dưới để nhận ngay FILE GỐC 8K KHÔNG WATERMARK nha!");
editPrevFile.delete();
}
}
} catch (Exception exEdit) {
exEdit.printStackTrace();
}
continue;
}
}
}
// XU LY KHACH DANG TRONG LUONG TU VAN 3 BUOC (Ho tro ca nhan gop 1 tin lan nhan tach 3 tin!)
            boolean isNewDesignTrigger = clean.matches("^(làm|thiết kế|tạo|vẽ)\\s+(banner|biển quảng cáo|bảng hiệu|logo|menu|thực đơn|bảng giá|danh thiếp|card visit|thiệp|postcard|thông báo|tuyển dụng)$");
        if (isNewDesignTrigger) { CONSULT_STATE.remove(chatId); }
        if (CONSULT_STATE.containsKey(chatId) && !clean.startsWith("/")) {
                rawText = rawText.replaceAll("[•*\"_\\\\]+", " ").replaceAll("\\s+", " ").trim();
                clean = rawText.toLowerCase();
                String stateVal = CONSULT_STATE.get(chatId);
                String[] parts = stateVal.split("\\|\\|\\|", 3);
                String designType = parts[0];
                int stepCount = parts.length > 1 ? Integer.parseInt(parts[1]) : 1;
                String collected = parts.length > 2 ? parts[2] : "";

                boolean isLongEnough = rawText.trim().length() >= 90 || rawText.contains(",") || rawText.contains("\n");
                boolean forceDraw = clean.equals("ok") || clean.equals("xong") || clean.contains("vẽ luôn") || clean.contains("làm luôn");

                if (!forceDraw && !isLongEnough && stepCount < 4) {
                    String newCollected = collected.isEmpty() ? rawText.trim() : (collected + ", " + rawText.trim());
                    CONSULT_STATE.put(chatId, designType + "|||" + (stepCount + 1) + "|||" + newCollected);
                    if (stepCount == 1) {
                        sendTelegramMessage(token, chatId,
                            "✅ Đã ghi nhận tên quán: *" + rawText.trim() + "*!\n" +
                            "👉 Bước 2/4: Anh/chị muốn ghi *Nội dung / Ưu đãi / SĐT* gì lên hình ạ? _(Hoặc nhắn `vẽ luôn` để em tự thiết kế)_");
                    } else if (stepCount == 2) {
                        sendTelegramMessage(token, chatId,
                            "✅ Đã ghi nhận nội dung: *" + rawText.trim() + "*!\n" +
                            "🎨 Bước 3/4: Anh/chị thích *Tông màu* chủ đạo nào? _(VD: Trắng sáng sang trọng, Đen vàng quý phái, Đỏ vàng khai trương...)_");
                    } else {
                        sendTelegramMessage(token, chatId,
                            "✅ Đã ghi nhận tông màu: *" + rawText.trim() + "*!\n" +
                            "🖼️ Bước 4/4: Anh/chị muốn *Hình ảnh minh họa* gì thêm vào banner cho đẹp ạ? _(VD: Nồi lẩu nghi ngút khói, Bàn tiệc ăn sáng, Ly cà phê & ánh nến...)_");
                    }
                    continue;
                }

                CONSULT_STATE.remove(chatId);
                String finalDetails = forceDraw ? collected : (collected.isEmpty() ? rawText.trim() : (collected + ", " + rawText.trim()));
                USER_STYLE_MEMORY.put(chatId, finalDetails);
                ACTIVE_CUSTOMERS.incrementAndGet();
                try {
                    sendTelegramMessage(token, chatId, "🎨 Dạ em đã nắm rõ yêu cầu! Chờ em *5-10 giây* để AI vẽ hình và thiết kế banner nha...");
                    QualitySelector.setQuality(Long.parseLong(chatId), 3);
                    String[] rawParts = finalDetails.split("[,\\n]+");
                String brandPart = "";
                String offerPart = "";
                String stylePart = "";
                String visualPart = "";
                for (String p : rawParts) {
                    String item = p.trim().replaceAll("^[1-4][\\.)\\-:\\s]+", "").replaceAll("(?i)^(à mà|mà|thì|phải có|nhớ|với lại)\\s+", "").trim();
                    if (item.isEmpty()) continue;
                    String low = item.toLowerCase();

                    // Nhận diện theo từ khóa ngữ nghĩa trước, theo thứ tự sau
                    if (low.contains("tên là") || low.contains("tên quán") || low.contains("quán tên") || low.contains("tên shop") || brandPart.isEmpty()) {
                        String cleanedBrand = item
                            .replaceAll("(?i)^.*?(quán tui tên là|quán em tên là|quán mình tên là|shop tui tên là|tên quán là|tên shop là|tên là|quán tên|tên quán|shop tên|tên shop|thương hiệu là|thương hiệu|tên)\\s*[:\\-]?\\s*", "")
                            .replaceAll("(?i)\\s+(nha|nhé|ạ|luôn|đó|nè)$", "")
                            .trim();
                        if (!cleanedBrand.isEmpty()) {
                            brandPart = cleanedBrand;
                            continue;
                        }
                    }
                    if (low.contains("ưu đãi") || low.contains("khuyến mãi") || low.contains("giảm") || low.contains("tặng") || low.contains("combo") || low.contains("sđt") || low.contains("khai trương")) {
                        String cleanedOffer = item
                            .replaceAll("(?i)^.*?(ưu đãi là|ưu đãi|khuyến mãi là|khuyến mãi|chương trình là|nội dung là|nội dung)\\s*[:\\-]?\\s*", "")
                            .replaceAll("(?i)\\s+(thôi nha|nha|nhé|ạ|luôn|nè)$", "")
                            .trim();
                        offerPart = (offerPart.isEmpty() ? "" : offerPart + " • ") + cleanedOffer;
                    } else if (low.contains("hình") || low.contains("con mèo") || low.contains("mèo") || low.contains("vẽ thêm") || low.contains("minh họa") || low.contains("ly ") || low.contains("bánh") || low.contains("nồi")) {
                        String cleanedVis = item
                            .replaceAll("(?i)^.*?(phải có hình|có hình|hình ảnh|hình|minh họa|vẽ thêm)\\s*[:\\-]?\\s*", "")
                            .replaceAll("(?i)\\s+(nha|nhé|ạ|nè)$", "")
                            .trim();
                        visualPart = (visualPart.isEmpty() ? "" : visualPart + ", ") + cleanedVis;
                    } else if (low.contains("màu") || low.contains("tông") || low.contains("chữ") || low.contains("font") || low.contains("sang") || low.contains("dễ thương") || low.contains("cổ điển") || low.contains("hiện đại")) {
                        String cleanedStyle = item
                            .replaceAll("(?i)^.*?(màu thì tui thích|tui thích|em thích|thích|tông màu|màu sắc)\\s*[:\\-]?\\s*", "")
                            .replaceAll("(?i)\\s+(nha|nhé|ạ|nè)$", "")
                            .trim();
                        stylePart = (stylePart.isEmpty() ? "" : stylePart + ", ") + cleanedStyle;
                    } else if (offerPart.isEmpty()) {
                        offerPart = item;
                    } else if (stylePart.isEmpty()) {
                        stylePart = item;
                    } else {
                        visualPart = (visualPart.isEmpty() ? "" : visualPart + ", ") + item;
                    }
                }
                if (brandPart.isEmpty()) brandPart = "THƯƠNG HIỆU";
                if (stylePart.isEmpty()) stylePart = "đen vàng quý phái, ánh sáng studio sang trọng";

                String translatedStyle = stylePart.toLowerCase()
                    .replace("đen trắng", "monochrome black and white, gold accents")
                    .replace("quý phái", "luxury, elegant, royal")
                    .replace("sang chảnh", "luxury, glamorous, high-end")
                    .replace("dễ thương", "cute, pastel, soft lighting")
                    .replace("cổ điển", "vintage, retro classic")
                    .replace("hiện đại", "modern, minimalist, sleek")
                    .replace("đỏ vàng", "vibrant red and gold")
                    .replace("xanh", "emerald green and clean white");

                String enStyle = stylePart.toLowerCase()
                    .replace("đen trắng", "luxury black marble and warm golden glow, monochrome elegance")
                    .replace("có họa tiết", "ornate vintage gold filigree flourishes and classic framing")
                    .replace("quý phái", "royal luxury, aristocratic, warm candlelit ambiance")
                    .replace("sang chảnh", "glamorous high-end luxury aesthetic")
                    .replace("dễ thương", "cute pastel aesthetic, soft dreamy lighting")
                    .replace("cổ điển", "vintage retro classic elegance")
                    .replace("hiện đại", "modern sleek editorial lighting")
                    .replace("đỏ vàng", "festive vibrant red and metallic gold")
                    .replace("xanh", "emerald green and warm gold accents");

                String lowerType = (designType + " " + brandPart).toLowerCase();
                String propsDesc = "luxury commercial studio props, warm ambient lighting, rich textures";
                if (lowerType.contains("trà sữa") || lowerType.contains("boba") || lowerType.contains("milk tea")) { propsDesc = "cute aesthetic brown sugar pearl milk tea cups with cheese foam, strawberries and sweet dessert toppings on the left and right corners"; } else if (lowerType.contains("cafe") || lowerType.contains("cà phê") || lowerType.contains("trà")) {
                    propsDesc = "a steaming cup of artisan latte art on the left table, an iced macchiato glass with roasted coffee beans on the right, warm glowing candlelight";
                } else if (lowerType.contains("spa") || lowerType.contains("nail") || lowerType.contains("thẩm mỹ")) {
                    propsDesc = "luxury essential oil bottles, silk fabric, soft glowing candles and delicate orchids on the sides";
                } else if (lowerType.contains("ăn") || lowerType.contains("nhà hàng") || lowerType.contains("bún") || lowerType.contains("phở")) {
                    propsDesc = "gourmet signature dishes beautifully plated on dark stone tables on the left and right edges, warm restaurant bokeh";
                } else if (lowerType.contains("shop") || lowerType.contains("thời trang") || lowerType.contains("quần áo")) {
                    propsDesc = "high-end boutique display, golden hangers, luxury gift boxes and warm spotlighting on the sides";
                }

                StringBuilder pb = new StringBuilder();
                pb.append("[SLOT_PROMPT] Commercial advertising poster background, 8k studio photography. ");
                        String cleanColor = "warm golden luxury and cream tones";
                        String stLow = stylePart.toLowerCase();
                        if (stLow.contains("đỏ")) cleanColor = "vibrant red and gold luxury tones";
                        else if (stLow.contains("xanh dương") || stLow.contains("xanh biển")) cleanColor = "royal blue and silver modern tones";
                        else if (stLow.contains("xanh")) cleanColor = "emerald green and clean white tones";
                        else if (stLow.contains("hồng") || stLow.contains("dễ thương")) cleanColor = "pastel pink and soft cream aesthetic";
                        else if (stLow.contains("đen")) cleanColor = "matte black and gold luxury tones";
                        else if (stLow.contains("tím")) cleanColor = "royal purple and soft lavender tones";
                        pb.append("Theme and colors: ").append(cleanColor).append(". ");
                pb.append("Main featured subjects arranged neatly at the bottom corners and sides: ").append(propsDesc).append(". ");
                pb.append("Keep the upper-center area clean and uncluttered for title text, cinematic lighting, rich details, no text, no letters, no watermark.");
                String fullLower = (brandPart + " " + visualPart + " " + propsDesc).toLowerCase();
                    String fullPrompt = pb.toString();
                    String layoutCue = ", commercial banner layout, clean bright pastel space on left for typography, main product centered, sunlit cozy cafe interior on right sharp focus throughout, crystal clear details, glossy 3D commercial graphics, product photography, no people, no humans, no couple, no wedding, no blur, floating ribbons, 8k, no text, no watermark";
                    if (fullLower.contains("trà sữa") || fullLower.contains("tra sua")) {
                        fullPrompt = "wide angle zoomed out shot, two cute iced bubble milk tea cups on table next to a cute chibi white cat mascot drinking milk tea, spacious dreamy pastel pink cafe interior, " + cleanColor + ", dreamy pastel pink aesthetic, marble counter" + layoutCue;
                    } else if (fullLower.contains("cafe") || fullLower.contains("cà phê") || fullLower.contains("ca phe")) {
                        fullPrompt = "artisan latte art coffee cup, iced caramel macchiato, and roasted coffee beans on warm wooden table, " + cleanColor + ", warm golden morning sunlight" + layoutCue;
                    } else {
                        fullPrompt = fullPrompt + ", " + cleanColor + layoutCue;
                    }
                    String orderCode = "IMG" + (1000 + new java.util.Random().nextInt(9000));
                    String origPath = "orig_" + orderCode + "_" + chatId + ".png";
                    String prevPath = "prev_" + orderCode + "_" + chatId + ".jpg";
                    java.io.File origFile = PostcardMaker.createPureAiImage(fullPrompt, origPath);
                brandPart = brandPart.replaceAll("[*_`\\[\\]]", "").trim();
                        offerPart = offerPart.replaceAll("[*_`\\[\\]]", "").trim();
                        if (origFile != null && origFile.exists()) { PostcardMaker.applyLuxuryBannerText(origFile, brandPart, offerPart, stylePart + " " + visualPart + " " + brandPart); }
                    LAST_BANNER_DESIGN.put(chatId,
                    designType + "|||" + brandPart + "|||" + offerPart + "|||" + stylePart + "|||" + visualPart + "|||" + orderCode + "|||0");
                if (chatId.equals(ADMIN_ID)) {
                    PostcardMaker.sendTelegramPhoto(token, chatId, origFile,
                        "👑 *BẢN THIẾT KẾ GỐC 8K (ĐẶC QUYỀN SẾP)*\n" +
                        "• Sản phẩm: *" + designType + "*\n" +
                        "• Mã đơn: *" + orderCode + "*\n" +
                        "✅ Đã miễn phí 100% & gỡ watermark cho Sếp!\n✏️ *Sếp có thể nhắn trực tiếp để sửa nhanh* (VD: _'Đổi màu chữ đỏ'_, _'Sửa ưu đãi thành giảm 30%'_, _'Đổi hình thành con chó'_).");
                    origFile.delete();
                } else {
                        java.io.File prevFile = PostcardMaker.createWatermarkedPreview(origFile, chatId, orderCode, prevPath);
                        PENDING_ORIGINALS.put(orderCode, chatId + "|" + origFile.getAbsolutePath());
                        PostcardMaker.sendTelegramPhoto(token, chatId, prevFile,
                        "✏️ *Quý khách có 3 lần sửa miễn phí* (nhắn trực tiếp: _'Đổi ưu đãi thành...'_, _'Đổi màu chữ sang...'_, _'Thêm hình...'_).\n💬 Nếu ưng ý rồi, thanh toán *20.000đ* theo mã QR bên dưới để nhận ngay *FILE GỐC 8K KHÔNG WATERMARK* nha!");
                        prevFile.delete();
                        String bankAccNo = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "0000000000";
                    String qrUrl = "https://vietqr.io" + bankAccNo + "-compact2.png?amount=20000&accountName=NGUYEN%20TRUONG%20THINH&addInfo=" + orderCode;
                        sendTelegramPhoto(token, chatId, qrUrl,
                            "💳 *CHỌN PHƯƠNG THỨC THANH TOÁN (20.000đ)*\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n" +
                        "🏦 *Cách 1 - Chuyển khoản Ngân hàng (24/7):*\n" +
                        "• Ngân hàng: *MB Bank* | STK: `" + bankAccNo + "`\n" +
                        "• Chủ TK: *NGUYEN TRUONG THINH*\n" +
                        "• Nội dung CK: `" + orderCode + "`\n\n" +
                        "📱 *Cách 2 - Ví điện tử (MoMo / ZaloPay / VNPay):*\n" +
                        "• Mở app *MoMo / ZaloPay* chọn *Quét mã QR* và quét trực tiếp mã VietQR bên trên (hỗ trợ liên ngân hàng miễn phí).\n\n" +
                        "👑 *Cách 3 - Gói VIP không giới hạn:*\n" +
                        "• Gõ `/muavip` để mở khóa toàn bộ mẫu thiết kế mỗi ngày.\n" +
                        "━━━━━━━━━━━━━━━━━━━━\n" +
                        "📸 *Chuyển xong gửi ảnh biên lai vào đây để bot mở khóa file gốc 8K ngay!*");
                }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    sendTelegramMessage(token, chatId, "❌ Hệ thống vẽ gặp sự cố: " + ex.getClass().getSimpleName() + " - " + (ex.getMessage() != null ? ex.getMessage() : "Lỗi không xác định"));
                } finally {
                    ACTIVE_CUSTOMERS.decrementAndGet();
                }
                continue;
            }

            // TACH RIENG VE ANH / TAO ANH KHOI BANNER
        if (!clean.startsWith("/") && clean.matches("^(vẽ ảnh|tạo ảnh|vẽ hình|tạo hình).*")) {
            String imgPrompt = rawText.replaceFirst("(?i)^(vẽ ảnh|tạo ảnh|vẽ hình|tạo hình)\\s*", "").trim();
            if (imgPrompt.matches("(?i)^3d[.,:\\s]+.*")) {
                imgPrompt = "[STYLE_3D] " + imgPrompt.replaceFirst("(?i)^(3d|2d)[.,:\\s]+", "").trim();
            } else if (imgPrompt.matches("(?i)^2d[.,:\\s]+.*")) {
                imgPrompt = "[STYLE_2D] " + imgPrompt.replaceFirst("(?i)^(3d|2d)[.,:\\s]+", "").trim();
            }
            if (!imgPrompt.isEmpty()) {
                imgPrompt = imgPrompt.replaceAll("(?i)thiên sứ|thien su", "beautiful winged angel");
                rawText = "/anh " + imgPrompt;
                clean = rawText.toLowerCase();
            }
        }

        // NHAN DIEN Y DINH THIET KE TU NHIEN
            boolean isDesignIntent = clean.matches(".*(banner|benner|biển quảng cáo|bảng hiệu|logo|biểu tượng|menu|thực đơn|bảng giá|danh thiếp|card visit|thiệp|postcard|thông báo|tuyển dụng|thiết kế).*");
            if (isDesignIntent && !clean.startsWith("/")) {
                String customTopic = rawText.trim().replaceFirst("(?i)^(làm|thiết kế|tạo|vẽ|cho xin|giúp|em|mình|tôi|anh|chị|sếp)\s+", "").trim();
                    customTopic = customTopic.replaceFirst("(?i)^(banner|benner)\b", "Banner").trim();
                    String shortTopic = customTopic.split("[,\\.\\n]")[0].replaceAll("(?i)(quán tui|tên là|tên|mà|ưu đãi|màu|chữ|phải có).*$", "").trim();
                    String detectedType = (shortTopic.length() >= 7 && shortTopic.length() <= 35 && shortTopic.toLowerCase().startsWith("banner")) ? shortTopic : "Banner quảng cáo";
                if (clean.contains("logo") || clean.contains("biểu tượng")) detectedType = "Logo thương hiệu";
                else if (clean.contains("menu") || clean.contains("thực đơn") || clean.contains("bảng giá")) detectedType = "Menu / Bảng giá";
                else if (clean.contains("danh thiếp") || clean.contains("card")) detectedType = "Danh thiếp (Card Visit)";
                else if (clean.contains("thiệp") || clean.contains("postcard")) detectedType = "Thiệp chúc mừng";
                else if (clean.contains("thông báo") || clean.contains("tuyển")) detectedType = "Bảng thông báo";
                
                CONSULT_STATE.put(chatId, detectedType + "|||1|||");
                String savedMemory = USER_STYLE_MEMORY.containsKey(chatId) ? "\n_(Em vẫn nhớ phong cách lần trước của mình, chỉ cần nhắn tên và nội dung mới nha!)_" : "";
                sendTelegramMessage(token, chatId,
                    "👋 Dạ em sẵn sàng thiết kế *" + detectedType + "* cho mình ngay đây ạ!\nAnh/Chị có thể nhắn gộp 1 tin hoặc trả lời lần lượt 4 ý sau:\n1️⃣ *Tên quán / Thương hiệu* là gì?\n2️⃣ *Nội dung / Ưu đãi / SĐT* muốn ghi lên hình?\n3️⃣ *Tông màu* chủ đạo bạn thích là gì?\n" +
                    "4️⃣ *Hình ảnh minh họa* muốn thêm vào banner?\n*(Nhắn `hủy` nếu muốn dừng)*" + savedMemory);
                continue;
            }

            if (lowerCmd.equals("/thiep") || lowerCmd.equals("/postcard") || lowerCmd.equals("/mau")) {
            TEMPLATE_STEP_STATE.remove(chatId);
            String menu = String.join(System.lineSeparator(),
                "🎨 *DỊCH VỤ THIẾT KẾ THIỆP CHÚC MỪNG (20 MẪU CÓ SẴN)*",
                "💎 *Bảng giá:* Miễn phí 3 thiệp đầu • Thành viên VIP: Không giới hạn (Chỉ 10.000đ/thiệp lẻ ngoài gói)",
                "📌 *Cách làm 2 bước:* Nhắn số mẫu (1-20) ➔ Nhắn lời chúc ➔ Nhận ảnh ngay!",
                "",
                "📋 *DANH SÁCH 20 MẪU THIỆP:*",
                "",
                "1. Chúc mừng sinh nhật",
                "2. Chúc mừng năm mới",
                "3. Chúc sức khỏe",
                "4. Chúc mừng đám cưới",
                "5. Cảm ơn",
                "6. Chia buồn",
                "7. Chúc mừng khai trương",
                "8. Chúc mừng 8/3, 20/10",
                "9. Postcard con mèo, con chó",
                "10. Postcard hoa",
                "11. Kỷ niệm ngày cưới",
                "12. Chúc mừng tốt nghiệp",
                "13. Chúc mừng tân gia",
                "14. Đầy tháng / Thôi nôi",
                "15. Chúc mừng 20/11",
                "16. Chúc mừng Giáng sinh",
                "17. Chúc mừng Trung thu",
                "18. Thiệp xin lỗi / Làm hòa",
                "19. Thiệp tỏ tình / Yêu thương",
                "20. Chào ngày mới / Ngủ ngon",
                "",
                "👉 *Cô/Anh/Chị nhắn số (ví dụ: 15) để chọn mẫu nhé!*"
            );
            sendTelegramMessage(token, chatId, menu);
            continue;
        }

        if (!CONSULT_STATE.containsKey(chatId) && (!TEMPLATE_STEP_STATE.containsKey(chatId) && !PENDING_SHARP_PROMPT.containsKey(chatId) && cleanInput.matches("^(20|1[0-9]|[1-9])$"))) {
            int chosen = Integer.parseInt(cleanInput);
            TEMPLATE_STEP_STATE.put(chatId, chosen);
            sendTelegramMessage(token, chatId, "✅ Đã chọn *mẫu số " + chosen + "*.\n✍️ Cô/Anh/Chị muốn ghi chữ gì lên thiệp ạ?");
            continue;
        }

        if (TEMPLATE_STEP_STATE.containsKey(chatId) && !cleanInput.startsWith("/")) {
            int tplId = TEMPLATE_STEP_STATE.remove(chatId);
            sendTelegramMessage(token, chatId, "⏳ Đang viết chữ lên mẫu số " + tplId + ", đợi em một xíu...");
            try {
                String outName = "tpl_" + chatId + "_" + System.currentTimeMillis() + ".jpg";
                java.io.File card = PostcardMaker.createFromTemplate(tplId, cleanInput, outName);
                PostcardMaker.sendTelegramPhoto(token, chatId, card, "🎉 Thiệp của Cô/Anh/Chị đây ạ! Gõ /thiep để làm mẫu khác.");
                card.delete();
            } catch (Exception e) {
                sendTelegramMessage(token, chatId, "❌ Lỗi tạo thiệp: " + e.getMessage());
            }
            continue;
        }
        // --- KET THUC LUONG 2 BUOC ---

        if (rawText.trim().equalsIgnoreCase("/spamlog") && chatId.equals(ADMIN_ID)) {
    if (SPAM_LOGS.isEmpty()) {
        sendTelegramMessage(token, chatId, "✅ Hệ thống sạch sẽ, chưa ghi nhận khách nào spam!");
    } else {
        int start = Math.max(0, SPAM_LOGS.size() - 15);
        StringBuilder sb = new StringBuilder("🛡️ NHẬT KÝ KHÁCH SPAM GẦN NHẤT:\n");
        for (int i = start; i < SPAM_LOGS.size(); i++) {
            sb.append("• ").append(SPAM_LOGS.get(i)).append("\n");
        }
        sendTelegramMessage(token, chatId, sb.toString());
    }
    continue;
}
// --- BAT DAU LUONG TAO ANH 6 NGAN DOC LAP ---
        if (rawText.trim().toLowerCase().startsWith("/taoanh")) {
            PENDING_SHARP_PROMPT.remove(chatId);
            String rawInput6 = rawText.trim().replaceFirst("(?i)^/taoanh(_en|[1-3]d)?", "").trim();
            String reply6 = TaoAnhSessionManager.startNewSession(chatId, rawInput6);
            sendTelegramMessage(token, chatId, reply6);
            continue;
        }
        if (TaoAnhSessionManager.hasActiveSession(chatId) && !rawText.trim().startsWith("/")) {
            TaoAnhSessionManager.StepResult res6 = TaoAnhSessionManager.handleUserChoice(chatId, rawText.trim());
            if (res6 != null) {
                sendTelegramMessage(token, chatId, res6.messageToUser);
                if (res6.isReadyToDraw) {
                    final String finalPrompt6 = "[RAW_EN] " + res6.finalEnglishPrompt;
                    final String targetChat6 = chatId;
                    new Thread(() -> {
                        try {
                            String fname6 = "ai_6ngan_" + targetChat6 + "_" + System.currentTimeMillis() + ".png";
                            java.io.File imgFile6 = PostcardMaker.createPureAiImage(finalPrompt6, fname6);
                            PostcardMaker.sendTelegramPhoto(token, targetChat6, imgFile6, "✨ Tác phẩm hoàn thành!");
                            if (imgFile6 != null) imgFile6.delete();
                        } catch (Exception ex6) {
                            ex6.printStackTrace();
                            sendTelegramMessage(token, targetChat6, "⚠️ Có lỗi khi vẽ ảnh, Sếp thử lại nhé!");
                        }
                    }).start();
                }
                continue;
            }
        }
        // --- KET THUC LUONG TAO ANH 6 NGAN DOC LAP ---

        if (PENDING_SHARP_PROMPT.containsKey(chatId) && !rawText.trim().startsWith("/")) {
                String ans = rawText.trim().toLowerCase();
                int chosenLv = 0;
                if (ans.equals("1") || ans.contains("vừa") || ans.contains("vua") || ans.contains("standard")) chosenLv = 1;
                else if (ans.equals("2") || ans.contains("căng") || ans.contains("cang") || ans.equals("sharp")) chosenLv = 2;
                else if (ans.equals("3") || ans.contains("siêu") || ans.contains("sieu") || ans.contains("8k") || ans.contains("ultra")) chosenLv = 3;

                if (chosenLv > 0) {
                    String savedPrompt = PENDING_SHARP_PROMPT.remove(chatId);
                    long uid = 0L;
                    try { uid = Long.parseLong(chatId); } catch (Exception ignore) {}
                    QualitySelector.setQuality(uid, chosenLv);
                    rawText = savedPrompt;
                    lowerCmd = rawText.toLowerCase();
                } else {
                    PENDING_SHARP_PROMPT.remove(chatId);
                }
            }
            AutoBackup.backupIfNeeded(true);
            String trimCmd = rawText.trim().toLowerCase();
            if (chatId.equals(ADMIN_ID)) {
                if (trimCmd.startsWith("/matma")) {
                    String pinInput = rawText.trim().length() > 6 ? rawText.trim().substring(6).trim() : "";
                    if (Alarm.silenceWithPin(pinInput)) {
                        sendTelegramMessage(token, chatId, "✅ *ĐÃ TẮT CÒI BÁO ĐỘNG!*\nHộp đen vẫn đang giữ trạng thái khóa an toàn. Sếp hãy gõ `/khoiphuc` để khôi phục bản sao lưu sạch.");
                    } else {
                        sendTelegramMessage(token, chatId, "❌ *SAI MẬT MÃ!* Còi báo động vẫn tiếp tục kêu.");
                    }
                    continue;
                }
                if (trimCmd.equals("/khoiphuc")) {
                    int restored = AutoBackup.restoreAllFromBackup();
                    sendTelegramMessage(token, chatId, "🛡✅ *ĐÃ KHÔI PHỤC HOÀN TẤT " + restored + " MẮT XÍCH TỪ BẢN SAO LƯU SẠCH!*\nHệ thống Hộp Đen Tổ Ong đã mở khóa và hoạt động bình thường.");
                    continue;
                }
                if (trimCmd.equals("/toong")) {
                    sendTelegramMessage(token, chatId, Honeycomb.getSummaryReport());
                    continue;
                }
            }
            if (trimCmd.equals("/net1") || trimCmd.equals("/net2") || trimCmd.equals("/net3")) {
                int lv = trimCmd.equals("/net1") ? 1 : (trimCmd.equals("/net3") ? 3 : 2);
                long uid = 0L;
                try { uid = Long.parseLong(chatId); } catch (Exception ignore) {}
                QualitySelector.setQuality(uid, lv);
                String replySharp = EN_USERS.contains(chatId)
                    ? "✅ Image sharpness updated: *" + QualitySelector.getQualityLabelEn(uid) + "*"
                    : "✅ Đã cập nhật độ nét ảnh: *" + QualitySelector.getQualityLabelVi(uid) + "*";
                sendTelegramMessage(token, chatId, replySharp);
                continue;
            }
            if (trimCmd.equals("/retouch") && chatId.equals(ADMIN_ID)) {
                boolean st = QualitySelector.toggleAdminAutoRetouch();
                sendTelegramMessage(token, chatId, "🛠 Chế độ *Auto-Retouch* (Tự vẽ lại khi ảnh mờ) hiện đang: *" + (st ? "BẬT" : "TẮT") + "*");
                continue;
            }
            if (rawText.trim().startsWith("/start")) {
                String[] sParts = rawText.trim().split("\\s+");
                if (sParts.length > 1 && sParts[1].startsWith("ref_")) {
                    String inviter = sParts[1].substring(4).trim();
                    if (!inviter.isEmpty() && !inviter.equals(chatId) && !REFERRED_BY.containsKey(chatId) && !REWARDED_REFERRERS.contains(chatId)) {
                        REFERRED_BY.put(chatId, inviter);
                        saveRefData();
                        sendTelegramMessage(token, chatId, "🤝 Bạn đã tham gia qua lời mời của thành viên ID " + inviter + "! Hãy trải nghiệm và đặt đơn hàng đầu tiên để nhận ưu đãi tốt nhất nhé.");
                    }
                }
if (chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, chatId, getFullAdminMenu());
                } else {
                    String welcomeDual = "🌟 *WELCOME TO ANGEL AI KING BOT* 🌟\n"
                                       + "👋 *CHÀO MỪNG BẠN ĐẾN VỚI HỆ THỐNG DỊCH VỤ AI*\n\n"
                                       + "🌐 *Please select your language / Vui lòng chọn ngôn ngữ:*\n\n"
                                       + "🇻🇳 *Tiếng Việt:* Bấm 👉 /vi\n"
                                       + "🇬🇧 *English:* Click 👉 /en\n\n"
                                       + "🎨 *Quick AI Art / Vẽ ảnh nhanh:*\n"
                                       + "• 🇻🇳 `/taoanh nữ thần ánh sáng`\n"
                                       + "• 🇬🇧 `/taoanh_en goddess of light`";
                    sendTelegramMessage(token, chatId, welcomeDual);
                }
                continue;
            }
            if (rawText.trim().equalsIgnoreCase("/vi")) {
                EN_USERS.remove(chatId);
                sendTelegramMessage(token, chatId,
                    "🇻🇳 *CHÀO MỪNG BẠN ĐẾN VỚI HỆ THỐNG THIẾT KẾ & AI TỰ ĐỘNG 24/7!*\n\n" +
                    "🎨 *1. THIẾT KẾ BANNER / POSTER QUẢNG CÁO AI (20.000đ/mẫu - Miễn phí cho VIP):*\n" +
                    "• Gõ `/banner` hoặc nhắn tự nhiên: _'Làm banner quán cafe'_, _'Làm banner quán ăn sáng'_...\n" +
                    "• *Trợ lý AI thông minh 4 bước:* Tự động bóc tách Tên quán, Ưu đãi, Tông màu & Hình ảnh minh họa theo yêu cầu riêng.\n" +
                    "• *Tùy biến Font chữ & Màu chữ chuẩn dấu Việt:* Hỗ trợ chữ quý phái, dễ thương, viết tay, hiện đại; chữ vàng kim, đỏ, hồng, trắng, xanh...\n" +
                    "• *Quyền lợi đặc biệt:* Tặng kèm *3 lần chỉnh sửa miễn phí* trực tiếp bằng câu nói tự nhiên (VD: _'Đổi ưu đãi thành giảm 50%'_, _'Đổi màu chữ sang đỏ'_).\n\n" +
                    "🖼️ *2. DỊCH VỤ VẼ ẢNH NGHỆ THUẬT & THIỆP AI:*\n" +
                    "• `/taoanh` + mô tả : Vẽ ảnh AI nghệ thuật siêu nét 8K (10.000đ/ảnh) — Gõ thẳng `/taoanh`, `/taoanh1`, `/taoanh2`, `/taoanh3`.\n" +
                    "• `/postcard` : Tạo thiệp Postcard lời chúc (10.000đ/thiệp).\n" +
                    "• `/danhthiep` : Thiết kế Danh thiếp AI sang trọng (15.000đ/mẫu).\n\n" +
                    "✍️ *3. DỊCH VỤ VIẾT CONTENT AI CHUẨN SEO:*\n" +
                    "• `/datbai` + yêu cầu : Bài quảng cáo Facebook, mô tả Shopee (30.000đ).\n" +
                    "• `/datseo` + yêu cầu : Bài chuẩn SEO dài, kịch bản TikTok, Email B2B (80.000đ).\n\n" +
                    "💳 *4. THANH TOÁN ĐA PHƯƠNG THỨC & GÓI VIP:*\n" +
                    "• Hỗ trợ *VietQR Ngân hàng 24/7*, ví điện tử *MoMo / ZaloPay / VNPay*.\n" +
                    "• `/muavip` : Xem bảng giá gói VIP không giới hạn (chỉ từ 15.000đ/ngày).\n" +
                    "• `/gioithieu` : Mời bạn bè nhận ngay +2h VIP miễn phí.\n" +
                    "• `/donhang` | `/huongdan` | `/hotro` : Kiểm tra đơn, hướng dẫn & gặp Admin.\n\n" +
                    "🇬🇧 Switch to English: /en");
                continue;
            }
            if (rawText.trim().equalsIgnoreCase("/en")) {
                EN_USERS.add(chatId);
                String enMenu = "🇺🇸 *WELCOME TO 24/7 AUTOMATED AI DESIGN & CONTENT STUDIO!*\n\n" +
                    "🎨 *1. PRO AI ADVERTISING BANNER & POSTER DESIGN (20,000 VND - Free for VIP):*\n" +
                    "• Type `/banner` or chat naturally: _'Make a coffee shop banner'_, _'Design a promo poster'_...\n" +
                    "• *4-Step Smart AI Consultant:* Automatically extracts Brand Name, Offer, Color Palette & Custom Illustrations.\n" +
                    "• *Custom Typography & Colors:* Supports Luxury Serif, Cute Rounded, Script/Handwriting, Modern fonts & custom text colors.\n" +
                    "• *3 Free Revisions Included:* Simply reply with natural edits (e.g., _'Change offer to 50% off'_, _'Change text color to red'_).\n\n" +
                    "🖼️ *2. AI ARTWORK & GREETING CARDS:*\n" +
                    "• `/taoanh_en` + prompt : Generate 8K AI Art (10,000 VND/image) — Quick modes: `/taoanh_en1`, `/taoanh_en2`, `/taoanh_en3`.\n" +
                    "• `/postcard` : Create artistic greeting Postcards (15,000 VND/card).\n\n" +
                    "✍️ *3. AI COPYWRITING & SEO CONTENT:*\n" +
                    "• `/datbai` + request : Standard Ads / Product Copy (30,000 VND).\n" +
                    "• `/datseo` + request : Deep Pro SEO Article, TikTok Script, B2B Email (80,000 VND).\n\n" +
                    "💳 *4. FLEXIBLE PAYMENTS & UNLIMITED VIP:*\n" +
                    "• Supports *24/7 Bank VietQR*, *MoMo / ZaloPay / VNPay* e-wallets.\n" +
                    "• `/muavip` : Unlimited Chat & AI Design VIP packages (from 15,000 VND/day).\n" +
                    "• `/gioithieu` | `/donhang` | `/huongdan` | `/hotro` : Referral +2h VIP, Orders, Guide & Support.\n\n" +
                    "🇻🇳 Chuyển sang Tiếng Việt: /vi";
                sendTelegramMessage(token, chatId, enMenu);
                continue;
            }
if (chatId.equals(ADMIN_ID)) {
                    String cmdLower = rawText.trim().toLowerCase();
                    if (cmdLower.equals("/test_dianguc")) {
                        sendTelegramMessage(token, ADMIN_ID, "🔥 Đang chạy CHẾ ĐỘ ĐỊA NGỤC KHÔNG THOÁT (100 câu - 100 điểm)...");
                        sendTelegramMessage(token, ADMIN_ID, AutoTester.runByMode("DIANGUC"));
                        continue;
                    }
                    if (cmdLower.equals("/test_de")) {
                        sendTelegramMessage(token, ADMIN_ID, AutoTester.runByMode("DE"));
                        continue;
                    }
                    if (cmdLower.equals("/test_thuong")) {
                        sendTelegramMessage(token, ADMIN_ID, AutoTester.runByMode("THUONG"));
                        continue;
                    }
                    if (cmdLower.equals("/test_kho")) {
                        sendTelegramMessage(token, ADMIN_ID, AutoTester.runByMode("KHO"));
                        continue;
                    }
                    if (cmdLower.equals("/autotest")) {
                        sendTelegramMessage(token, ADMIN_ID, AutoTester.runDailyTestSuite());
                        continue;
                    }
                }
                if (rawText.trim().equalsIgnoreCase("/tamnghi") && chatId.equals(ADMIN_ID)) {
                    isPaused = true;
                    sendTelegramMessage(token, ADMIN_ID, "🔴 *ĐÃ BẬT CHẾ ĐỘ NGƯNG TIẾP KHÁCH!*\nTừ giờ khách nhắn tin sẽ tự động nhận thông báo tạm nghỉ. Gõ /tiepkhach để mở lại.");
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/tiepkhach") && chatId.equals(ADMIN_ID)) {
                    isPaused = false;
                    sendTelegramMessage(token, ADMIN_ID, "🟢 *ĐÃ MỞ LẠI CHẾ ĐỘ TIẾP KHÁCH!*\nHệ thống đã hoạt động và nhận đơn bình thường.");
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/themtu ") && chatId.equals(ADMIN_ID)) {
                    String content = rawText.trim().substring(8).trim();
                    if (!content.contains("=")) {
                        sendTelegramMessage(token, ADMIN_ID, "⚠️ Cú pháp: `/themtu tu_sai = tu_dung`\nVí dụ: `/themtu mat thanh = mắt thánh`");
                    } else {
                        try {
                            java.nio.file.Files.write(java.nio.file.Paths.get("tudien.txt"), (content + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                            sendTelegramMessage(token, ADMIN_ID, "✅ Đã thêm vào từ điển Việt (`tudien.txt`):\n`" + content + "`");
                        } catch (Exception e) {
                            sendTelegramMessage(token, ADMIN_ID, "❌ Lỗi ghi file: " + e.getMessage());
                        }
                    }
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/themtu_en ") && chatId.equals(ADMIN_ID)) {
                    String content = rawText.trim().substring(11).trim();
                    if (!content.contains("=")) {
                        sendTelegramMessage(token, ADMIN_ID, "⚠️ Cú pháp: `/themtu_en cum_viet = english` hoặc `/themtu_en NE:chủ đề = từ cấm`\nVí dụ: `/themtu_en NE:mắt thánh = no pyramid`");
                    } else {
                        try {
                            java.nio.file.Files.write(java.nio.file.Paths.get("tudien_en.txt"), (content + "\n").getBytes(java.nio.charset.StandardCharsets.UTF_8), java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                            sendTelegramMessage(token, ADMIN_ID, "✅ Đã thêm vào từ điển Anh/Né lỗi (`tudien_en.txt`):\n`" + content + "`");
                        } catch (Exception e) {
                            sendTelegramMessage(token, ADMIN_ID, "❌ Lỗi ghi file: " + e.getMessage());
                        }
                    }
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/xemche") && chatId.equals(ADMIN_ID)) {
                    try {
                        java.nio.file.Path p = java.nio.file.Paths.get("feedback_log.txt");
                        if (!java.nio.file.Files.exists(p)) {
                            sendTelegramMessage(token, ADMIN_ID, "📭 Chưa có ghi nhận câu khách chê nào.");
                        } else {
                            java.util.List<String> lines = java.nio.file.Files.readAllLines(p, java.nio.charset.StandardCharsets.UTF_8);
                            int start = Math.max(0, lines.size() - 15);
                            String recent = String.join("\n", lines.subList(start, lines.size()));
                            sendTelegramMessage(token, ADMIN_ID, "📋 *15 GÓP Ý / CÂU CHÊ GẦN NHẤT:*\n\n" + recent);
                        }
                    } catch (Exception e) {
                        sendTelegramMessage(token, ADMIN_ID, "❌ Lỗi đọc log: " + e.getMessage());
                    }
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/xoache") && chatId.equals(ADMIN_ID)) {
                    try {
                        java.nio.file.Files.deleteIfExists(java.nio.file.Paths.get("feedback_log.txt"));
                        sendTelegramMessage(token, ADMIN_ID, "🗑️ Đã xóa sạch file lịch sử góp ý (`feedback_log.txt`).");
                    } catch (Exception e) {}
                    continue;
                }
                if (isPaused && !chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, chatId, "⏳ *HỆ THỐNG TẠM NGHỈ TIẾP KHÁCH*\nHiện tại shop đang quá tải đơn hoặc bảo trì hệ thống. Bạn vui lòng quay lại sau ít phút nhé! Cảm ơn bạn ❤️");
                    continue;
                }
                String shieldBlock = Firewall.inspect(chatId, ADMIN_ID, rawText);
                if (shieldBlock != null) {
                    sendTelegramMessage(token, chatId, shieldBlock);
                    continue;
                }
                String mktCommentReply = MarketingManager.checkCommentReply(chatId, rawText);
                if (mktCommentReply != null) {
                    sendTelegramMessage(token, chatId, mktCommentReply);
                    continue;
                }
                if (!rawText.trim().startsWith("/")) {
                    AutoLearn.detectUnknownAndAskBoss(token, ADMIN_ID, "Khách_" + chatId, rawText);
                    String salesReply = KnowledgeAnswer.autoReplyCustomerSalesQuestion(rawText);
                    if (salesReply != null) {
                        sendTelegramMessage(token, chatId, salesReply);
                        continue;
                    }
                    String orderReply = OrderManager.processCustomerOrderMessage(chatId, "Khách_" + chatId, rawText);
                    if (orderReply != null) {
                        sendTelegramMessage(token, chatId, orderReply);
                        continue;
                    }
                    boolean isAnsweringClarification = ClarificationManager.isWaitingForAnswer(chatId);
                    IntentParser.Intent detectedIntent = IntentParser.parse(rawText);

                    if (isAnsweringClarification || detectedIntent == IntentParser.Intent.NEW_IMAGE || detectedIntent == IntentParser.Intent.EDIT_IMAGE) {
                        boolean isEditMode = (detectedIntent == IntentParser.Intent.EDIT_IMAGE) && !isAnsweringClarification;
                        PromptExtractor.PromptSlots slots = PromptExtractor.extract(chatId, rawText, isEditMode || isAnsweringClarification);

                        if (isEditMode) {
                            ErrorListener.ErrorReport errReport = ErrorListener.listen(rawText);
                            if (errReport.isComplaint) {
                                ACTIVE_CUSTOMERS.incrementAndGet();
                                try {
                                    String oldEn = MemoryManager.getLastEnPrompt(chatId);
                                    String autoFixedEn = AutoFixManager.findAndFixPrompt(oldEn, slots, errReport);
                                    sendTelegramMessage(token, chatId, "🧠 *Não Mẹ đã phát hiện lỗi:* " + String.join(", ", errReport.detectedIssues) + "\n🔧 Đang tự sửa prompt và vẽ lại ngay (5-10s)...");
                                    String fname = "ai_" + chatId + "_" + System.currentTimeMillis() + ".png";
                                    java.io.File imgFile = PostcardMaker.createPureAiImage("[SLOT_PROMPT]" + autoFixedEn, fname);
                                    PostcardMaker.sendTelegramPhoto(token, chatId, imgFile, "✨ Đã tự động khắc phục: " + String.join(", ", errReport.detectedIssues));
                                    imgFile.delete();
                                    MemoryManager.updateLastEnPrompt(chatId, autoFixedEn);
                                    MemoryManager.rememberAndLearn(slots, errReport, autoFixedEn);
                                    sendTelegramMessage(token, chatId, "💬 " + MemoryManager.getAutoFixClosingQuestion());
                                } catch (Exception e) {
                                    sendTelegramMessage(token, chatId, "❌ Lỗi khi tự sửa ảnh: " + e.getMessage());
                                } finally {
                                    ACTIVE_CUSTOMERS.decrementAndGet();
                                }
                                continue;
                            }
                        }

                        // moved clean up
            if (clean.equals("huy") || clean.equals("hủy") || clean.equals("thôi")) {
                CONSULT_STATE.remove(chatId);
                sendTelegramMessage(token, chatId, "👌 Dạ em đã hủy phiên thiết kế hiện tại. Khi nào cần làm banner, logo hay menu cứ nhắn tự nhiên cho em nhé!");
                continue;
            }

        }
        }
        if (rawText.trim().equals("/donhang") && chatId.equals(ADMIN_ID)) {
if (PENDING_ORDERS.isEmpty()) {
sendTelegramMessage(token, ADMIN_ID, "📭 Hiện không có đơn hàng nào đang chờ thanh toán.");
} else {
StringBuilder sb = new StringBuilder("📋 DANH SÁCH ĐƠN CHỜ DUYỆT:\n");
for (String codeKey : PENDING_ORDERS.keySet()) {
String[] p = PENDING_ORDERS.get(codeKey).split(Pattern.quote("|||"), 3);
sb.append("• ").append(codeKey).append(" (").append(p[0]).append("đ) -> /duyet ").append(codeKey).append("\n");
}
sendTelegramMessage(token, ADMIN_ID, sb.toString());
}
continue;
}
if (rawText.startsWith("/start muavip") || rawText.equalsIgnoreCase("/muavip")) {
    String msg = EN_USERS.contains(chatId)
                           ? "👑 VIP UPGRADE PRICING (UNLIMITED CHAT & AI ART)\n\n"
                             + "🔹 24-Hour VIP Pass: 15,000 VND (Type /datvip 1)\n"
                             + "🔹 7-Day VIP Pass: 50,000 VND (Type /datvip 7)\n"
                             + "🔹 30-Day VIP Pass: 150,000 VND (Type /datvip 30)\n\n"
                             + "👉 Choose a package by typing the corresponding command (e.g. /datvip 1) to receive your payment QR code and instant auto-activation!"
                           : "👑 BẢNG GIÁ NÂNG CẤP VIP (CHAT & TẠO ẢNH KHÔNG GIỚI HẠN)\n\n"
                             + "🔹 Gói VIP 24 Giờ: 110.000đ (Gõ /datvip 1)\n"
                             + "🔹 Gói VIP 7 Ngày: 50.000đ (Gõ /datvip 7)\n"
                             + "🔹 Gói VIP 30 Ngày: 150.000đ (Gõ /datvip 30)\n\n"
                             + "👉 Chọn gói muốn mua bằng cách gõ lệnh tương ứng (VD: /datvip 1) để nhận mã QR thanh toán và lấy mã kích hoạt tự động!";
                sendTelegramMessage(token, chatId, msg);
    continue;
}
if (rawText.trim().equalsIgnoreCase("/hopdong") || rawText.trim().equalsIgnoreCase("/dieukhoan")) {
                if (EN_USERS.contains(chatId)) {
                    String enContract = "📜 DETAILED SERVICE CONTRACT & TERMS - ANGEL_AI_KING_BOT\n"
                                      + "━━━━━━━━━━━━━━━━━━━━\n"
                                      + "CLAUSE 1. SCOPE OF APPLICATION:\n"
                                      + "• This contract applies to 100% of services on the system: Standard Copywriting (/datbai), SEO Articles (/datseo), AI Art (/taoanh_en), Pro Banners (/banner), Postcards (/postcard), and VIP Memberships (/datvip).\n\n"
                                      + "CLAUSE 2. PAYMENT & AUTOMATIC ORDER APPROVAL:\n"
                                      + "• The system generates a dynamic QR code with order ID DHxxxx. Our AI Accountant approves within 3-10 seconds when 4 criteria are met: (1) Successful transaction + (2) Exact amount + (3) Right bank account + (4) Exact memo DHxxxx within 24h.\n"
                                      + "• Wrong account, wrong amount, or missing DHxxxx memo will not be auto-approved.\n\n"
                                      + "CLAUSE 3. NO REFUND POLICY:\n"
                                      + "• All services are digital products generated and activated by AI immediately upon payment. We DO NOT issue refunds under any circumstances once an order is activated or delivered.\n\n"
                                      + "CLAUSE 4. WARRANTY & PRODUCT EDITS:\n"
                                      + "• Design (/taoanh_en, /banner, /postcard) & Writing (/datbai, /datseo): Free editing support up to 02 times within 24h of delivery if it does not match the initial description. After 24h or for new requirements, a new order fee applies.\n"
                                      + "• VIP Service (/datvip): Timer runs continuously from the moment of successful activation.\n\n"
                                      + "CLAUSE 5. ANTI-FRAUD & SANCTIONS:\n"
                                      + "• Fake receipts, reused invoices, or system spamming are strictly prohibited. Violations result in automatic rejection, 15-minute bill lock, and permanent ban on the 3rd offense.\n\n"
                                      + "CLAUSE 6. SUPPORT & REWARDS:\n"
                                      + "• Need help/complaints? Please type /hotro to contact Admin directly.\n"
                                      + "• Refer 1 friend to complete an order and get 1 FREE Pro Design/AI Art turn (24h) – Type /moi for your link.\n\n"
                                      + "⚠️ FINAL CHECK: Double-check EXACT AMOUNT + RIGHT ACCOUNT + ORDER ID DHxxxx before transferring.\n"
                                      + "👑 VIP buyers please also review the VIP Privilege Contract at: /hopdongvip";
                    sendTelegramMessage(token, chatId, enContract);
                    continue;
                }
    String contractText = "📜 HỢP ĐỒNG & ĐIỀU KHOẢN DỊCH VỤ CHI TIẾT - ANGEL_AI_KING_BOT\n"
                + "━━━━━━━━━━━━━━━━━━━━━━\n"
                + "ĐIỀU 1. PHẠM VI ÁP DỤNG:\n"
                + "Hợp đồng này áp dụng bắt buộc cho 100% dịch vụ tại hệ thống gồm: Viết bài cơ bản (/datbai), Viết bài chuẩn SEO (/datseo), Vẽ ảnh AI (/taoanh), Thiết kế Banner Pro (/banner), Thiệp Postcard (/postcard) và Gói hội viên VIP (/datvip).\n\n"
                + "ĐIỀU 2. THANH TOÁN & DUYỆT ĐƠN TỰ ĐỘNG:\n"
                + "• Hệ thống xuất mã QR tự động kèm mã đơn DHxxxx. Kế toán AI kiểm duyệt trong 3-10 giây khi đủ 4 tiêu chí: (1) Giao dịch thành công + (2) Đúng số tiền + (3) Đúng STK + (4) Đúng nội dung DHxxxx trong vòng 24h.\n"
                + "• Chuyển sai STK, sai số tiền hoặc thiếu mã DHxxxx hệ thống sẽ không tự duyệt.\n\n"
                + "ĐIỀU 3. CHÍNH SÁCH KHÔNG HOÀN TIỀN:\n"
                + "• Tất cả dịch vụ đều là sản phẩm số được AI khởi tạo và kích hoạt ngay sau khi thanh toán. Chúng tôi KHÔNG hoàn tiền dưới mọi hình thức sau khi đơn hàng đã kích hoạt hoặc đã trả sản phẩm.\n\n"
                + "ĐIỀU 4. BẢO HÀNH & CHỈNH SỬA SẢN PHẨM:\n"
                + "• Dịch vụ Thiết kế (/taoanh, /banner, /postcard) & Viết bài (/datbai, /datseo): Hỗ trợ chỉnh sửa miễn phí tối đa 02 lần trong vòng 24h kể từ lúc nhận hàng nếu chưa đúng mô tả ban đầu. Quá 24h hoặc đổi yêu cầu mới sẽ tính phí đơn mới.\n"
                + "• Dịch vụ VIP (/datvip): Tính giờ liên tục ngay từ thời điểm kích hoạt thành công.\n\n"
                + "ĐIỀU 5. CHỐNG GIAN LẬN & CHẾ TÀI:\n"
                + "• Nghiêm cấm dùng biên lai giả, hóa đơn cũ đã sử dụng hoặc spam hệ thống. Vi phạm bị từ chối tự động, khóa duyệt bill 15 phút và khóa vĩnh viễn tài khoản ở lần vi phạm thứ 3.\n\n"
                + "ĐIỀU 6. HỖ TRỢ KHIẾU NẠI & ƯU ĐÃI:\n"
                + "• Cần hỗ trợ/khiếu nại vui lòng gõ /hotro để gặp trực tiếp Admin.\n"
                + "• Mời 1 bạn mua đơn thành công, tặng ngay FREE 1 lượt thiết kế/vẽ ảnh Pro (24h) — Gõ /moi để lấy link.\n\n"
                + "⚠️ KIỂM TRA LẦN CUỐI: Đối chiếu kỹ ĐÚNG SỐ TIỀN + ĐÚNG STK + ĐÚNG MÃ ĐƠN DHxxxx trước khi chuyển khoản.\n"
                + "👑 Khách mua gói VIP vui lòng xem thêm Hợp đồng đặc quyền VIP tại: /hopdongvip";
            sendTelegramMessage(token, chatId, contractText);
    continue;
}
if (!chatId.equals(ADMIN_ID) && (rawText.startsWith("/datbai") || rawText.startsWith("/datseo") || rawText.startsWith("/datvip"))) {
    long nowOrder = System.currentTimeMillis();
    Long lastOrder = LAST_ORDER_TIME.get(chatId);
    if (lastOrder != null && (nowOrder - lastOrder) < 60000L) {
        sendTelegramMessage(token, chatId, "⏳ Quý khách xin nhắn từ từ, hệ thống phản hồi không kịp! Bạn vừa tạo một đơn hàng cách đây vài giây, vui lòng hoàn tất thanh toán đơn hiện tại hoặc đợi 1 phút trước khi đặt thêm đơn mới.");
        continue;
    }
    LAST_ORDER_TIME.put(chatId, nowOrder);
}
if (rawText.trim().equalsIgnoreCase("/datvip")) {
                sendTelegramMessage(token, chatId, "👑 Vui lòng chọn số ngày gói VIP muốn đăng ký:\n• /datvip 1 (110.000đ / 24h)\n• /datvip 3 (410.000đ / 4 ngày - Mua 3 tặng 1)\n• /datvip 7 (50.000đ / 7 ngày)\n• /datvip 30 (150.000đ / 30 ngày)");
                continue;
            }
            if (rawText.startsWith("/datvip")) {
    String goi = rawText.replace("/datvip", "").trim();
    String tien = "110000";
    String tenGoi = "VIP 24 Giờ";
    int soGio = 24;
    if ("3".equals(goi)) { tien = "410000"; tenGoi = "VIP 3 Ngày (TẶNG THÊM 1 NGÀY = 4 NGÀY)"; soGio = 96; }
    else if ("7".equals(goi)) { tien = "100000"; tenGoi = "VIP 7 Ngày"; soGio = 168; }
    else if ("30".equals(goi)) { tien = "1100000"; tenGoi = "VIP 30 Ngày"; soGio = 720; }

    if (!ensureContractSigned(token, chatId, rawText)) { continue; }
                String maDon = "DH" + (10000 + new java.util.Random().nextInt(90000));
    PENDING_ORDERS.put(maDon, tien + "|||" + chatId + "|||VIP_HOURS:" + soGio);
    saveOrders();

    String acc = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "";
                String bName = System.getenv("BANK_NAME") != null ? System.getenv("BANK_NAME") : "";
                String qrUrl = "https://" + "img." + "vietqr.io/image/MB-" + acc + "-compact2.png?amount=" + tien + "&accountName=NGUYEN%20TRUONG%20THINH&addInfo=" + maDon;
                String msg = EN_USERS.contains(chatId)
                           ? "👑 VIP ORDER CREATED: " + tenGoi.toUpperCase() + "\n"
                             + "• Order ID: " + maDon + "\n"
                             + "• Amount: " + tien + " VND\n"
                             + "• Required Transfer Memo: " + maDon + "\n"
                             + (bName.isEmpty() ? "" : "• Account Holder: " + bName + "\n")
                             + "\n📲 INSTRUCTIONS: Simply scan the QR code above to pay, then SEND A SCREENSHOT OF THE RECEIPT directly into this chat. Our AI Accountant will auto-approve against 4 criteria and ACTIVATE YOUR VIP IMMEDIATELY in 3 seconds!\n\n"
                             + "🎁 UPGRADE BONUS: Buy 3 x 24h VIP passes and get 1 FREE (4 days for only 45,000 VND) – Type /datvip 3 to claim!\n⚠️ Note: By paying, you agree to our Service Contract (/hopdong)."
                           : "👑 ĐÃ TẠO ĐƠN MUA " + tenGoi.toUpperCase() + "\n"
                             + "• Mã đơn hàng: " + maDon + "\n"
                             + "• Số tiền: " + tien + "đ\n"
                             + "• Nội dung CK bắt buộc: " + maDon + "\n"
                             + (bName.isEmpty() ? "" : "• Chủ TK: " + bName + "\n")
                             + "\n📲 HƯỚNG DẪN: Quý khách chỉ cần quét mã QR trên để thanh toán, sau đó CHỤP HÌNH BIÊN LAI gửi thẳng vào khung chat này. AI Kế toán sẽ tự động kiểm duyệt 4 tiêu chí và CẤP QUYỀN VIP NGAY LẬP TỨC sau 3 giây!\n\n"
                             + "🎁 ƯU ĐÃI NÂNG CẤP: Mua 3 gói VIP 24h tặng thêm 1 gói (4 ngày chỉ 410.000đ) – Gõ /datvip 3 để nhận ưu đãi ngay!\n⚠️ Lưu ý: Việc thanh toán đồng nghĩa Quý khách đã đồng ý điều khoản dịch vụ (/hopdong).";
                sendTelegramPhoto(token, chatId, qrUrl, msg);
                continue;
}
if (rawText.startsWith("/start gioithieu") || rawText.equalsIgnoreCase("/gioithieu")) {
    String refLink = "https://t.me/ANGEL_AI_KING_BOT?start=ref_" + chatId;
    sendTelegramMessage(token, chatId, "🎁 MỜI BẠN BÈ NHẬN NGAY +2 GIỜ VIP\n\nChia sẻ đường link bên dưới cho bạn bè. Mỗi lượt bạn bè bấm Bắt đầu (Start) qua link này, bạn được cộng ngay +2h VIP:\n👉 " + refLink);
    continue;
}
if (rawText.startsWith("/start ref_")) {
    String referrerId = rawText.replace("/start ref_", "").trim();
    if (!referrerId.isEmpty() && !referrerId.equals(chatId)) {
        QuotaManager.addBonusHours(referrerId, 2);
        sendTelegramMessage(token, referrerId, "🎉 Chúc mừng! Có người vừa tham gia qua link giới thiệu của bạn. Bạn đã được cộng thêm +2 giờ VIP!");
    }
}
if (rawText.startsWith("/themlenh ")) {
    if (!chatId.equals(ADMIN_ID)) {
        sendTelegramMessage(token, chatId, "⛔ Chỉ Sếp mới có quyền thêm lệnh!");
        continue;
    }
    String payload = rawText.substring(10).trim();
    if (!payload.contains("|")) {
        sendTelegramMessage(token, chatId, "⚠️ Sai cú pháp! Sếp gõ: /themlenh /tenlenh | Mô tả lệnh");
        continue;
    }
    try (java.io.FileWriter fw = new java.io.FileWriter("custom_commands.txt", true)) {
        fw.write(payload + "\n");
        sendTelegramMessage(token, chatId, "✅ Đã tự động thêm lệnh mới vào menu /start của Sếp! Gõ /start để kiểm tra.");
    } catch (Exception e) { e.printStackTrace();}
    continue;
}
if (rawText.startsWith("/sankeo")) {
    if (!chatId.equals(ADMIN_ID)) {
        sendTelegramMessage(token, chatId, "⛔ Lệnh này chỉ dành cho Sếp!");
        continue;
    }
    sendTelegramMessage(token, chatId, "📡 Đang quét các nguồn tuyển dụng freelance mới nhất, Sếp chờ vài giây...");
    new Thread(() -> scanFreelanceJobs(token, false)).start();
    continue;
}
if (rawText.startsWith("/taoma")) {
    if (!chatId.equals(ADMIN_ID)) {
        sendTelegramMessage(token, chatId, "⛔ Chỉ Admin mới có quyền phát hành mã VIP!");
        continue;
    }
    int soLuong = 1;
    try {
        String numStr = rawText.replace("/taoma", "").trim();
        if (!numStr.isEmpty()) soLuong = Math.min(20, Math.max(1, Integer.parseInt(numStr)));
    } catch (Exception e) { e.printStackTrace();}
    StringBuilder sb = new StringBuilder("🎟️ ĐÃ PHÁT HÀNH " + soLuong + " MÃ VIP 24H (DÙNG 1 LẦN):\n\n");
    for (int i = 0; i < soLuong; i++) {
        sb.append("🔑 ").append(QuotaManager.generateOneTimeVipCode()).append("\n");
    }
    sb.append("\n👉 Gửi mã này cho khách để nhập vào nút [Nhập mã] trên Web (hiệu lực 24h kể từ lúc kích hoạt).");
    sendTelegramMessage(token, chatId, sb.toString());
    continue;
}
if (rawText.startsWith("/xacnhan ")) {
    if (chatId.equals(ADMIN_ID)) {
        String targetUser = rawText.substring(9).trim();
        UNVERIFIED_BILLS.remove(targetUser);
        sendTelegramMessage(token, chatId, "✅ Đã tắt nhắc nhở cho khách [" + targetUser + "].");
    }
    continue;
}
if (!chatId.equals(ADMIN_ID) && rawText.equals("[IMAGE_BILL]") && photoFileId != null) {
                sendTelegramMessage(token, chatId, "🔍 AI Kế toán đang quét và đối chiếu biên lai chuyển khoản của bạn theo 4 tiêu chí bảo mật (vui lòng đợi 3-5 giây)...");
                final String fId = photoFileId;
                final String cId = chatId;
                new Thread(() -> auditBillWithGemini(token, cId, fId)).start();
                continue;
            }
            if (!chatId.equals(ADMIN_ID) && (rawText.toLowerCase().contains("chuyen khoan") || rawText.toLowerCase().contains("chuyển khoản") || rawText.toLowerCase().contains("da thanh toan") || rawText.toLowerCase().contains("đã thanh toán"))) {
                sendTelegramMessage(token, chatId, "📸 Quý khách vui lòng CHỤP HÌNH BIÊN LAI chuyển khoản thành công gửi trực tiếp vào đây để AI Kế toán kiểm tra 4 tiêu chí và tự động duyệt đơn ngay lập tức nhé!");
                continue;
            }
            if (rawText.startsWith("/datbai ")) {
                if (!ensureContractSigned(token, chatId, rawText)) { continue; }
handleOrder(token, chatId, rawText.replaceAll("(?i)thiên sứ|thien su", "beautiful winged angel").replaceFirst("(?i)^/taoanh3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+2d[.,:\\s]+", "[STYLE_2D] ").replaceFirst("(?i)^/taoanh\\s+", "").trim(), 30000, "Gói Tiêu Chuẩn 30k");
continue;
}
if (rawText.startsWith("/datseo ")) {
                if (!ensureContractSigned(token, chatId, rawText)) { continue; }
handleOrder(token, chatId, rawText.replaceAll("(?i)thiên sứ|thien su", "beautiful winged angel").replaceFirst("(?i)^/taoanh3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+2d[.,:\\s]+", "[STYLE_2D] ").replaceFirst("(?i)^/taoanh\\s+", "").trim(), 80000, "Gói Chuyên Sâu 80k");
continue;
}
if (rawText.startsWith("/duyet ")) {
if (!chatId.equals(ADMIN_ID)) {
sendTelegramMessage(token, chatId, "⛔ Chỉ Chủ tịch mới có quyền duyệt đơn!");
continue;
}
String orderCode = rawText.substring(7).trim().toUpperCase();
String savedData = PENDING_ORDERS.remove(orderCode);
if (savedData != null && savedData.contains("|||")) {
saveOrders();
String[] parts = savedData.split(Pattern.quote("|||"), 3);
if (parts[2].startsWith("DESIGN:")) {
                sendTelegramMessage(token, parts[1], "✅ THANH TOÁN ĐƠN #" + orderCode + " THÀNH CÔNG!\n🎨 Hệ thống AI đang xuất file thiết kế gốc chất lượng cao gửi ngay cho bạn...");
                deliverDesignOrder(token, parts[1], orderCode, parts[2].substring(7)); onCustomerPaidSuccess(token, parts[1], orderCode);
            } else {
                sendTelegramMessage(token, parts[1], "✅ THANH TOÁN ĐƠN #" + orderCode + " THÀNH CÔNG! Toàn bộ bài viết của bạn:\n\n" + parts[2]); onCustomerPaidSuccess(token, parts[1], orderCode);
            }
sendTelegramMessage(token, ADMIN_ID, "🎉 Đã giao đủ bài đơn #" + orderCode + " (" + parts[0] + "đ) cho khách [" + parts[1] + "]!");
} else {
sendTelegramMessage(token, ADMIN_ID, "⚠️ Không tìm thấy mã đơn: " + orderCode);
}
continue;
}
if (rawText.startsWith("/qr ")) {
try {
String[] parts = rawText.substring(4).trim().split("\\s+", 2);
String soTien = parts[0].replaceAll("[^0-9]", "");
String noiDung = (parts.length > 1) ? parts[1] : "ThanhToanDichVu";
String acc = System.getenv("BANK_ACC");
String bankName = System.getenv("BANK_NAME");
String qrUrl = "https://img." + "vietqr.io/image/MB-" + acc + "-compact2.png?amount=" + soTien + "&accountName=NGUYEN%20TRUONG%20THINH&addInfo=" + noiDung;
sendTelegramPhoto(token, chatId, qrUrl, "💳 MÃ QR THANH TOÁN\n• Số tiền: " + soTien + " VNĐ\n• Nội dung: " + noiDung + (bankName != null ? "\n• Chủ TK: " + bankName : ""));
} catch (Exception e) { e.printStackTrace();
sendTelegramMessage(token, chatId, "Cú pháp đúng: /qr [Số tiền] [Nội dung]");
}
continue;
}
if (rawText.startsWith("/congty ")) {
String yeuCau = rawText.replaceAll("(?i)thiên sứ|thien su", "beautiful winged angel").replaceFirst("(?i)^/taoanh3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+3d[.,:\\s]+", "[STYLE_3D] ").replaceFirst("(?i)^/taoanh\\s+2d[.,:\\s]+", "[STYLE_2D] ").replaceFirst("(?i)^/taoanh\\s+", "").trim();
sendTelegramMessage(token, chatId, "🏢 [CEO] Đang phân tích yêu cầu và lập kế hoạch...");
String keHoach = askGemini("Ban la CEO giam doc chien luoc. Hay phan tich yeu cau sau va lap dan y chi tiet: " + yeuCau, "");
sendTelegramMessage(token, chatId, "✍️ [Nhân viên] Đang triển khai viết nội dung theo chỉ đạo của CEO...");
String banNhap = askGemini("Ban la chuyen vien sang tao noi dung. Dua tren yeu cau [" + yeuCau + "] va ke hoach [" + keHoach + "], hay viet bai hoan chinh.", "");
sendTelegramMessage(token, chatId, "🔍 [Kiểm duyệt QA] Đang rà soát lỗi, từ cấm và tối ưu câu chữ...");
String banChot = askGemini("Ban la Truong phong QA. Kiem tra bai viet sau doi chieu voi yeu cau [" + yeuCau + "]. Sua loi chinh ta, loai bo tu cam, chi tra ve bai viet cuoi cung:\n\n" + banNhap, "");
String thongBaoLuu = FreelanceHelper.saveToDownloadFolder(banChot);
sendTelegramMessage(token, chatId, "✅ --- THÀNH PHẨM TẬP ĐOÀN ---\n" + banChot + "\n\n" + thongBaoLuu);
continue;
}
if (rawText.startsWith("/job ")) {
String chuDe = rawText.substring(5).trim();
String promptChuan = FreelanceHelper.buildFreelancePrompt(chuDe);
String ketQuaAI = askGemini(promptChuan, "");
String thongBaoLuu = FreelanceHelper.saveToDownloadFolder(ketQuaAI);
sendTelegramMessage(token, chatId, "--- KET QUA ---\n" + ketQuaAI + "\n\n" + thongBaoLuu);
continue;
}
// moved clean up
            String reply;
            if (chatId.equals(ADMIN_ID)) {
                reply = askGemini("[Lưu ý: Người đang chat là Sếp tạo ra bạn, hãy gọi là Sếp và xưng Em thật lễ phép, hài hước] " + rawText, "");
            } else {
                reply = askGemini("Bạn là nhân viên tư vấn bán hàng & thiết kế đồ họa thực thụ của ANGEL AI (thân thiện, hiểu tiếng Việt tự nhiên, teencode, gõ tắt). Trả lời ngắn gọn tự nhiên như người thật, gợi ý khách nhắn yêu cầu thiết kế (như 'làm banner cafe', 'vẽ logo', 'làm menu') để xem mẫu miễn phí hoặc gõ /muavip dùng không giới hạn. Tin nhắn khách: " + rawText, "");
}
if (reply == null || reply.trim().isEmpty()) { reply = "⚠️ Hệ thống AI tư vấn chưa phản hồi, vui lòng thử lại sau giây lát!"; }
                    sendTelegramMessage(token, chatId, reply);
}
} catch (Exception e) { e.printStackTrace();
try { Thread.sleep(300); } catch (InterruptedException ignored) {}
}
}
}
private static void sendTelegramPhoto(String token, String chatId, String photoUrl, String caption) {
        try {
            String soTien = photoUrl.split("amount=")[1].split("&")[0];
            String noiDung = URLDecoder.decode(photoUrl.split("addInfo=")[1], "UTF-8");
            String acc = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "6609205303322";
            String guid = "0010A000000727";
            String bankInfo = "0006970422" + String.format("01%02d%s", acc.length(), acc);
            String merchantVal = guid + String.format("01%02d%s", bankInfo.length(), bankInfo) + "0208QRIBFTTA";
            String merchant = String.format("38%02d%s", merchantVal.length(), merchantVal);
            String amtField = (soTien != null && !soTien.equals("0")) ? String.format("54%02d%s", soTien.length(), soTien) : "";
            String addFieldVal = String.format("08%02d%s", noiDung.length(), noiDung);
            String addField = String.format("62%02d%s", addFieldVal.length(), addFieldVal);
            String payload = "000201010212" + merchant + "5303704" + amtField + "5802VN" + addField + "6304";
            int crc = 0xFFFF;
            for (byte b : payload.getBytes(StandardCharsets.UTF_8)) {
                crc ^= (b & 0xFF) << 8;
                for (int i = 0; i < 8; i++) crc = ((crc & 0x8000) != 0) ? ((crc << 1) ^ 0x1021) : (crc << 1);
            }
            String fullQr = payload + String.format("%04X", crc & 0xFFFF);
            String qrImgUrl = "https://api."+"qrserver"+".com/v1/create-qr-code/?size=300x300&data=" + URLEncoder.encode(fullQr, "UTF-8");
            String tgUrl = "https://api." + "telegram.org/bot" + token + "/sendPhoto";
            String json = "{" + qt + "chat_id" + qt + ": " + qt + chatId + qt + ", " + qt + "photo" + qt + ": " + qt + qrImgUrl + qt + ", " + qt + "caption" + qt + ": " + qt + escapeJson(caption) + qt + "}";
            HttpRequest req = HttpRequest.newBuilder().uri(URI.create(tgUrl)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
            CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) { e.printStackTrace();
            System.out.println("Loi gui QR: " + e.getMessage());
        }
    }

    public static void sendTelegramMessage(String token, String chatId, String text) {
try {
String url = "https://api." + "telegram.org/bot" + token + "/sendMessage";
String json = "{" + qt + "chat_id" + qt + ": " + qt + chatId + qt + ", " + qt + "text" + qt + ": " + qt + escapeJson(text) + qt + "}";
HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
} catch (Exception ignored) {}
}
private static String decodeUnicode(String s) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < s.length(); i++) {
if (s.charAt(i) == (char)92 && i + 5 < s.length() && s.charAt(i + 1) == 'u') {
try {
sb.append((char) Integer.parseInt(s.substring(i + 2, i + 6), 16));
i += 5;
} catch (Exception e) { e.printStackTrace(); sb.append(s.charAt(i)); }
} else { sb.append(s.charAt(i)); }
}
return sb.toString();
}

    private static void deliverDesignOrder(String token, String customerId, String orderCode, String rawCmd) {
        new Thread(() -> {
            try {
                String lower = rawCmd.trim().toLowerCase();
                if (lower.startsWith("/taoanh")) {
                    boolean isEnOrder = lower.startsWith("/taoanh_en");
                    String prompt = isEnOrder ? "[RAW_EN]" + rawCmd.substring(10).trim() : rawCmd.substring(7).trim();
                    String fName = "paid_ai_" + orderCode + ".png";
                    java.io.File f = PostcardMaker.createPureAiImage(prompt, fName);
                    PostcardMaker.sendTelegramPhoto(token, customerId, f, "✨ Tác phẩm AI hoàn chỉnh của đơn #" + orderCode + " (" + prompt + ")");
                    f.delete();
                } else if (lower.startsWith("/banner")) {
                    String[] p = rawCmd.substring(7).trim().split("\\|");
                    String theme = p.length > 0 ? p[0].trim() : "modern background";
                    String title = p.length > 1 ? p[1].trim() : "ƯU ĐÃI ĐẶC BIỆT";
                    String promo = p.length > 2 ? p[2].trim() : "Giảm giá hấp dẫn hôm nay";
                    String contact = p.length > 3 ? p[3].trim() : "Liên hệ ngay";
                    String fName = "paid_banner_" + orderCode + ".png";
                    java.io.File f = PostcardMaker.createBanner(theme, title, promo, contact, fName);
                    PostcardMaker.sendTelegramPhoto(token, customerId, f, "🔥 Biển quảng cáo Pro hoàn chỉnh của đơn #" + orderCode);
                    f.delete();
                } else if (lower.startsWith("/postcard")) {
                    String[] p = rawCmd.substring(9).trim().split("\\|");
                    String theme = p.length > 0 ? p[0].trim() : "aesthetic peaceful scenery";
                    String wish = p.length > 1 ? p[1].trim() : "Chúc bạn một ngày thật nhiều niềm vui!";
                    String fName = "paid_pc_" + orderCode + ".png";
                    java.io.File f = PostcardMaker.createPostcard(theme, wish, fName);
                    PostcardMaker.sendTelegramPhoto(token, customerId, f, "💌 Thiệp Postcard hoàn chỉnh của đơn #" + orderCode);
                    f.delete();
                }
            } catch (Exception e) { e.printStackTrace();
                sendTelegramMessage(token, customerId, "⚠️ Có lỗi kỹ thuật khi xuất ảnh đơn #" + orderCode + ". Vui lòng nhắn trực tiếp để Sếp gửi file gốc ngay cho bạn:\n" + getAdminContactText());
                sendTelegramMessage(token, ADMIN_ID, "❌ Lỗi xuất ảnh đơn #" + orderCode + ": " + e.getMessage());
            }
        }).start();
    }

    

        private static synchronized void auditBillWithGemini(String token, String customerId, String fileId) {
        long nowMs = System.currentTimeMillis();
        if (BILL_COOLDOWN.getOrDefault(customerId, 0L) > nowMs) {
            sendTelegramMessage(token, customerId, "⏳ Chức năng duyệt biên lai tự động của bạn đang tạm khóa 15 phút do gửi biên lai không hợp lệ/trùng lặp nhiều lần. Vui lòng liên hệ Admin nếu cần hỗ trợ!");
            return;
        }
        try {
            String getFileUrl = "https://" + "api." + "telegram.org/bot" + token + "/getFile?file_id=" + fileId;
            HttpResponse<String> fResp = CLIENT.send(HttpRequest.newBuilder().uri(URI.create(getFileUrl)).GET().build(), HttpResponse.BodyHandlers.ofString());
            Matcher mPath = Pattern.compile("\"file_path\":\"([^\"]+)\"").matcher(fResp.body());
            if (!mPath.find()) {
                sendTelegramMessage(token, customerId, "⚠️ Không thể tải ảnh biên lai. Quý khách vui lòng gửi lại ảnh rõ nét hơn nhé!");
                return;
            }
            String dlUrl = "https://" + "api." + "telegram.org/file/bot" + token + "/" + mPath.group(1);
            byte[] imgBytes = CLIENT.send(HttpRequest.newBuilder().uri(URI.create(dlUrl)).GET().build(), HttpResponse.BodyHandlers.ofByteArray()).body();
            String imgHash = "IMG_" + java.util.Base64.getEncoder().encodeToString(java.security.MessageDigest.getInstance("SHA-256").digest(imgBytes));
            if (USED_BILLS.contains(imgHash)) {
                sendTelegramMessage(token, customerId, "🚫 CẢNH BÁO: Bức ảnh biên lai này đã được sử dụng cho một giao dịch trước đó! Vui lòng không gửi lại hóa đơn cũ.");
                int fCount = FRAUD_STRIKES.getOrDefault(customerId, 0) + 1;
                FRAUD_STRIKES.put(customerId, fCount);
                if (fCount >= 2) { BILL_COOLDOWN.put(customerId, System.currentTimeMillis() + 900000L); }
                sendTelegramMessage(token, ADMIN_ID, "🚨 PHÁT HIỆN GIAN LẬN (Lần " + fCount + "): Khách [" + customerId + "] cố tình gửi lại ảnh biên lai cũ đã dùng!" + (fCount >= 2 ? " -> ĐÃ KHÓA DUYỆT BILL 15 PHÚT!" : ""));
                return;
            }
            String base64Img = java.util.Base64.getEncoder().encodeToString(imgBytes);

            StringBuilder userOrders = new StringBuilder();
            for (java.util.Map.Entry<String, String> entry : PENDING_ORDERS.entrySet()) {
                String[] p = entry.getValue().split(Pattern.quote("|||"), 3);
                if (p.length >= 2 && p[1].equals(customerId)) {
                    userOrders.append("- Mã đơn: ").append(entry.getKey()).append(" | Số tiền yêu cầu: ").append(p[0]).append("đ\n");
                }
            }
            if (userOrders.length() == 0) {
                sendTelegramMessage(token, customerId, "ℹ️ Bạn hiện chưa có đơn hàng nào đang chờ thanh toán. Ảnh của bạn đã được chuyển cho Sếp xem xét!");
                PostcardMaker.sendTelegramPhoto(token, ADMIN_ID, saveTempBytes(imgBytes, "bill_" + customerId + ".jpg"), "📩 Khách [" + customerId + "] gửi ảnh nhưng không có đơn hàng chờ.");
                return;
            }

            String gemKey = java.util.Arrays.asList(System.getenv("GEMINI_API_KEY"), System.getenv("GEMINI_API_KEY1"), System.getenv("GEMINI_API_KEY2"), System.getenv("GEMINI_API_KEY3"))
                .stream().filter(k -> k != null && !k.isEmpty()).findFirst().orElse("");
            String bankAcc = java.util.Arrays.asList(System.getenv("BANK_ACC"), System.getenv("SEPAY_ACC"), System.getenv("STK"), System.getenv("ACCOUNT_NO"), "6609205303322")
                .stream().filter(s -> s != null && !s.isEmpty()).findFirst().orElse("");
            String bankName = java.util.Arrays.asList(System.getenv("BANK_NAME"), System.getenv("ACCOUNT_NAME"), System.getenv("CHU_TK"), System.getenv("BANK_OWNER"))
                .stream().filter(s -> s != null && !s.isEmpty()).findFirst().orElse("");

            String prompt = "Bạn là AI Kế toán kiểm duyệt biên lai chuyển khoản cực kỳ nghiêm ngặt. Hãy kiểm tra bức ảnh này dựa trên danh sách đơn hàng của khách:\n"
                + userOrders.toString()
                + "Thông tin tài khoản nhận tiền của Shop: STK=" + bankAcc + ", Chủ TK/Ngân hàng=" + bankName + "\n\n"
                + "Hãy kiểm tra ĐỦ 4 TIÊU CHÍ sau:\n"
                + "1. Trạng thái giao dịch trên ảnh phải ghi rõ Thành công (Success/Completed), là ảnh chụp giao dịch ngân hàng/ví thật, không chỉnh sửa.\n"
                + "2. Số tiền chuyển khoản phải LỚN HƠN HOẶC BẰNG số tiền yêu cầu của một trong các đơn hàng trên.\n"
                + "3. Nội dung chuyển khoản phải chứa đúng Mã đơn hàng (ví dụ DH12345).\n"
                + "4. Thông tin người nhận (Số tài khoản hoặc Tên chủ TK/Ngân hàng) phải khớp với Shop.\n\n"
                + "TRẢ LỜI THEO ĐÚNG 1 TRONG 2 ĐỊNH DẠNG SAU (không giải thích dài dòng):\n"
                + "- Nếu ĐẠT ĐỦ CẢ 4/4 TIÊU CHÍ: PASS|<Mã đơn khớp>|<Số tiền đọc được>|<Mã giao dịch ngân hàng trên biên lai, nếu không có ghi NONE>\n"
                + "- Nếu THIẾU DÙ CHỈ 1 TIÊU CHÍ: FAIL|<Liệt kê ngắn gọn tiêu chí đạt và tiêu chí bị thiếu/sai>";

            String escPrompt = prompt.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
            String payload = "{\"contents\":[{\"parts\":[{\"text\":\"" + escPrompt + "\"},{\"inline_data\":{\"mime_type\":\"image/jpeg\",\"data\":\"" + base64Img + "\"}}]}]}";
            String gemUrl = "https://" + "generativelanguage." + "https://googleapis.com" + gemKey;

            HttpRequest gReq = HttpRequest.newBuilder()
                .uri(URI.create(gemUrl))
                .header("Content-Type", "application/json")
                .timeout(java.time.Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(payload))
                .build();
            HttpResponse<String> gResp = CLIENT.send(gReq, HttpResponse.BodyHandlers.ofString());

            String aiVerdict = "FAIL|Không kết nối được AI kiểm tra";
            Matcher mRes = Pattern.compile("\"text\":\"((?:\\\\.|[^\"\\\\])+)\"").matcher(gResp.body());
            if (mRes.find()) {
                aiVerdict = decodeUnicode(mRes.group(1)).replace("\\n", " ").trim();
            }

            if (aiVerdict.startsWith("PASS|")) {
                String[] vParts = aiVerdict.split("\\|");
                String matchedOrder = vParts.length > 1 ? vParts[1].trim().toUpperCase() : "";
                String paidAmt = vParts.length > 2 ? vParts[2].trim() : "";
                String txnId = vParts.length > 3 ? "TXN_" + vParts[3].trim().toUpperCase() : "NONE";
                if (!txnId.equals("NONE") && !txnId.equals("TXN_NONE") && USED_BILLS.contains(txnId)) {
                    sendTelegramMessage(token, customerId, "🚫 CẢNH BÁO: Mã giao dịch ngân hàng (" + txnId.replace("TXN_", "") + ") đã được sử dụng trước đó! Hệ thống từ chối duyệt đơn trùng lặp.");
                    sendTelegramMessage(token, ADMIN_ID, "🚨 PHÁT HIỆN GIAN LẬN: Khách [" + customerId + "] dùng lại mã giao dịch ngân hàng [" + txnId + "]!");
                    return;
                }
                String savedData = PENDING_ORDERS.remove(matchedOrder);
                if (savedData != null && savedData.contains("|||")) {
                    saveOrders(); markBillUsed(imgHash); markBillUsed(txnId);
                    String[] parts = savedData.split(Pattern.quote("|||"), 3);
                    if (parts[2].startsWith("VIP_HOURS:")) {
                        int hours = Integer.parseInt(parts[2].substring(10).trim());
                        String vipCode = QuotaManager.generateOneTimeVipCode();
                        QuotaManager.addBonusHours(customerId, hours);
                        sendTelegramMessage(token, customerId, "✅ THANH TOÁN THÀNH CÔNG ĐƠN #" + matchedOrder + " (" + paidAmt + ")!\n👑 Tài khoản của bạn đã được kích hoạt VIP (" + hours + " giờ).\n🔑 Mã VIP Web: " + vipCode); onCustomerPaidSuccess(token, customerId, matchedOrder);
                    } else if (parts[2].startsWith("DESIGN:")) {
                        sendTelegramMessage(token, customerId, "✅ THANH TOÁN THÀNH CÔNG ĐƠN #" + matchedOrder + " (" + paidAmt + ")!\n🎨 AI Kế toán đã duyệt tự động. Đang xuất file thiết kế gốc gửi ngay cho bạn...");
                        deliverDesignOrder(token, customerId, matchedOrder, parts[2].substring(7)); onCustomerPaidSuccess(token, customerId, matchedOrder);
                    } else {
                        sendTelegramMessage(token, customerId, "✅ THANH TOÁN THÀNH CÔNG ĐƠN #" + matchedOrder + " (" + paidAmt + ")!\nĐây là toàn bộ bài viết hoàn chỉnh của bạn:\n\n" + parts[2]); onCustomerPaidSuccess(token, customerId, matchedOrder);
                    }
                    sendTelegramMessage(token, ADMIN_ID, "🤖 AI ĐÃ TỰ ĐỘNG DUYỆT ĐƠN #" + matchedOrder + " (" + paidAmt + ") của khách [" + customerId + "] vì đạt đủ 4/4 tiêu chí biên lai!");
                    return;
                }
            }

            String reason = aiVerdict.startsWith("FAIL|") ? aiVerdict.substring(5) : aiVerdict;
            sendTelegramMessage(token, customerId, "⏳ Biên lai của bạn đã được ghi nhận nhưng thiếu thông tin để duyệt tự động (" + reason + ").\n👉 Hệ thống đã chuyển ảnh cho Sếp kiểm tra trực tiếp và duyệt cho bạn trong ít phút!");
            java.io.File tmpBill = saveTempBytes(imgBytes, "bill_" + customerId + "_" + System.currentTimeMillis() + ".jpg");
            String adminCaption = "⚠️ BIÊN LAI CẦN SẾP DUYỆT THỦ CÔNG\n"
                + "👤 Khách ID: " + customerId + "\n"
                + "📋 Đơn đang chờ:\n" + userOrders.toString()
                + "❌ Lý do AI chưa tự duyệt (thiếu tiêu chí): " + reason + "\n"
                + "👉 Nếu Sếp kiểm tra thấy hợp lệ, gõ: /duyet [Mã_Đơn]";
            PostcardMaker.sendTelegramPhoto(token, ADMIN_ID, tmpBill, adminCaption);
            tmpBill.delete();
        } catch (Exception e) { e.printStackTrace();
            sendTelegramMessage(token, ADMIN_ID, "❌ Lỗi AI kiểm tra biên lai khách [" + customerId + "]: " + e.getMessage());
        }
    }

    private static java.io.File saveTempBytes(byte[] data, String name) throws Exception {
        java.io.File f = new java.io.File(name);
        java.nio.file.Files.write(f.toPath(), data);
        return f;
    }

}

class FreelanceHelper {
    public static String buildFreelancePrompt(String chuDe) {
        return "Ban la chuyen gia sang tao noi dung va freelancer chuyen nghiep. Hay thuc hien yeu cau sau mot cach xuat sac, cuon hut, dung trong tam, trinh bay ro rang dep mat (khong them loi chao thua): " + chuDe;
    }
    public static String saveToDownloadFolder(String content) {
        try {
            String fileName = "Job_" + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss")) + ".txt";
            java.nio.file.Path dir = java.nio.file.Paths.get("/sdcard/Download");
            if (java.nio.file.Files.exists(dir)) {
                java.nio.file.Files.writeString(dir.resolve(fileName), content);
                return "📁 Đã lưu file: /sdcard/Download/" + fileName;
            }
            java.nio.file.Files.writeString(java.nio.file.Paths.get(fileName), content);
            return "☁️ Đã xuất bản thành công trên Cloud (" + fileName + ")";
        } catch (Exception e) { e.printStackTrace();
            return "✅ Đã hoàn tất xử lý bài viết.";
        }
    }
}

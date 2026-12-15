with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

cb = cb.replace(
    'AutoTester.startDailyScheduler(botToken, ADMIN_ID);',
    'AutoTester.startDailyScheduler(botToken, ADMIN_ID);\n                DailyReport.start9PMScheduler(botToken, ADMIN_ID);',
    1
)

old_duyet_menu = 'adminCmds.put("/duyet", "Mở khóa giao bài cho khách");'
new_finance_menu = old_duyet_menu + '''
            adminCmds.put("/doanhthu", "Xem doanh thu hôm nay & lũy kế tháng");
            adminCmds.put("/no", "Xem danh sách khách đang nợ tiền");
            adminCmds.put("/dadat", "Xác nhận khách đã trả tiền (/dadat MÃ_ĐƠN)");'''

if 'adminCmds.put("/doanhthu"' not in cb:
    cb = cb.replace(old_duyet_menu, new_finance_menu, 1)

old_donhang_block = '''if (rawText.trim().equals("/donhang") && chatId.equals(ADMIN_ID)) {
                    if (PENDING_ORDERS.isEmpty()) {
                        sendTelegramMessage(token, ADMIN_ID, "📭 Hiện không có đơn hàng nào đang chờ thanh toán.");
                    } else {'''

new_donhang_and_finance = '''if (rawText.trim().equalsIgnoreCase("/doanhthu") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, RevenueManager.getRevenueReport());
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/no") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, DebtReminder.getAllDebtsSummary());
                    DebtReminder.checkAndRemindBoss(token, ADMIN_ID);
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/dadat") && chatId.equals(ADMIN_ID)) {
                    String[] parts = rawText.trim().split("\\\\s+");
                    if (parts.length < 2) {
                        sendTelegramMessage(token, ADMIN_ID, "⚠️ Cú pháp: `/dadat MÃ_ĐƠN` (VD: `/dadat DH12345`)");
                    } else {
                        sendTelegramMessage(token, ADMIN_ID, OrderManager.markAsPaid(parts[1]));
                    }
                    continue;
                }
                if (rawText.trim().equals("/donhang") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, OrderManager.getTodayOrdersSummary());
                    if (!PENDING_ORDERS.isEmpty()) {'''

if 'equalsIgnoreCase("/doanhthu")' not in cb:
    cb = cb.replace(old_donhang_block, new_donhang_and_finance, 1)

hook_intent = 'boolean isAnsweringClarification = ClarificationManager.isWaitingForAnswer(chatId);'
order_hook = '''String orderReply = OrderManager.processCustomerOrderMessage(chatId, "Khách_" + chatId, rawText);
                    if (orderReply != null) {
                        sendTelegramMessage(token, chatId, orderReply);
                        continue;
                    }
                    ''' + hook_intent

if "OrderManager.processCustomerOrderMessage" not in cb:
    cb = cb.replace(hook_intent, order_hook, 1)

cb = cb.replace(
    '• /donhang : Kiểm tra đơn hàng chờ duyệt',
    '• /donhang : Coi tất cả đơn hôm nay (chưa làm / chưa trả)\\n"\n            + "• /doanhthu : Coi doanh thu hôm nay & tháng này\\n"\n            + "• /no : Coi danh sách khách còn nợ\\n"\n            + "• /dadat MÃ_ĐƠN : Xác nhận khách đã chuyển khoản'
)

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)

print("✅ Đã nối trọn bộ Thu Ngân & Kế Toán vào ChatBot.java!")

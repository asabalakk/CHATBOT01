import shutil, re

shutil.copy("ChatBot.java", "ChatBot.java.bak")

with open("ChatBot.java", "r", encoding="utf-8") as f:
    code = f.read()

# 1. Thêm biến isPaused ngay dưới ADMIN_ID
if "boolean isPaused" not in code:
    code = re.sub(
        r'(private static final String ADMIN_ID[^\n]+)',
        r'\1\n    private static volatile boolean isPaused = false;',
        code, count=1
    )

# 2. Thêm 2 lệnh vào menu nút bấm riêng của ADMIN_ID
admin_cmd_snippet = '''
            String adminJson = "{\\"scope\\":{\\"type\\":\\"chat\\",\\"chat_id\\":" + ADMIN_ID + "},\\"commands\\":["
                + "{\\"command\\":\\"start\\",\\"description\\":\\"Mở bảng điều khiển Admin\\"},"
                + "{\\"command\\":\\"tamnghi\\",\\"description\\":\\"Tạm ngưng nhận khách mới\\"},"
                + "{\\"command\\":\\"tiepkhach\\",\\"description\\":\\"Mở lại chế độ tiếp khách\\"},"
                + "{\\"command\\":\\"donhang\\",\\"description\\":\\"Kiểm tra đơn hàng đang chờ\\"}"
                + "]}";
            java.net.http.HttpRequest adminReq = java.net.http.HttpRequest.newBuilder()
                .uri(java.net.URI.create("https://telegram.org" + botToken + "/setMyCommands"))
                .header("Content-Type", "application/json")
                .POST(java.net.http.HttpRequest.BodyPublishers.ofString(adminJson))
                .build();
            client.send(adminReq, java.net.http.HttpResponse.BodyHandlers.ofString());
'''

if "tamnghi" not in code:
    code = code.replace(
        'client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());',
        'client.send(req, java.net.http.HttpResponse.BodyHandlers.ofString());\n' + admin_cmd_snippet,
        1
    )

# 3. Chèn xử lý lệnh /tamnghi, /tiepkhach và chặn khách ngay trước lệnh /donhang
logic_snippet = '''if (rawText.trim().equalsIgnoreCase("/tamnghi") && chatId.equals(ADMIN_ID)) {
                    isPaused = true;
                    sendTelegramMessage(token, ADMIN_ID, "🔴 *ĐÃ BẬT CHẾ ĐỘ NGƯNG TIẾP KHÁCH!*\\nTừ giờ khách nhắn tin sẽ tự động nhận thông báo tạm nghỉ. Gõ /tiepkhach để mở lại.");
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/tiepkhach") && chatId.equals(ADMIN_ID)) {
                    isPaused = false;
                    sendTelegramMessage(token, ADMIN_ID, "🟢 *ĐÃ MỞ LẠI CHẾ ĐỘ TIẾP KHÁCH!*\\nHệ thống đã hoạt động và nhận đơn bình thường.");
                    continue;
                }
                if (isPaused && !chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, chatId, "⏳ *HỆ THỐNG TẠM NGHỈ TIẾP KHÁCH*\\nHiện tại shop đang quá tải đơn hoặc bảo trì hệ thống. Bạn vui lòng quay lại sau ít phút nhé! Cảm ơn bạn ❤️");
                    continue;
                }
                '''

if 'equalsIgnoreCase("/tamnghi")' not in code:
    code = code.replace(
        'if (rawText.trim().equals("/donhang") && chatId.equals(ADMIN_ID)) {',
        logic_snippet + 'if (rawText.trim().equals("/donhang") && chatId.equals(ADMIN_ID)) {',
        1
    )

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(code)

print("✅ Đã cập nhật ChatBot.java thành công! (File cũ đã lưu tại ChatBot.java.bak)")

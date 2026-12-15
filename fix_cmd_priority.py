with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

# Đảm bảo tất cả lệnh Admin mới được bắt ưu tiên ngay trước lệnh /tamnghi (cửa trên cùng của Admin)
target_top = 'if (rawText.trim().equalsIgnoreCase("/tamnghi") && chatId.equals(ADMIN_ID)) {'

priority_block = '''if (chatId.equals(ADMIN_ID)) {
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
                ''' + target_top

if 'cmdLower.equals("/test_dianguc")' not in cb:
    cb = cb.replace(target_top, priority_block, 1)
    with open("ChatBot.java", "w", encoding="utf-8") as f:
        f.write(cb)
    print("✅ Đã khóa ưu tiên 100% cho toàn bộ lệnh AutoTest Địa Ngục!")

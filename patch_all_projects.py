with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

cb = cb.replace(
    'DailyReport.start9PMScheduler(botToken, ADMIN_ID);',
    'DailyReport.start9PMScheduler(botToken, ADMIN_ID);\n                MarketingManager.start10AMScheduler(botToken, ADMIN_ID);\n                CustomerCare.start12PMScheduler(botToken, ADMIN_ID);\n                BackupManager.start11PMScheduler(botToken, ADMIN_ID);',
    1
)

old_dadat_menu = 'adminCmds.put("/dadat", "Xác nhận khách đã trả tiền (/dadat MÃ_ĐƠN)");'
new_4_menus = old_dadat_menu + '''
            adminCmds.put("/giap", "Kiểm tra Bộ Giáp Tường Lửa");
            adminCmds.put("/khoiphuc", "Khôi phục dữ liệu từ bản sao lưu");
            adminCmds.put("/dangbai", "Đăng bài Marketing mẫu ngay");
            adminCmds.put("/nhac", "Nhắn chăm sóc khách cũ 3 ngày");'''
if 'adminCmds.put("/giap"' not in cb:
    cb = cb.replace(old_dadat_menu, new_4_menus, 1)

hook_doanhthu = 'if (rawText.trim().equalsIgnoreCase("/doanhthu") && chatId.equals(ADMIN_ID)) {'
new_4_cmd_handlers = '''if (rawText.trim().equalsIgnoreCase("/giap") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, Firewall.getShieldReport());
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/khoiphuc") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, BackupManager.restoreLatestBackup());
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/dangbai") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, MarketingManager.publishPostNow(token, ADMIN_ID));
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/nhac") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, CustomerCare.sendCareMessageNow(token, ADMIN_ID));
                    continue;
                }
                ''' + hook_doanhthu
if 'equalsIgnoreCase("/giap")' not in cb:
    cb = cb.replace(hook_doanhthu, new_4_cmd_handlers, 1)

hook_paused = '''if (isPaused && !chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, chatId, "⏳ *HỆ THỐNG TẠM NGHỈ TIẾP KHÁCH*\\nHiện tại shop đang quá tải đơn hoặc bảo trì hệ thống. Bạn vui lòng quay lại sau ít phút nhé! Cảm ơn bạn ❤️");
                    continue;
                }'''
firewall_and_mkt_hook = hook_paused + '''
                String shieldBlock = Firewall.inspect(chatId, ADMIN_ID, rawText);
                if (shieldBlock != null) {
                    sendTelegramMessage(token, chatId, shieldBlock);
                    continue;
                }
                String mktCommentReply = MarketingManager.checkCommentReply(chatId, rawText);
                if (mktCommentReply != null) {
                    sendTelegramMessage(token, chatId, mktCommentReply);
                    continue;
                }'''
if 'Firewall.inspect' not in cb:
    cb = cb.replace(hook_paused, firewall_and_mkt_hook, 1)

cb = cb.replace(
    'PostcardMaker.sendTelegramPhoto(token, chatId, imgFile, "✨ Hoàn thành: " + slots.toSummaryVi());',
    'MarketingManager.saveBestArtwork(imgFile, slots.mainSubject);\n                            PostcardMaker.sendTelegramPhoto(token, chatId, imgFile, "✨ Hoàn thành: " + slots.toSummaryVi());',
    1
)

cb = cb.replace(
    '• /dadat MÃ_ĐƠN : Xác nhận khách đã chuyển khoản',
    '• /dadat MÃ_ĐƠN : Xác nhận khách đã chuyển khoản\\n"\n            + "• /giap : Coi Bộ Giáp Tường Lửa\\n"\n            + "• /khoiphuc : Khôi phục bản sao lưu\\n"\n            + "• /dangbai : Đăng bài Marketing ngay\\n"\n            + "• /nhac : Nhắn chăm sóc khách cũ'
)

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)
print("✅ Đã hợp nhất toàn bộ 5 Dự án thành công!")

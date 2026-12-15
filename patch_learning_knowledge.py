with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

cb = cb.replace(
    'BackupManager.start11PMScheduler(botToken, ADMIN_ID);',
    'BackupManager.start11PMScheduler(botToken, ADMIN_ID);\n                KnowledgeLearner.startNightlyLearningScheduler(botToken, ADMIN_ID);',
    1
)

old_nhac_menu = 'adminCmds.put("/nhac", "Nhắn chăm sóc khách cũ 3 ngày");'
new_5_menus = old_nhac_menu + '''
            adminCmds.put("/hocduoc", "Xem hôm nay Não Mẹ tự học được mấy từ mới");
            adminCmds.put("/quen", "Xóa từ bậy/từ sai khỏi trí nhớ (/quen từ)");
            adminCmds.put("/hoc", "Dạy kiến thức hoặc nạp file sách (/hoc nội_dung)");
            adminCmds.put("/hoi", "Hỏi đáp từ Thư Viện 4 ngăn (/hoi câu_hỏi)");
            adminCmds.put("/kienthuc", "Xem tổng số kiến thức trong 4 ngăn");'''

if 'adminCmds.put("/kienthuc"' not in cb:
    cb = cb.replace(old_nhac_menu, new_5_menus, 1)

hook_giap = 'if (rawText.trim().equalsIgnoreCase("/giap") && chatId.equals(ADMIN_ID)) {'
new_5_handlers = '''if (chatId.equals(ADMIN_ID) && LearningMemory.hasPendingConfirm()
                        && (rawText.trim().equalsIgnoreCase("ừ") || rawText.trim().equalsIgnoreCase("u")
                            || rawText.trim().equalsIgnoreCase("đúng") || rawText.trim().equalsIgnoreCase("ok"))) {
                    sendTelegramMessage(token, ADMIN_ID, LearningMemory.confirmAndSavePending());
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/hocduoc") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, LearningMemory.getTodayLearnedSummary());
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/quen") && chatId.equals(ADMIN_ID)) {
                    String w = rawText.trim().length() > 5 ? rawText.trim().substring(5).trim() : "";
                    sendTelegramMessage(token, ADMIN_ID, ForgetFilter.forgetWord(w));
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/hoc ") && chatId.equals(ADMIN_ID)) {
                    String content = rawText.trim().substring(5).trim();
                    sendTelegramMessage(token, ADMIN_ID, KnowledgeLearner.learnNewKnowledge(content));
                    continue;
                }
                if (rawText.trim().toLowerCase().startsWith("/hoi") && chatId.equals(ADMIN_ID)) {
                    String q = rawText.trim().length() > 4 ? rawText.trim().substring(4).trim() : "";
                    sendTelegramMessage(token, ADMIN_ID, KnowledgeAnswer.answerFromLibrary(q));
                    continue;
                }
                if (rawText.trim().equalsIgnoreCase("/kienthuc") && chatId.equals(ADMIN_ID)) {
                    sendTelegramMessage(token, ADMIN_ID, KnowledgeBase.getStatsSummary());
                    continue;
                }
                ''' + hook_giap

if 'equalsIgnoreCase("/kienthuc")' not in cb:
    cb = cb.replace(hook_giap, new_5_handlers, 1)

hook_order = 'String orderReply = OrderManager.processCustomerOrderMessage(chatId, "Khách_" + chatId, rawText);'
learning_and_sales_hook = '''AutoLearn.detectUnknownAndAskBoss(token, ADMIN_ID, "Khách_" + chatId, rawText);
                    String salesReply = KnowledgeAnswer.autoReplyCustomerSalesQuestion(rawText);
                    if (salesReply != null) {
                        sendTelegramMessage(token, chatId, salesReply);
                        continue;
                    }
                    ''' + hook_order

if "AutoLearn.detectUnknownAndAskBoss" not in cb:
    cb = cb.replace(hook_order, learning_and_sales_hook, 1)

cb = cb.replace(
    '• /nhac : Nhắn chăm sóc khách cũ',
    '• /nhac : Nhắn chăm sóc khách cũ\\n"\n            + "• /hocduoc : Coi hôm nay tự học được mấy từ mới\\n"\n            + "• /quen [từ] : Bắt bot quên từ bậy/từ sai\\n"\n            + "• /hoc [nội dung] : Dạy kiến thức mới vào thư viện\\n"\n            + "• /hoi [câu hỏi] : Hỏi đáp từ thư viện 4 ngăn\\n"\n            + "• /kienthuc : Coi tổng số kiến thức 4 ngăn'
)

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)

print("✅ Đã hợp nhất Dự án 6 & Dự án 7 vào ChatBot.java!")

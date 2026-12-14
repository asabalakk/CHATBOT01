with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

# 1. Nâng cấp nhánh callback_query SIGN_CONTRACT để tự động chạy lại lệnh khách vừa đặt (xuất thẳng QR ngay lập tức)
old_cb_sign = '''if ("SIGN_CONTRACT".equals(cbData)) {
                                    recordContractSign(uId);
                                    String tsNow = SIGNED_CONTRACTS.get(uId);
                                    sendTelegramMessage(token, uId, "✅ HỆ THỐNG ĐÃ GHI NHẬN XÁC NHẬN HỢP ĐỒNG!\\n• ID khách hàng: " + uId + "\\n• Thời gian ký xác nhận: " + tsNow + "\\n🔓 Cổng thanh toán QR của bạn đã được mở khóa! Vui lòng gõ lại lệnh đặt dịch vụ vừa rồi để nhận mã QR ngay nhé.");
                                    sendTelegramMessage(token, ADMIN_ID, "✍️ KHÁCH ĐÃ KÝ HỢP ĐỒNG: ID [" + uId + "] lúc " + tsNow);
                                }
                            }
                            continue;'''

new_cb_sign = '''if ("SIGN_CONTRACT".equals(cbData)) {
                                    recordContractSign(uId);
                                    String tsNow = SIGNED_CONTRACTS.get(uId);
                                    sendTelegramMessage(token, ADMIN_ID, "✍️ KHÁCH ĐÃ KÝ HỢP ĐỒNG: ID [" + uId + "] lúc " + tsNow);
                                    String savedCmd = PENDING_CONTRACT_CMD.remove(uId);
                                    if (savedCmd != null && !savedCmd.isEmpty()) {
                                        sendTelegramMessage(token, uId, "✅ ĐÃ XÁC NHẬN HỢP ĐỒNG (" + tsNow + ")! Đang xuất mã QR thanh toán cho yêu cầu của bạn...");
                                        chatId = uId;
                                        rawText = savedCmd;
                                    } else {
                                        sendTelegramMessage(token, uId, "✅ HỆ THỐNG ĐÃ GHI NHẬN XÁC NHẬN HỢP ĐỒNG!\\n• ID khách hàng: " + uId + "\\n• Thời gian ký xác nhận: " + tsNow + "\\n🔓 Cổng thanh toán QR của bạn đã được mở khóa!");
                                        continue;
                                    }
                                } else { continue; }
                            } else { continue; }'''

assert old_cb_sign in cb, "Khong tim thay khoi callback_query SIGN_CONTRACT!"
cb = cb.replace(old_cb_sign, new_cb_sign, 1)

# 2. Xóa tin nhắn chào mặc định bị nhảy kèm ở cuối khi khách bấm nút (nhánh callback_query không rơi xuống câu chào mặc định)
with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)
print("DA NANG CAP TU DONG XUAT MA QR NGAY SAU KHI BAM NUT DONG Y HOP DONG!")

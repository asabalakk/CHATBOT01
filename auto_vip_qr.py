with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

old_vip_block = '''String msg = "✅ ĐÃ TẠO ĐƠN MUA " + tenGoi.toUpperCase() + "\\n"
                    + "• Mã đơn hàng: " + maDon + "\\n"
                    + "• Số tiền: " + tien + "đ\\n\\n"
                    + "💳 BƯỚC THANH TOÁN:\\n"
                    + "1. Bấm lệnh /qr " + tien + " để lấy mã QR ngân hàng.\\n"
                    + "2. Khi chuyển khoản, ghi ĐÚNG nội dung: " + maDon + "\\n\\n"
                    + "📸 LƯU Ý: Quý khách chuyển khoản xong vui lòng CHỤP HÌNH BIÊN LAI gửi trực tiếp vào đây để Kế toán AI tự động duyệt và cấp mã VIP trong 3 giây!\\n⚠️ QUY ĐỊNH: Quý khách không làm theo đúng yêu cầu (chuyển khoản xong không chụp hình biên lai gửi vào đây để hệ thống kiểm tra) nếu phát sinh sự cố hoặc chậm trễ, bên chúng tôi hoàn toàn miễn trừ trách nhiệm! Sản phẩm số đã kích hoạt không hoàn tiền. Việc thanh toán đồng nghĩa Quý khách đã đồng ý điều khoản dịch vụ (/hopdong).";
                sendTelegramMessage(token, chatId, msg);'''

new_vip_block = '''String acc = System.getenv("BANK_ACC") != null ? System.getenv("BANK_ACC") : "";
                String bName = System.getenv("BANK_NAME") != null ? System.getenv("BANK_NAME") : "";
                String qrUrl = "https://" + "img." + "vietqr.io/image/VBA-" + acc + "-compact2.png?amount=" + tien + "&addInfo=" + maDon;
                String msg = "✅ ĐÃ TẠO ĐƠN MUA " + tenGoi.toUpperCase() + "\\n"
                    + "• Mã đơn hàng: " + maDon + "\\n"
                    + "• Số tiền: " + tien + "đ\\n"
                    + "• Nội dung CK bắt buộc: " + maDon + "\\n"
                    + (bName.isEmpty() ? "" : "• Chủ TK: " + bName + "\\n")
                    + "\\n📸 HƯỚNG DẪN: Quý khách chỉ cần quét mã QR trên để thanh toán, sau đó CHỤP HÌNH BIÊN LAI gửi thẳng vào khung chat này. AI Kế toán sẽ tự động kiểm duyệt 4 tiêu chí và CẤP QUYỀN VIP NGAY LẬP TỨC sau 3 giây!\\n⚠️ Lưu ý: Việc thanh toán đồng nghĩa Quý khách đã đồng ý điều khoản dịch vụ (/hopdong).";
                sendTelegramPhoto(token, chatId, qrUrl, msg);'''

assert old_vip_block in cb, "Khong tim thay khoi thong bao /datvip!"
cb = cb.replace(old_vip_block, new_vip_block, 1)

old_gem_vip = 'sendTelegramMessage(token, customerId, "✅ THANH TOÁN THÀNH CÔNG ĐƠN #" + matchedOrder + " (" + paidAmt + ")!\\n👑 Tài khoản của bạn đã được kích hoạt VIP (" + hours + " giờ).\\n🔑 Mã VIP Web: " + vipCode);'
new_gem_vip = old_gem_vip + ' onCustomerPaidSuccess(token, customerId, matchedOrder);'
if old_gem_vip in cb and new_gem_vip not in cb:
    cb = cb.replace(old_gem_vip, new_gem_vip, 1)

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)
print("DA TICH HOP TU DONG XUAT QR & CAP VIP TU DONG THANH CONG!")

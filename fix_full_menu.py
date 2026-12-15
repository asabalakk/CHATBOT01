import re

with open("ChatBot.java", "r", encoding="utf-8") as f:
    cb = f.read()

# 1. Thay thế toàn bộ hàm getFullAdminMenu() bằng bản đầy đủ 100% tất cả 7 Dự án
new_admin_menu_fn = '''public static String getFullAdminMenu() {
        return "👑 CHÀO SẾP! Bảng điều khiển Công Ty AI (Đầy đủ 7 Dự Án):\\n\\n"
             + "🏪 *1. QUẢN LÝ QUÁN & TIẾP KHÁCH:*\\n"
             + "• /tamnghi : Tạm ngưng nhận khách mới\\n"
             + "• /tiepkhach : Mở lại chế độ tiếp khách\\n\\n"
             + "💰 *2. THU NGÂN & KẾ TOÁN:*\\n"
             + "• /donhang : Coi tất cả đơn hôm nay (chưa làm/chưa trả)\\n"
             + "• /doanhthu : Coi doanh thu hôm nay & lũy kế tháng\\n"
             + "• /no : Coi danh sách khách đang nợ tiền\\n"
             + "• /dadat MÃ_ĐƠN : Xác nhận khách đã trả tiền\\n"
             + "• /duyet : Mở khóa giao bài gói VIP/SEO\\n"
             + "• /qr : Tạo mã QR thanh toán SePay\\n\\n"
             + "🧠 *3. NÃO MẸ TỰ HỌC & THƯ VIỆN 4 NGĂN:*\\n"
             + "• /kienthuc : Coi tổng số kiến thức 4 ngăn\\n"
             + "• /hoc [nội dung] : Dạy kiến thức mới hoặc nạp file .txt\\n"
             + "• /hoi [câu hỏi] : Hỏi đáp từ thư viện 4 ngăn\\n"
             + "• /hocduoc : Coi hôm nay tự học được mấy từ mới\\n"
             + "• /quen [từ] : Bắt bot quên từ bậy/từ sai\\n"
             + "• /themtu sai = đúng : Dạy từ điển Việt\\n"
             + "• /themtu_en vi = en : Dạy từ điển Anh / NE:chủ đề = cấm\\n"
             + "• /xemche | /xoache : Xem / Xóa góp ý khách chê\\n\\n"
             + "🛡️ *4. BẢO VỆ, SAO LƯU, MARKETING & CSKH:*\\n"
             + "• /giap : Coi Bộ Giáp Tường Lửa (spam/dụ bỏ luật)\\n"
             + "• /khoiphuc : Khôi phục bản sao lưu dữ liệu\\n"
             + "• /dangbai : Đăng bài Marketing ngay\\n"
             + "• /nhac : Nhắn chăm sóc khách cũ 3 ngày\\n\\n"
             + "🧪 *5. TỰ KIỂM THỬ (100 CÂU / 100 ĐIỂM):*\\n"
             + "• /autotest : Chạy tự test tổng hợp\\n"
             + "• /test_de | /test_thuong | /test_kho | /test_dianguc\\n\\n"
             + "⚙️ *6. CÔNG CỤ KHÁC:*\\n"
             + "• /job | /congty | /sankeo | /taoma | /day | /themlenh";
    }'''

cb = re.sub(r'public static String getFullAdminMenu\(\)\s*\{.*?\}', new_admin_menu_fn, cb, count=1, flags=re.DOTALL)

# 2. Đồng bộ lại nút Menu (≡) riêng cho ADMIN_ID (gọn chuẩn 22 lệnh điều hành để Telegram hiện nút Menu ngay)
old_admin_block = re.search(r'java\.util\.Map<String, String> adminCmds = new java\.util\.LinkedHashMap<>\(\);.*?adminJsonSb\.append\("\]\}"\);', cb, flags=re.DOTALL)
if old_admin_block:
    clean_admin_cmds = '''java.util.Map<String, String> adminCmds = new java.util.LinkedHashMap<>();
            adminCmds.put("/start", "Mở bảng điều khiển đầy đủ 7 Dự Án");
            adminCmds.put("/tamnghi", "Tạm ngưng nhận khách mới");
            adminCmds.put("/tiepkhach", "Mở lại chế độ tiếp khách");
            adminCmds.put("/donhang", "Coi sổ đơn hàng hôm nay");
            adminCmds.put("/doanhthu", "Coi doanh thu hôm nay & tháng này");
            adminCmds.put("/no", "Coi danh sách khách còn nợ");
            adminCmds.put("/dadat", "Xác nhận khách đã trả (/dadat MÃ_ĐƠN)");
            adminCmds.put("/giap", "Coi Bộ Giáp Tường Lửa");
            adminCmds.put("/khoiphuc", "Khôi phục dữ liệu từ bản sao lưu");
            adminCmds.put("/dangbai", "Đăng bài Marketing ngay");
            adminCmds.put("/nhac", "Nhắn chăm sóc khách cũ 3 ngày");
            adminCmds.put("/kienthuc", "Coi thư viện 4 ngăn kiến thức");
            adminCmds.put("/hoc", "Dạy kiến thức mới (/hoc nội_dung)");
            adminCmds.put("/hoi", "Hỏi đáp từ thư viện (/hoi câu_hỏi)");
            adminCmds.put("/hocduoc", "Coi hôm nay học được mấy từ mới");
            adminCmds.put("/quen", "Quên từ bậy/sai (/quen từ)");
            adminCmds.put("/themtu", "Dạy từ điển Việt (/themtu sai = đúng)");
            adminCmds.put("/themtu_en", "Dạy từ điển Anh (/themtu_en vi = en)");
            adminCmds.put("/xemche", "Xem 15 góp ý/câu chê gần nhất");
            adminCmds.put("/test_dianguc", "Chạy AutoTest Địa Ngục 100 câu");
            adminCmds.put("/duyet", "Mở khóa giao bài gói VIP/SEO");
            adminCmds.put("/themlenh", "Thêm lệnh mới tự động đồng bộ");

            StringBuilder adminJsonSb = new StringBuilder();
            adminJsonSb.append("{\\"scope\\":{\\"type\\":\\"chat\\",\\"chat_id\\":").append(ADMIN_ID).append("},\\"commands\\":[");
            boolean firstAdminCmd = true;
            for (java.util.Map.Entry<String, String> entry : adminCmds.entrySet()) {
                String cName = entry.getKey().replaceFirst("^/", "").toLowerCase();
                String cDesc = entry.getValue().replace("\\"", "'");
                if (!firstAdminCmd) adminJsonSb.append(",");
                adminJsonSb.append("{\\"command\\":\\"").append(cName).append("\\",\\"description\\":\\"").append(cDesc).append("\\"}");
                firstAdminCmd = false;
            }
            adminJsonSb.append("]}");'''
    cb = cb[:old_admin_block.start()] + clean_admin_cmds + cb[old_admin_block.end():]

with open("ChatBot.java", "w", encoding="utf-8") as f:
    f.write(cb)

print("✅ Đã cập nhật đầy đủ toàn bộ Menu Sếp cả trong /start lẫn nút Menu Telegram!")

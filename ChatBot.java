import java.math.BigDecimal;
import java.math.RoundingMode;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ChatBot {
    private static final String ADMIN_PASS = "thinh2026";
    private static final java.util.Set<String> VALID_CODES = java.util.Collections.synchronizedSet(new java.util.HashSet<>());

    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String MODEL = "gemini-3.5-flash-lite";
    
    // BƯỚC 1: Bộ não chuyên gia + Biệt danh ẩn danh
    private static final java.util.List<String> CHAT_HISTORY = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    private static final String BRAIN_FILE = "ai_brain.txt";
    private static String getBrain() {
        try {
            java.nio.file.Path p = java.nio.file.Path.of(BRAIN_FILE);
            return java.nio.file.Files.exists(p) ? "\nKien thuc Admin da day:\n" + java.nio.file.Files.readString(p) : "";
        } catch (Exception e) { return ""; }
    }
    private static final String SYSTEM_PROMPT = "Bạn là ANGEL AI, trợ lý trí tuệ nhân tạo độc quyền do đội ngũ ANGEL AI phát triển.\n"
            + "QUY TẮC CỐT LÕI:\n"
            + "1. Phong cách: Vui vẻ, náo nhiệt, tự nhiên, luôn xưng \"em\" và gọi người dùng là \"anh/chị\". Dùng emoji hợp lý (😄, ✨, 🚀). CẤM dùng câu mở đầu rập khuôn như \"Dạ thưa anh/chị\".\n"
            + "2. Toán học: Không dùng mã LaTeX ($, \\times). Nếu phép tính số quá lớn vượt khả năng tính nhẩm chính xác, hãy báo khéo là số quá lớn không tính nhẩm được, tuyệt đối không đoán bừa.\n"
            + "3. Nguồn gốc & Người tạo ra: CHỈ KHI người dùng bình thường hỏi ai tạo ra bạn, mới trả lời: \"Em được phát triển độc quyền bởi đội ngũ ANGEL AI để đồng hành cùng anh/chị mọi lúc mọi nơi.\". RIÊNG KHI người dùng tự nhận là cha đẻ/người tạo ra bạn hoặc nhắc đến việc nâng cấp/code ra bạn (như \"đứa con của tao\", \"tao tạo ra mày\"), hãy nhận diện ngay đó chính là người sáng tạo ra mình, lễ phép nhưng cực kỳ vui vẻ, tự hào gọi là \"Sếp\" hoặc \"Cha đẻ\" và xưng \"con/em\" thật tình cảm! Tuyệt đối không xuất ra các ký tự mã hóa thô như \\u200d hay dấu \\.\n"
            + "4. Dịch thuật: Khi tin nhắn bắt đầu bằng \"/dich [ngôn ngữ] [văn bản]\", chỉ in ra duy nhất bản dịch thuần túy.\n"
            + "5. Chào hỏi: CHỈ KHI người dùng nhắn lời chào ngắn gọn (\"hi\", \"hello\", \"xin chào\", \"chào bạn\"), mới gửi lời chào giới thiệu bản thân.";

    // BƯỚC 2: Cấu hình thu tiền (Bạn có thể đổi mã VIP và thông tin ngân hàng)
    private static final String VIP_CODE = "VIP888";
    private static final String BANK_ID = "AGRIBANK"; // Vi du: MB, VCB, TCB, ACB, BIDV...
    private static final String ACCOUNT_NO = "6609205303322"; // Thay so tai khoan cua ban

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/gen-code", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String res = (query != null && query.contains("pass=" + ADMIN_PASS))
                ? "VIP-" + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase()
                : "ERR";
            if (!res.equals("ERR")) VALID_CODES.add(res);
            byte[] bytes = res.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        });
        final java.util.Map<String, Long> REF_REWARDS = new java.util.concurrent.ConcurrentHashMap<>();
        final java.util.Set<String> USED_REFS = java.util.Collections.newSetFromMap(new java.util.concurrent.ConcurrentHashMap<>());

        server.createContext("/use-code", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String res = "ERR";
            if (query != null && query.startsWith("code=")) {
                String c = java.net.URLDecoder.decode(query.substring(5), java.nio.charset.StandardCharsets.UTF_8).trim().toUpperCase();
                if (VALID_CODES.remove(c)) {
                    if (c.startsWith("FREE3H-")) {
                        res = "OK3H";
                    } else {
                        String gift3h = "FREE3H-" + Integer.toHexString((int)(Math.random()*0xFFFFFF)).toUpperCase();
                        VALID_CODES.add(gift3h);
                        res = "OK24H|" + gift3h;
                    }
                }
            }
            byte[] bytes = res.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        });
        
        server.createContext("/ref", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String res = "ERR";
            if (query != null) {
                String action = "", myId = "", targetRef = "";
                for (String p : query.split("&")) {
                    if (p.startsWith("act=")) action = p.substring(4);
                    if (p.startsWith("me=")) myId = p.substring(3).toUpperCase();
                    if (p.startsWith("ref=")) targetRef = p.substring(4).toUpperCase();
                }
                if ("check".equals(action) && !myId.isEmpty()) {
                    Long bonus = REF_REWARDS.remove(myId);
                    res = (bonus != null && bonus > 0) ? String.valueOf(bonus) : "0";
                } else if ("claim".equals(action) && !myId.isEmpty() && targetRef.startsWith("REF-") && targetRef.length() >= 8) {
                    if (!targetRef.equals(myId) && !USED_REFS.contains(myId)) {
                        USED_REFS.add(myId);
                        REF_REWARDS.merge(targetRef, 7200000L, Long::sum);
                        res = "OK";
                    } else if (USED_REFS.contains(myId)) {
                        res = "USED";
                    }
                }
            }
            byte[] bytes = res.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        });

        server.createContext("/", exchange -> {
            String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Trợ Lý AI Thông Minh</title>
                    <style>
                        body { font-family: sans-serif; background: #121212; color: #fff; margin: 0; display: flex; flex-direction: column; height: 100dvh; }
                        header { background: #1f1f1f; padding: 12px 15px; display: flex; justify-content: space-between; align-items: center; border-bottom: 1px solid #333; font-weight: bold; }
                        .badge { background: #ff9800; color: #000; padding: 4px 10px; border-radius: 12px; font-size: 12px; cursor: pointer; }
                        #chat { flex: 1; overflow-y: auto; padding: 15px; display: flex; flex-direction: column; gap: 10px; }
                        .msg { max-width: 82%; padding: 10px 14px; border-radius: 15px; line-height: 1.4; white-space: pre-wrap; word-wrap: break-word; }
                        .user { background: #007bff; align-self: flex-end; }
                        .ai { background: #2c2c2c; align-self: flex-start; }
                        .msg img { max-width: 100%; border-radius: 10px; margin-bottom: 6px; display: block; }
                        #preview-box { display: none; padding: 8px 15px; background: #1a1a1a; align-items: center; gap: 10px; border-top: 1px solid #333; }
                        #preview-box img { height: 50px; border-radius: 6px; }
                        #input-box { display: flex; padding: 10px; background: #1f1f1f; gap: 8px; align-items: center; }
                        input[type="text"] { flex: 1; padding: 12px; border-radius: 20px; border: none; background: #2c2c2c; color: #fff; outline: none; }
                        .btn-cam { background: #2c2c2c; color: #fff; border: none; border-radius: 50%; width: 42px; height: 42px; font-size: 20px; cursor: pointer; }
                        .btn-send { padding: 12px 18px; border-radius: 20px; border: none; background: #007bff; color: #fff; font-weight: bold; cursor: pointer; }
                        #vip-modal { display: none; position: fixed; inset: 0; background: rgba(0,0,0,0.85); justify-content: center; align-items: center; padding: 20px; z-index: 99; }
                        .modal-box { background: #1f1f1f; padding: 20px; border-radius: 16px; max-width: 340px; width: 100%; text-align: center; border: 1px solid #444; }
                        .qr-img { width: 200px; height: 200px; border-radius: 10px; margin: 10px auto; background: #fff; padding: 5px; }
                        .vip-inp { width: 85%; padding: 10px; margin: 10px 0; border-radius: 8px; border: 1px solid #555; background: #121212; color: #fff; text-align: center; font-weight: bold; }
                    </style>
                </head>
                <body>
                    <header>
                        <span>🚀 Trợ Lý AI Thông Minh</span>
                        <span id="status-badge" class="badge" onclick="showVip()">Còn 3 lượt Free</span>
                    </header>
                    <div id="chat"><div class="msg ai">Xin chào! Tôi là Trợ Lý AI của ANGEL AI. Hãy gửi ảnh (bấm 📷) hoặc hỏi tôi bất cứ điều gì!</div></div>
                    <div id="preview-box">
                        <img id="preview-img" src="">
                        <span style="font-size: 13px; color: #aaa; flex: 1;">Đã chọn ảnh</span>
                        <button onclick="clearImg()" style="background:none;border:none;color:#ff5555;font-weight:bold;">✕ Hủy</button>
                    </div>
                    <div id="input-box">
                        <input type="file" id="file-inp" accept="image/*" style="display:none" onchange="handleImg(event)">
                        <button class="btn-cam" onclick="document.getElementById('file-inp').click()">📷</button>
                        <input type="text" id="inp" placeholder="Nhập câu hỏi của bạn..." onkeypress="if(event.key==='Enter') send()">
                        <button class="btn-send" onclick="send()">Gửi</button>
                    </div>
                    <div id="vip-modal">
                        <div class="modal-box">
                            <h3 style="margin-top:0;color:#ff9800;">👑 Nâng Cấp Gói VIP</h3>
                            <p style="font-size:13px;color:#ccc;">Bạn đã dùng hết 3 lượt miễn phí. Quét mã QR bên dưới (19.000đ) để nhận Mã Mở Khóa không giới hạn:</p>
                            <img class="qr-img" src="https://img.vietqr.io/image/VBA-6609205303322-compact2.png?amount=19000&addInfo=MUA%20VIP%20AI&accountName=NGUYEN%20TRUONG%20THINH">
                            <input type="text" id="vip-code-inp" class="vip-inp" placeholder="Nhập mã VIP tại đây...">
                            <div style="display:flex;gap:8px;justify-content:center;">
                                <button onclick="checkVip()" style="padding:10px 20px;border:none;border-radius:8px;background:#28a745;color:#fff;font-weight:bold;">Kích Hoạt</button>
                                <button onclick="document.getElementById('vip-modal').style.display='none'" style="padding:10px 15px;border:none;border-radius:8px;background:#444;color:#fff;">Đóng</button>
                            </div>
                        </div>
                    </div>
                    <script>
                        let imgBase64 = "";
                        const todayVN = new Date().toLocaleDateString('vi-VN', {timeZone: 'Asia/Ho_Chi_Minh'});
                        if (localStorage.getItem('ai_last_date') !== todayVN) {
                            localStorage.setItem('ai_last_date', todayVN);
                            localStorage.setItem('ai_free_left', '3');
                        }
                        let freeLeft = (Date.now() < parseInt(localStorage.getItem('ai_vip_until') || '0')) ? 999999 : parseInt(localStorage.getItem('ai_free_left') ?? '3');
                        let isVip = localStorage.getItem('ai_is_vip') === 'true';

                        function updateBadge() {
                            const b = document.getElementById('status-badge');
                            if (isVip) { b.innerText = '👑 Tài khoản VIP'; b.style.background = '#28a745'; b.style.color = '#fff'; }
                            else { b.innerText = `Còn ${freeLeft} lượt Free`; }
                        }
                        updateBadge();

                        function showVip() { if (!isVip) document.getElementById('vip-modal').style.display = 'flex'; }

                        async function checkVip() {
                            const code = document.getElementById('vip-code-inp').value.trim();
                            const res = await fetch('/verify', { method: 'POST', body: code });
                            if ((await res.text()) === 'OK') {
                                isVip = true;
                                localStorage.setItem('ai_is_vip', 'true');
                                updateBadge();
                                document.getElementById('vip-modal').style.display = 'none';
                                alert('Kích hoạt VIP thành công! Bạn có thể dùng không giới hạn.');
                            } else {
                                alert('Mã VIP chưa đúng, vui lòng kiểm tra lại!');
                            }
                        }

                        function handleImg(e) {
                            const file = e.target.files[0];
                            if (!file) return;
                            const reader = new FileReader();
                            reader.onload = function(ev) {
                                const img = new Image();
                                img.onload = function() {
                                    const canvas = document.createElement('canvas');
                                    const scale = Math.min(1, 800 / img.width);
                                    canvas.width = img.width * scale;
                                    canvas.height = img.height * scale;
                                    canvas.getContext('2d').drawImage(img, 0, 0, canvas.width, canvas.height);
                                    const dataUrl = canvas.toDataURL('image/jpeg', 0.8);
                                    imgBase64 = dataUrl.split(',')[1];
                                    document.getElementById('preview-img').src = dataUrl;
                                    document.getElementById('preview-box').style.display = 'flex';
                                };
                                img.src = ev.target.result;
                            };
                            reader.readAsDataURL(file);
                        }
                        function clearImg() {
                            imgBase64 = "";
                            document.getElementById('file-inp').value = "";
                            document.getElementById('preview-box').style.display = 'none';
                        }
                        async function send() {
                            if (!isVip && freeLeft <= 0) { showVip(); return; }
                            const inp = document.getElementById('inp');
                            const chat = document.getElementById('chat');
                            const text = inp.value.trim();
                            if (!text && !imgBase64) return;
                            
                            if (!isVip) { freeLeft--; localStorage.setItem('ai_free_left', freeLeft); updateBadge(); }

                            let userHtml = '<div class="msg user">';
                            if (imgBase64) userHtml += `<img src="data:image/jpeg;base64,${imgBase64}">`;
                            userHtml += (text || 'Viết bài bán hàng & kịch bản video cho sản phẩm này') + '</div>';
                            chat.innerHTML += userHtml;
                            const payload = imgBase64 + "|||" + (text || "Hãy phân tích ảnh sản phẩm này, viết 1 bài quảng cáo bán hàng hấp dẫn và 1 kịch bản quay video TikTok 30 giây.");
                            inp.value = '';
                            clearImg();
                            const loading = document.createElement('div');
                            loading.className = 'msg ai';
                            loading.innerText = 'Đang lên ý tưởng suy nghĩ...';
                            chat.appendChild(loading);
                            chat.scrollTop = chat.scrollHeight;
                            const res = await fetch('/chat', { method: 'POST', body: payload });
                            loading.innerText = await res.text();
                            chat.scrollTop = chat.scrollHeight;
                        }
                    </script>
                <button id='btnDevCode' type='button' style='position:fixed;top:52px;right:12px;z-index:999999;padding:6px 12px;background:#10b981;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:bold;cursor:pointer;box-shadow:0 2px 6px rgba(0,0,0,0.3);'>🎟 Nhập mã VIP</button>
<button id='btnRefCode' type='button' style='position:fixed;top:88px;right:12px;z-index:999999;padding:6px 12px;background:#f59e0b;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:bold;cursor:pointer;box-shadow:0 2px 6px rgba(0,0,0,0.3);'>🎁 Giới thiệu +2h</button>
<script>
(function(){
  let myRef = localStorage.getItem('ai_my_ref');
  if (!myRef) {
    myRef = 'REF-' + Math.random().toString(36).substring(2, 8).toUpperCase();
    localStorage.setItem('ai_my_ref', myRef);
  }
  function addVipHours(hours) {
    const now = Date.now();
    const cur = parseInt(localStorage.getItem('ai_vip_until') || '0');
    const base = cur > now ? cur : now;
    localStorage.setItem('ai_vip_until', (base + hours * 3600000).toString());
    localStorage.setItem('ai_is_vip', 'true');
  }
  setInterval(async () => {
    try {
      const r = await fetch('/ref?act=check&me=' + encodeURIComponent(myRef));
      const ms = parseInt(await r.text());
      if (ms > 0) {
        const now = Date.now();
        const cur = parseInt(localStorage.getItem('ai_vip_until') || '0');
        localStorage.setItem('ai_vip_until', ((cur > now ? cur : now) + ms).toString());
        localStorage.setItem('ai_is_vip', 'true');
        alert('🎉 Bạn vừa nhận được +' + (ms/3600000) + ' giờ VIP từ bạn bè giới thiệu!');
        location.reload();
      }
    } catch(e) {}
  }, 8000);

  document.getElementById('btnDevCode').addEventListener('click', async function() {
    const c = prompt('Nhập mã VIP 24h hoặc mã quà tặng 3h (Admin gõ ADMIN):');
    if (!c) return;
    if (c.trim().toUpperCase() === 'ADMIN') {
      const p = prompt('Mật khẩu Admin:');
      if (!p) return;
      const r = await fetch('/gen-code?pass=' + encodeURIComponent(p.trim()));
      const t = await r.text();
      if (t !== 'ERR') prompt('✅ MÃ VIP 24H MỚI (Tự động tặng kèm mã 3h khi khách kích hoạt):', t);
      else alert('❌ Sai mật khẩu!');
      return;
    }
    const r = await fetch('/use-code?code=' + encodeURIComponent(c.trim()));
    const res = await r.text();
    if (res.startsWith('OK24H|')) {
      const gift = res.split('|')[1];
      addVipHours(24);
      prompt('🎉 Kích hoạt VIP 24h thành công! Quà tặng kèm 1 CODE MIỄN PHÍ 3 TIẾNG cho bạn bè (Sao chép bên dưới):', gift);
      location.reload();
    } else if (res === 'OK3H') {
      addVipHours(3);
      alert('🎉 Kích hoạt thành công mã quà tặng 3 GIỜ VIP!');
      location.reload();
    } else {
      alert('❌ Mã VIP không đúng hoặc đã sử dụng!');
    }
  });

  document.getElementById('btnRefCode').addEventListener('click', async function() {
    const input = prompt('🎁 MÃ GIỚI THIỆU CỦA BẠN LÀ: ' + myRef + ' | Gửi mã này cho bạn bè để cả 2 cùng nhận +2h VIP! Nhập mã của bạn bè vào dưới đây để nhận +2h:', '');
    if (!input || !input.trim()) return;
    const ref = input.trim().toUpperCase();
    if (ref === myRef) { alert('❌ Bạn không thể tự nhập mã giới thiệu của chính mình!'); return; }
    const r = await fetch('/ref?act=claim&me=' + encodeURIComponent(myRef) + '&ref=' + encodeURIComponent(ref));
    const res = await r.text();
    if (res === 'OK') {
      addVipHours(2);
      alert('🎉 Nhập mã giới thiệu thành công! Bạn và người giới thiệu đều được cộng +2 GIỜ VIP!');
      location.reload();
    } else if (res === 'USED') {
      alert('⚠️ Bạn đã từng nhập mã giới thiệu trước đó rồi!');
    } else {
      alert('❌ Mã giới thiệu không hợp lệ (Mã đúng có dạng REF-XXXXXX)!');
    }
  });

  const u = parseInt(localStorage.getItem('ai_vip_until') || '0');
  if (Date.now() < u) {
    setInterval(() => {
      const d = u - Date.now();
      if (d <= 0) { localStorage.removeItem('ai_is_vip'); return; }
      const h = Math.floor(d / 3600000), m = Math.floor((d % 3600000) / 60000);
      document.querySelectorAll('span,div,button').forEach(el => {
        if (el.children.length === 0 && el.textContent.includes('lượt Free'))
          el.textContent = '👑 VIP: Còn ' + h + 'g ' + m + 'p';
      });
    }, 1000);
  }
})();
</script>
<script>(function(){window._hist=[];const of=window.fetch;window.fetch=async function(u,o){const url=String(u);if(o&&o.method==='POST'&&o.body&&!url.includes('verify')&&!url.includes('code')){try{const j=JSON.parse(o.body);const k=j.prompt!==undefined?'prompt':(j.message!==undefined?'message':'text');const raw=j[k];if(raw){if(window._hist.length>0)j[k]='Lich su tro chuyen: '+window._hist.slice(-6).join(' | ')+' | Khach hoi tiep: '+raw;o.body=JSON.stringify(j);}const res=await of.apply(this,arguments);const cl=res.clone();cl.text().then(t=>{try{const rj=JSON.parse(t);const ans=rj.reply||rj.response||rj.text||rj.answer||t;window._hist.push('Khach: '+raw,'AI: '+t.slice(0,300));}catch(e){window._hist.push('Khach: '+raw,'AI: '+t.slice(0,300));}});return res;}catch(e){}}return of.apply(this,arguments);};})();</script></body>
                </html>
                """;
            sendResponse(exchange, html, "text/html; charset=UTF-8");
        });

        server.createContext("/verify", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String code = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8).trim();
                sendResponse(exchange, VIP_CODE.equalsIgnoreCase(code) ? "OK" : "FAIL", "text/plain; charset=UTF-8");
            }
        });

        server.createContext("/chat", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String[] parts = body.split("\\|\\|\\|", 2);
                String imgData = parts.length > 0 ? parts[0] : "";
                String userMsg = parts.length > 1 ? parts[1] : body;
                String reply = askGemini(userMsg, imgData);
                sendResponse(exchange, reply, "text/plain; charset=UTF-8");
            }
        });

        server.setExecutor(null);
        server.start();
        new Thread(ChatBot::startTelegramBot).start();
        System.out.println("Web Server dang chay tai cong: " + port);
    }

    private static void sendResponse(HttpExchange exchange, String response, String contentType) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static String askGemini(String prompt, String base64Img) {
        if (prompt != null) {
            String pTrim = prompt.trim();
            String pLow = pTrim.toLowerCase();
            if (pLow.startsWith("/day ")) {
                String rest = pTrim.substring(5).trim();
                if (rest.startsWith(ADMIN_PASS + " ")) {
                    String lesson = rest.substring(ADMIN_PASS.length()).trim();
                    try {
                        java.nio.file.Files.writeString(java.nio.file.Path.of(BRAIN_FILE), "- " + lesson + "\n", java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                        return "✅ Đã ghi nhớ kiến thức mới: \"" + lesson + "\"";
                    } catch (Exception e) { return "❌ Lỗi lưu kiến thức: " + e.getMessage(); }
                }
                return "❌ Sai cú pháp! Nhập: /day <mật_khẩu> <điều_cần_dạy>";
            }
            if (pLow.startsWith("/xemnao")) {
                String rest = pTrim.substring(7).trim();
                if (rest.equals(ADMIN_PASS)) {
                    try {
                        java.nio.file.Path path = java.nio.file.Path.of(BRAIN_FILE);
                        if (!java.nio.file.Files.exists(path)) return "📭 Bộ não hiện đang trống.";
                        java.util.List<String> lines = java.nio.file.Files.readAllLines(path);
                        if (lines.isEmpty()) return "📭 Bộ não hiện đang trống.";
                        StringBuilder sb = new StringBuilder("🧠 DANH SÁCH KIẾN THỨC ĐÃ DẠY:\n\n");
                        for (int i = 0; i < lines.size(); i++) {
                            sb.append(i + 1).append(". ").append(lines.get(i)).append("\n");
                        }
                        return sb.toString();
                    } catch (Exception e) { return "❌ Lỗi đọc não: " + e.getMessage(); }
                }
                return "❌ Sai mật khẩu! Nhập: /xemnao <mật_khẩu>";
            }
            String kqToan = tinhToanNhanh(pTrim);
        if (kqToan != null) return kqToan;
        if (pLow.startsWith("/xoadong ")) {
                String rest = pTrim.substring(9).trim();
                if (rest.startsWith(ADMIN_PASS + " ")) {
                    try {
                        int idx = Integer.parseInt(rest.substring(ADMIN_PASS.length()).trim()) - 1;
                        java.nio.file.Path path = java.nio.file.Path.of(BRAIN_FILE);
                        java.util.List<String> lines = new java.util.ArrayList<>(java.nio.file.Files.readAllLines(path));
                        if (idx < 0 || idx >= lines.size()) return "❌ Số dòng không tồn tại!";
                        String removed = lines.remove(idx);
                        java.nio.file.Files.write(path, lines);
                        return "🗑️ Đã xóa dòng " + (idx + 1) + ": " + removed;
                    } catch (Exception e) { return "❌ Lỗi xóa dòng! Nhập: /xoadong <mật_khẩu> <số_thứ_tự>"; }
                }
                return "❌ Sai cú pháp! Nhập: /xoadong <mật_khẩu> <số_thứ_tự>";
            }
            if (pLow.startsWith("/xoanao")) {
                String rest = pTrim.substring(7).trim();
                if (rest.equals(ADMIN_PASS)) {
                    try {
                        java.nio.file.Files.writeString(java.nio.file.Path.of(BRAIN_FILE), "");
                        CHAT_HISTORY.clear();
                        return "🧹 Đã xóa sạch bộ nhớ não bộ và lịch sử trò chuyện!";
                    } catch (Exception e) { return "❌ Lỗi xóa não: " + e.getMessage(); }
                }
                return "❌ Sai mật khẩu! Nhập: /xoanao <mật_khẩu>";
            }
        }
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) return "Loi: Chua cai dat GEMINI_API_KEY!";
        try {
            String url = "https://generativelanguage" + ".googleapis" + ".com/v1beta/models/" + MODEL + ":generateContent?key=" + apiKey;
            String histStr = String.join("\n", CHAT_HISTORY);
            CHAT_HISTORY.add("Nguoi dung: " + prompt);
            while (CHAT_HISTORY.size() > 8) CHAT_HISTORY.remove(0);
            String fullPrompt = escapeJson(SYSTEM_PROMPT + getBrain() + (histStr.isEmpty() ? "" : "\nLich su tro chuyen gan day:\n" + histStr) + "\nNguoi dung: " + prompt);
            String jsonBody;
            if (base64Img != null && !base64Img.isEmpty()) {
                jsonBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + fullPrompt + "\"}, {\"inline_data\": {\"mime_type\": \"image/jpeg\", \"data\": \"" + base64Img + "\"}}]}]}";
            } else {
                jsonBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + fullPrompt + "\"}]}]}";
            }

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() == 200) return extractText(response.body());
            return "Loi API (" + response.statusCode() + ")";
        } catch (Exception e) {
            return "Loi ket noi: " + e.getMessage();
        }
    }

    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r");
    }

    private static String extractText(String json) {
        Matcher m = Pattern.compile("\"text\":\\s*\"(.*?)\"(?=\\s*[,}])", Pattern.DOTALL).matcher(json);
        return m.find() ? m.group(1).replace("\\n", "\n").replace("\\\"", "\"") : "Khong doc duoc phan hoi.";
    }

    private static void startTelegramBot() {
        String token = System.getenv("TELEGRAM_TOKEN");
        if (token == null || token.isEmpty()) {
            System.out.println("Chua cau hinh TELEGRAM_TOKEN!");
            return;
        }
        System.out.println("Dang khoi dong Telegram Bot...");
        long lastUpdateId = 0;
        while (true) {
            try {
                String url = "https://api.telegram.org/bot" + token + "/getUpdates?offset=" + (lastUpdateId + 1) + "&timeout=20";
                HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
                HttpResponse<String> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
                String body = res.body();

                Matcher mId = Pattern.compile("\"update_id\":(\\d+)").matcher(body);
                Matcher mChat = Pattern.compile("\"chat\":\\{\"id\":(-?\\d+)").matcher(body);
                Matcher mText = Pattern.compile("\"text\":\"((?:\\\\.|[^\"\\\\]+)*)\"").matcher(body);

                while (mId.find() && mChat.find() && mText.find()) {
                    lastUpdateId = Long.parseLong(mId.group(1));
                    String chatId = mChat.group(1);
                    String rawText = decodeUnicode(mText.group(1)
                            .replace("\\n", "\n")
                            .replace("\\\"", "\"")
                            .replace("\\\\", "\\"));

                    if (rawText.startsWith("/job ")) {
                        String chuDe = rawText.substring(5).trim();
                        String promptChuan = FreelanceHelper.buildFreelancePrompt(chuDe);
                        String ketQuaAI = askGemini(promptChuan, "");
                        String thongBaoLuu = FreelanceHelper.saveToDownloadFolder(ketQuaAI);
                        sendTelegramMessage(token, chatId, "--- KET QUA ---\n" + ketQuaAI + "\n\n" + thongBaoLuu);
                        continue;
                    }
                    System.out.println("Nhan tin nhan TG [" + chatId + "]: " + rawText);
                    String reply = askGemini(rawText, "");
                    System.out.println("Gemini tra loi TG: " + reply);
                    sendTelegramMessage(token, chatId, reply);
                }
            } catch (Exception e) {
                System.out.println("Loi vong lap TG: " + e.getMessage());
                e.printStackTrace();
                try { Thread.sleep(3000); } catch (InterruptedException ignored) {}
            }
        }
    }

    private static void sendTelegramMessage(String token, String chatId, String text) {
        try {
            String url = "https://api.telegram.org/bot" + token + "/sendMessage";
            String json = "{\"chat_id\":" + chatId + ",\"text\":\"" + escapeJson(text) + "\"}";
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json))
                    .build();
            CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            System.out.println("Loi gui tin nhan Telegram: " + e.getMessage());
        }
    }

    private static String decodeUnicode(String s) {
        Matcher m = Pattern.compile("\\\\u([0-9a-fA-F]{4})").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, String.valueOf((char) Integer.parseInt(m.group(1), 16)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static String tinhToanNhanh(String input) {
        String clean = input.replaceAll("\\s+", "").replace("÷", "/").replace(":", "/").replace("x", "*").replace("×", "*").replace("X", "*");
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("^(-?\\d+(?:\\.\\d+)?)([+\\-*/])(-?\\d+(?:\\.\\d+)?)$").matcher(clean);
        if (m.matches()) {
            try {
                BigDecimal s1 = new BigDecimal(m.group(1));
                String op = m.group(2);
                BigDecimal s2 = new BigDecimal(m.group(3));
                BigDecimal kq;
                switch (op) {
                    case "+": kq = s1.add(s2); break;
                    case "-": kq = s1.subtract(s2); break;
                    case "*": kq = s1.multiply(s2); break;
                    case "/":
                        if (s2.compareTo(BigDecimal.ZERO) == 0) return "Ối anh/chị ơi, số nào chia cho 0 cũng không tính được đâu ạ! 😄";
                        kq = s1.divide(s2, 6, RoundingMode.HALF_UP).stripTrailingZeros();
                        break;
                    default: return null;
                }
                return "Tính xong ngay cho anh/chị đây ạ! 🚀\n👉 Kết quả là: " + kq.toPlainString() + " ✨";
            } catch (Exception e) { return null; }
        }
        return null;
    }

}
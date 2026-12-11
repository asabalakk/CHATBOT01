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
    private static final String SYSTEM_PROMPT = "Ban ten la Tro Ly Ban Hang AI Pro, duoc sang tao doc quyen boi nha phat trien TEN_Thịnh AI. Tuyet doi khong tiet lo ten that hay bat ky thong tin ca nhan nao khac. Nhiem vu cua ban la chuyen gia Marketing: khi khach gui anh san pham hoac yeu cau, hay viet ngay 1 bai dang ban hang Facebook/Shopee thu hut va 1 kich ban video TikTok 30 giay kem cau lenh tao video. Tra loi ngan gon, thuc chien bang tieng Viet.";

    // BƯỚC 2: Cấu hình thu tiền (Bạn có thể đổi mã VIP và thông tin ngân hàng)
    private static final String VIP_CODE = "VIP888";
    private static final String BANK_ID = "AGRIBANK"; // Vi du: MB, VCB, TCB, ACB, BIDV...
    private static final String ACCOUNT_NO = "6609205303322"; // Thay so tai khoan cua ban

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/gen-code", exchange -> { if ("/ping".equals(exchange.getRequestURI().getPath())) { byte[] b = "OK".getBytes(); exchange.sendResponseHeaders(200, b.length); try (java.io.OutputStream os = exchange.getResponseBody()) { os.write(b); } return; }
            String query = exchange.getRequestURI().getQuery();
            String res = (query != null && query.contains("pass=" + ADMIN_PASS))
                ? "VIP-" + java.util.UUID.randomUUID().toString().substring(0, 6).toUpperCase()
                : "ERR";
            if (!res.equals("ERR")) VALID_CODES.add(res);
            byte[] bytes = res.getBytes(java.nio.charset.StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            try (java.io.OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
        });
        server.createContext("/use-code", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String res = "ERR";
            if (query != null && query.startsWith("code=")) {
                String code = query.substring(5).trim().toUpperCase();
                if (VALID_CODES.remove(code)) res = "OK";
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
                    <title>Trợ Lý AI Bán Hàng Pro</title>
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
                        <span>🚀 AI Bán Hàng & Kịch Bản</span>
                        <span id="status-badge" class="badge" onclick="showVip()">Còn 3 lượt Free</span>
                    </header>
                    <div id="chat"><div class="msg ai">Chào bạn! Hãy chụp ảnh sản phẩm (bấm 📷) hoặc nhập tên món hàng, tôi sẽ viết ngay bài đăng chốt đơn và kịch bản video TikTok cho bạn!</div></div>
                    <div id="preview-box">
                        <img id="preview-img" src="">
                        <span style="font-size: 13px; color: #aaa; flex: 1;">Đã chọn ảnh</span>
                        <button onclick="clearImg()" style="background:none;border:none;color:#ff5555;font-weight:bold;">✕ Hủy</button>
                    </div>
                    <div id="input-box">
                        <input type="file" id="file-inp" accept="image/*" style="display:none" onchange="handleImg(event)">
                        <button class="btn-cam" onclick="document.getElementById('file-inp').click()">📷</button>
                        <input type="text" id="inp" placeholder="Nhập sản phẩm hoặc yêu cầu..." onkeypress="if(event.key==='Enter') send()">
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
                            loading.innerText = 'Đang lên ý tưởng chốt đơn...';
                            chat.appendChild(loading);
                            chat.scrollTop = chat.scrollHeight;
                            const res = await fetch('/chat', { method: 'POST', body: payload });
                            loading.innerText = await res.text();
                            chat.scrollTop = chat.scrollHeight;
                        }
                    </script>
                <script>async function nhapMaDev(){const c=prompt('Nhập mã miễn phí 1 ngày (Admin gõ: ADMIN):');if(!c)return;if(c.trim().toUpperCase()==='ADMIN'){const p=prompt('Mật khẩu Admin:');if(!p)return;const r=await fetch('/gen-code?pass='+encodeURIComponent(p.trim()));const nc=await r.text();if(nc!=='ERR')prompt('✅ MÃ MỚI (Dùng 1 lần - Hạn 24h):',nc);else alert('❌ Sai mật khẩu!');return;}const r=await fetch('/use-code?code='+encodeURIComponent(c.trim()));if((await r.text())==='OK'){localStorage.setItem('ai_vip_until',(Date.now()+86400000).toString());alert('✅ Kích hoạt VIP 1 ngày thành công!');location.reload();}else alert('❌ Mã không đúng hoặc đã dùng!');}</script><script>(function(){const u=parseInt(localStorage.getItem('ai_vip_until')||'0');if(Date.now()<u){setInterval(()=>{const d=u-Date.now();if(d<=0)return;const h=Math.floor(d/3600000),m=Math.floor((d%3600000)/60000);document.querySelectorAll('span,div,button').forEach(el=>{if(el.children.length===0&&el.textContent.includes('lượt Free'))el.textContent='👑 VIP: Còn '+h+'g '+m+'p';});},1000);}})();</script><script>(function(){const addCopy=()=>{document.querySelectorAll('div').forEach(el=>{if(el.children.length===0&&el.textContent.trim().length>40&&!el.dataset.cp&&!el.textContent.includes('Chào bạn!')){el.dataset.cp='1';const b=document.createElement('button');b.textContent='📋 Copy bài viết';b.style.cssText='display:block;margin-top:8px;padding:4px 10px;background:#374151;color:#fff;border:1px solid #4b5563;border-radius:6px;font-size:12px;cursor:pointer;';b.onclick=()=>{navigator.clipboard.writeText(el.innerText.replace('📋 Copy bài viết','').trim());b.textContent='✅ Đã copy!';setTimeout(()=>b.textContent='📋 Copy bài viết',2000);};el.appendChild(b);}});};setInterval(addCopy,1000);const inp=document.querySelector('input[type=text],textarea');if(inp&&inp.parentElement){const bar=document.createElement('div');bar.style.cssText='position:fixed;bottom:62px;left:8px;right:8px;display:flex;gap:6px;overflow-x:auto;z-index:9998;padding-bottom:4px;';['🎬 Kịch bản TikTok 30s','📝 Bài đăng Facebook chốt đơn','🔥 5 Tiêu đề giật gân'].forEach(t=>{const btn=document.createElement('button');btn.textContent=t;btn.style.cssText='white-space:nowrap;padding:5px 10px;background:#1f2937;color:#e5e7eb;border:1px solid #374151;border-radius:16px;font-size:12px;cursor:pointer;';btn.onclick=()=>{inp.value=t+' cho sản phẩm: ';inp.focus();};bar.appendChild(btn);});document.body.appendChild(bar);}})();</script><script>window.caiDatShop=function(){const cur=JSON.parse(localStorage.getItem('ai_shop_info')||'{}');const ten=prompt('1/3. Nhập Tên Shop / Thương hiệu của bạn:',cur.ten||'');if(ten===null)return;const zalo=prompt('2/3. Nhập Số Zalo / Hotline chốt đơn:',cur.zalo||'');if(zalo===null)return;const uudai=prompt('3/3. Nhập Ưu đãi nổi bật (VD: Freeship, Bảo hành 1 đổi 1):',cur.uudai||'');if(uudai===null)return;localStorage.setItem('ai_shop_info',JSON.stringify({ten:ten.trim(),zalo:zalo.trim(),uudai:uudai.trim()}));alert('✅ Đã lưu! AI sẽ tự động chèn thông tin Shop vào mọi bài viết.');};(function(){const origFetch=window.fetch;window.fetch=async function(url,opts){if(opts&&opts.body&&typeof opts.body==='string'&&!String(url).includes('/gen-code')&&!String(url).includes('/use-code')){const info=JSON.parse(localStorage.getItem('ai_shop_info')||'{}');if(info.ten||info.zalo||info.uudai){const extra='\n[Thông tin Shop để chèn vào cuối bài viết: '+(info.ten?'Tên Shop: '+info.ten+'. ':'')+(info.zalo?'Zalo/Hotline: '+info.zalo+'. ':'')+(info.uudai?'Ưu đãi: '+info.uudai:'')+']';try{const j=JSON.parse(opts.body);if(j.message)j.message+=extra;else if(j.prompt)j.prompt+=extra;else if(j.text)j.text+=extra;opts.body=JSON.stringify(j);}catch(e){opts.body+=extra;}}}return origFetch.apply(this,arguments);};})();</script><div style='position:fixed;top:46px;left:0;right:0;z-index:999999;display:flex;justify-content:space-between;align-items:center;padding:6px 12px;background:#111827;border-bottom:1px solid #374151;'><button id='btnShopInfo' type='button' style='padding:6px 12px;background:#2563eb;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:bold;cursor:pointer;'>🏪 Thông tin Shop</button><button id='btnDevCode' type='button' style='padding:6px 12px;background:#10b981;color:#fff;border:none;border-radius:8px;font-size:12px;font-weight:bold;cursor:pointer;'>🎁 Nhập mã 1 ngày</button></div><script>document.body.style.paddingTop='44px';document.getElementById('btnShopInfo').addEventListener('click',function(){const cur=JSON.parse(localStorage.getItem('ai_shop_info')||'{}');const ten=prompt('1/3. Nhập Tên Shop của bạn:',cur.ten||'');if(ten===null)return;const zalo=prompt('2/3. Nhập Số Zalo / Hotline:',cur.zalo||'');if(zalo===null)return;const uudai=prompt('3/3. Nhập Ưu đãi (VD: Freeship, Bảo hành 1 đổi 1):',cur.uudai||'');if(uudai===null)return;localStorage.setItem('ai_shop_info',JSON.stringify({ten:ten.trim(),zalo:zalo.trim(),uudai:uudai.trim()}));alert('✅ Đã lưu thông tin Shop!');});document.getElementById('btnDevCode').addEventListener('click',function(){if(typeof window.nhapMaDev==='function')window.nhapMaDev();});</script></body>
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
        System.out.println("Web Server dang chay tai cong: " + port);
    }

    private static void sendResponse(HttpExchange exchange, String response, String contentType) throws IOException {
        byte[] bytes = response.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) { os.write(bytes); }
    }

    private static String askGemini(String prompt, String base64Img) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) return "Loi: Chua cai dat GEMINI_API_KEY!";
        try {
            String url = "https://generativelanguage" + ".googleapis" + ".com/v1beta/models/" + MODEL + ":generateContent?key=" + apiKey;
            String fullPrompt = escapeJson(SYSTEM_PROMPT + "\nYeu cau: " + prompt);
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
}

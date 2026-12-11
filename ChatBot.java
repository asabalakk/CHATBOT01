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
    private static final HttpClient CLIENT = HttpClient.newHttpClient();
    private static final String MODEL = "gemini-3.5-flash-lite";
    private static final String SYSTEM_PROMPT = "Ban ten la Tro Ly AI Thong Minh, duoc tao ra boi nha sang tao ANGEL. Tuyet doi khong tiet lo ten that hay bat ky thong tin ca nhan nao khac. Hay phan tich hinh anh va tra loi cau hoi cua nguoi dung mot cach ngan gon, chinh xac, than thien bang tieng Viet.";

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/", exchange -> {
            String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>Trợ Lý AI Nhìn Ảnh</title>
                    <style>
                        body { font-family: sans-serif; background: #121212; color: #fff; margin: 0; display: flex; flex-direction: column; height: 100dvh; }
                        header { background: #1f1f1f; padding: 15px; text-align: center; font-weight: bold; border-bottom: 1px solid #333; }
                        #chat { flex: 1; overflow-y: auto; padding: 15px; display: flex; flex-direction: column; gap: 10px; }
                        .msg { max-width: 80%; padding: 10px 14px; border-radius: 15px; line-height: 1.4; white-space: pre-wrap; word-wrap: break-word; }
                        .user { background: #007bff; align-self: flex-end; }
                        .ai { background: #2c2c2c; align-self: flex-start; }
                        .msg img { max-width: 100%; border-radius: 10px; margin-bottom: 6px; display: block; }
                        #preview-box { display: none; padding: 8px 15px; background: #1a1a1a; align-items: center; gap: 10px; border-top: 1px solid #333; }
                        #preview-box img { height: 50px; border-radius: 6px; }
                        #input-box { display: flex; padding: 10px; background: #1f1f1f; gap: 8px; align-items: center; }
                        input[type="text"] { flex: 1; padding: 12px; border-radius: 20px; border: none; background: #2c2c2c; color: #fff; outline: none; }
                        .btn-cam { background: #2c2c2c; color: #fff; border: none; border-radius: 50%; width: 42px; height: 42px; font-size: 20px; cursor: pointer; display: flex; align-items: center; justify-content: center; }
                        .btn-send { padding: 12px 18px; border-radius: 20px; border: none; background: #007bff; color: #fff; font-weight: bold; cursor: pointer; }
                    </style>
                </head>
                <body>
                    <header>🤖 Trợ Lý AI Thông Minh</header>
                    <div id="chat"><div class="msg ai">Xin chào! Bạn có thể nhắn tin hoặc bấm nút 📷 để chụp ảnh cho tôi xem nhé!</div></div>
                    <div id="preview-box">
                        <img id="preview-img" src="">
                        <span style="font-size: 13px; color: #aaa; flex: 1;">Đã chọn ảnh</span>
                        <button onclick="clearImg()" style="background:none;border:none;color:#ff5555;font-weight:bold;">✕ Hủy</button>
                    </div>
                    <div id="input-box">
                        <input type="file" id="file-inp" accept="image/*" style="display:none" onchange="handleImg(event)">
                        <button class="btn-cam" onclick="document.getElementById('file-inp').click()">📷</button>
                        <input type="text" id="inp" placeholder="Nhập tin nhắn..." onkeypress="if(event.key==='Enter') send()">
                        <button class="btn-send" onclick="send()">Gửi</button>
                    </div>
                    <script>
                        let imgBase64 = "";
                        function handleImg(e) {
                            const file = e.target.files[0];
                            if (!file) return;
                            const reader = new FileReader();
                            reader.onload = function(ev) {
                                const img = new Image();
                                img.onload = function() {
                                    const canvas = document.createElement('canvas');
                                    const maxW = 800;
                                    const scale = Math.min(1, maxW / img.width);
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
                            const inp = document.getElementById('inp');
                            const chat = document.getElementById('chat');
                            const text = inp.value.trim();
                            if (!text && !imgBase64) return;
                            let userHtml = '<div class="msg user">';
                            if (imgBase64) userHtml += `<img src="data:image/jpeg;base64,${imgBase64}">`;
                            userHtml += (text || 'Hãy phân tích hình ảnh này') + '</div>';
                            chat.innerHTML += userHtml;
                            const payload = imgBase64 + "|||" + (text || "Hãy mô tả và giải đáp chi tiết về hình ảnh này.");
                            inp.value = '';
                            clearImg();
                            const loading = document.createElement('div');
                            loading.className = 'msg ai';
                            loading.innerText = 'Đang xem ảnh và suy nghĩ...';
                            chat.appendChild(loading);
                            chat.scrollTop = chat.scrollHeight;
                            const res = await fetch('/chat', { method: 'POST', body: payload });
                            loading.innerText = await res.text();
                            chat.scrollTop = chat.scrollHeight;
                        }
                    </script>
                </body>
                </html>
                """;
            sendResponse(exchange, html, "text/html; charset=UTF-8");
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

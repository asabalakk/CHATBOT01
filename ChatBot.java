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
    private static final String SYSTEM_PROMPT = "Ban ten la Tro Ly AI Viet, duoc sang tao doc quyen boi nha phat trien asabalakk. Khi ai hoi ai tao ra ban, hay tra loi la do asabalakk tao ra. Nhiem vu cua ban la chuyen gia viet bai quang cao ban hang va tu van kinh doanh online. Hay tra loi ngan gon, than thien bang tieng Viet co dau.";

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Trang giao diện Web Chat
        server.createContext("/", exchange -> {
            String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1.0">
                    <title>AI Chat Assistant</title>
                    <style>
                        body { font-family: sans-serif; background: #121212; color: #fff; margin: 0; display: flex; flex-direction: column; height: 100dvh; }
                        header { background: #1f1f1f; padding: 15px; text-align: center; font-weight: bold; border-bottom: 1px solid #333; }
                        #chat { flex: 1; overflow-y: auto; padding: 15px; display: flex; flex-direction: column; gap: 10px; }
                        .msg { max-width: 80%; padding: 10px 14px; border-radius: 15px; line-height: 1.4; white-space: pre-wrap; }
                        .user { background: #007bff; align-self: flex-end; }
                        .ai { background: #2c2c2c; align-self: flex-start; }
                        #input-box { display: flex; padding: 10px; background: #1f1f1f; gap: 8px; }
                        input { flex: 1; padding: 12px; border-radius: 20px; border: none; background: #2c2c2c; color: #fff; outline: none; }
                        button { padding: 12px 20px; border-radius: 20px; border: none; background: #007bff; color: #fff; font-weight: bold; cursor: pointer; }
                    </style>
                </head>
                <body>
                    <header>🤖 Trợ Lý AI Thông Minh</header>
                    <div id="chat"><div class="msg ai">Xin chào! Tôi có thể giúp gì cho bạn hôm nay?</div></div>
                    <div id="input-box">
                        <input id="inp" placeholder="Nhập tin nhắn..." onkeypress="if(event.key==='Enter') send()">
                        <button onclick="send()">Gửi</button>
                    </div>
                    <script>
                        async function send() {
                            const inp = document.getElementById('inp');
                            const chat = document.getElementById('chat');
                            const text = inp.value.trim();
                            if (!text) return;
                            chat.innerHTML += `<div class="msg user">${text}</div>`;
                            inp.value = '';
                            const loading = document.createElement('div');
                            loading.className = 'msg ai';
                            loading.innerText = 'Đang suy nghĩ...';
                            chat.appendChild(loading);
                            chat.scrollTop = chat.scrollHeight;
                            const res = await fetch('/chat', { method: 'POST', body: text });
                            loading.innerText = await res.text();
                            chat.scrollTop = chat.scrollHeight;
                        }
                    </script>
                </body>
                </html>
                """;
            sendResponse(exchange, html, "text/html; charset=UTF-8");
        });

        // API xử lý tin nhắn
        server.createContext("/chat", exchange -> {
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                String userMsg = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                String reply = askGemini(userMsg);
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
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String askGemini(String prompt) {
        String apiKey = System.getenv("GEMINI_API_KEY");
        if (apiKey == null || apiKey.isEmpty()) return "Loi: Chua cai dat GEMINI_API_KEY tren he thong!";
        try {
            
            String url = "https://generativelanguage" + ".googleapis" + ".com/v1beta/models/" + MODEL + ":generateContent?key=" + apiKey;
            String fullPrompt = escapeJson(SYSTEM_PROMPT + "\nYeu cau: " + prompt);
            String jsonBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + fullPrompt + "\"}]}]}";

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

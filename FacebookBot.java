import com.sun.net.httpserver.HttpExchange;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.URLDecoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class FacebookBot {
    // Dat ma xac thuc tuy y (nhap giong het tren Meta Developer)
    private static final String VERIFY_TOKEN = "ANGEL_AI_FB_2026";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    public static void handleWebhook(HttpExchange exchange) {
        try {
            String method = exchange.getRequestMethod();

            // 1. Meta kiem tra ket noi Webhook (GET)
            if ("GET".equalsIgnoreCase(method)) {
                String query = exchange.getRequestURI().getQuery();
                String mode = getQueryParam(query, "hub.mode");
                String token = getQueryParam(query, "hub.verify_token");
                String challenge = getQueryParam(query, "hub.challenge");

                if ("subscribe".equals(mode) && VERIFY_TOKEN.equals(token) && challenge != null) {
                    byte[] resp = challenge.getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, resp.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(resp);
                    }
                    return;
                }
                exchange.sendResponseHeaders(403, -1);
                return;
            }

            // 2. Nhan tin nhan tu khach hang tren Messenger (POST)
            if ("POST".equalsIgnoreCase(method)) {
                InputStream is = exchange.getRequestBody();
                String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);

                // Phan hoi 200 OK ngay cho Facebook trong < 1s
                byte[] ok = "EVENT_RECEIVED".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, ok.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(ok);
                }

                // Xu ly tin nhan o luong rieng
                new Thread(() -> processMessengerPayload(body)).start();
                return;
            }

            exchange.sendResponseHeaders(405, -1);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void processMessengerPayload(String body) {
        try {
            // Tranh xu ly tin nhan echo do chinh Page gui ra
            if (body.contains("\"is_echo\":true")) return;

            Matcher senderM = Pattern.compile("\"sender\"\\s*:\\s*\\{\\s*\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
            Matcher textM = Pattern.compile("\"message\"\\s*:\\s*\\{[^}]*\"text\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(body);

            if (senderM.find() && textM.find()) {
                String senderId = senderM.group(1);
                String userText = unescapeJson(textM.group(1)).trim();
                if (userText.isEmpty()) return;

                // Tach phan chu viet len anh (trong ngoac kep) va dich phan mo ta sang tieng Anh
                String prompt = "Ban la bo phan tich yeu cau tao thiep/anh tu khach Viet Nam. "
                        + "Hay tach tin nhan sau thanh 2 phan theo dung dinh dang:\n"
                        + "EN_PROMPT: <dich phan mo ta boi canh/hinh anh sang tieng Anh chi tiet, khong chua chu viet len anh>\n"
                        + "VI_TEXT: <giu nguyen 100% phan loi chuc/chu tieng Viet khach muon in len anh, neu khong co thi ghi KHONG_CO>\n\n"
                        + "Tin nhan khach: " + userText;

                String aiParsed = ChatBot.askGemini(prompt, null);

                String reply = "👋 Chào bạn! Hệ thống Angel AI đã nhận yêu cầu của bạn:\n\n"
                        + "📝 Tin nhắn gốc: " + userText + "\n\n"
                        + "🤖 Kết quả phân tích & dịch (Tuần 1):\n" + aiParsed + "\n\n"
                        + "✨ (Bước tiếp theo sẽ tự động vẽ nền tiếng Anh và ghép chữ tiếng Việt lên ảnh cho bạn!)";

                sendFacebookText(senderId, reply);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void sendFacebookText(String recipientId, String text) {
        try {
            String pageToken = System.getenv("FB_PAGE_TOKEN");
            if (pageToken == null || pageToken.isEmpty()) {
                System.out.println("Chua cau hinh bien moi truong FB_PAGE_TOKEN tren Render!");
                return;
            }
            String json = "{\"recipient\":{\"id\":\"" + recipientId + "\"},"
                    + "\"message\":{\"text\":\"" + escapeJson(text) + "\"}}";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create("https://graph." + "https://facebook.com" + pageToken))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                    .build();

            HttpResponse<String> res = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            System.out.println("FB Send Status: " + res.statusCode() + " - " + res.body());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static String getQueryParam(String query, String key) {
        if (query == null) return null;
        for (String param : query.split("&")) {
            String[] pair = param.split("=", 2);
            if (pair.length == 2 && pair[0].equals(key)) {
                return URLDecoder.decode(pair[1], StandardCharsets.UTF_8);
            }
        }
        return null;
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "");
    }

    private static String unescapeJson(String s) {
        return s.replace("\\n", "\n").replace("\\\"", "\"").replace("\\\\", "\\");
    }
}

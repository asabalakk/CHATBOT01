import java.net.URI;
import java.net.http.*;
import java.util.List;

public class Alarm {
    private static volatile boolean ringing = false;
    private static volatile String alarmMessage = "";
    private static Thread sirenThread = null;

    public static String getSecretPin() {
        String envPin = System.getenv("HONEYCOMB_PIN");
        return (envPin != null && !envPin.trim().isEmpty()) ? envPin.trim() : "8899";
    }

    public static synchronized void startMonitor(String token, String adminId) {
        if (token == null || adminId == null || adminId.isEmpty()) return;

        Thread watcher = new Thread(() -> {
            while (true) {
                try {
                    Thread.sleep(5000); // Quét tổ ong mỗi 5 giây
                    AutoBackup.backupIfNeeded(false);

                    List<Honeycomb.LinkStatus> statusList = Honeycomb.inspectGrid();
                    for (Honeycomb.LinkStatus ls : statusList) {
                        if (!ls.intact) {
                            // Vá tạm file để khách đang mua hàng không bị lỗi giữa chừng
                            AutoBackup.healSingleFile(ls.fileName);

                            if (!ringing) {
                                BlackBox.recordBreach(ls.index, ls.fileName);
                                String msg = "🚨🔴 *CẢNH BÁO KHẨN CẤP! MẮT XÍCH SỐ " + ls.index + " BỊ ĐỔI!* 🔴🚨\n"
                                           + "📂 File bị xâm nhập: `" + ls.fileName + "`\n"
                                           + "🕵️ " + BlackBox.getLastBreachInfo() + "\n"
                                           + "🛡 Bot đã tự vá tạm để hoàn tất đơn cho khách!\n\n"
                                           + "👉 Nhập `/matma [mã Sếp]` để TẮT CÒI BÁO ĐỘNG.\n"
                                           + "👉 Nhập `/khoiphuc` để KHÔI PHỤC bản sao lưu sạch.";
                                triggerSiren(token, adminId, msg);
                            }
                            break;
                        }
                    }
                } catch (Exception ignore) {}
            }
        });
        watcher.setDaemon(true);
        watcher.start();
    }

    public static synchronized void triggerSiren(String token, String adminId, String msg) {
        alarmMessage = msg;
        if (ringing) return;
        ringing = true;

        sirenThread = new Thread(() -> {
            HttpClient client = HttpClient.newHttpClient();
            while (ringing) {
                try {
                    String esc = alarmMessage.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n");
                    String json = "{\"chat_id\":\"" + adminId + "\",\"text\":\"" + esc + "\",\"parse_mode\":\"Markdown\"}";
                    HttpRequest req = HttpRequest.newBuilder()
                            .uri(URI.create("https://api.telegram.org/bot" + token + "/sendMessage"))
                            .header("Content-Type", "application/json")
                            .POST(HttpRequest.BodyPublishers.ofString(json))
                            .build();
                    client.send(req, HttpResponse.BodyHandlers.ofString());
                    Thread.sleep(5000); // Kêu liên tục mỗi 5 giây cho tới khi Sếp nhập /matma
                } catch (Exception ignore) {
                    try { Thread.sleep(5000); } catch (Exception e) {}
                }
            }
        });
        sirenThread.setDaemon(true);
        sirenThread.start();
    }

    public static synchronized boolean silenceWithPin(String inputPin) {
        if (getSecretPin().equals(inputPin != null ? inputPin.trim() : "")) {
            ringing = false;
            BlackBox.logEvent("SIREN_STOPPED", "Sep da nhap dung mat ma tat bao dong.");
            return true;
        }
        return false;
    }

    public static boolean isRinging() {
        return ringing;
    }
}

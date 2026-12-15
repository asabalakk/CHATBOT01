import java.io.*;
import java.net.InetAddress;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class BlackBox {
    private static final String LOG_FILE = "blackbox_audit.log";
    private static volatile boolean locked = false;
    private static volatile String lastBreachInfo = "";

    public static synchronized void recordBreach(int linkIndex, String fileName) {
        locked = true;
        String timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String hostInfo = "Unknown-Host";
        try {
            InetAddress ip = InetAddress.getLocalHost();
            hostInfo = ip.getHostName() + " (" + ip.getHostAddress() + ")";
        } catch (Exception ignore) {}

        String userOs = System.getProperty("user.name", "unknown");
        lastBreachInfo = "Thời gian: " + timeStr + " | Nguồn: " + userOs + "@" + hostInfo + " | Mắt xích #" + linkIndex + " (" + fileName + ")";
        logEvent("BREACH_LOCKED", lastBreachInfo);
    }

    public static synchronized void logEvent(String type, String detail) {
        String timeStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        String line = "[" + timeStr + "] [" + type + "] " + detail;
        try (FileWriter fw = new FileWriter(LOG_FILE, true);
             BufferedWriter bw = new BufferedWriter(fw)) {
            bw.write(line);
            bw.newLine();
        } catch (Exception ignore) {}
    }

    public static boolean isLocked() {
        return locked;
    }

    public static String getLastBreachInfo() {
        return lastBreachInfo;
    }

    public static synchronized void unlock() {
        locked = false;
        logEvent("ADMIN_UNLOCK", "Sep da mo khoa Hop Den va xac nhan an toan.");
    }
}

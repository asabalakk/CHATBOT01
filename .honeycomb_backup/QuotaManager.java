import java.io.*;
import java.nio.file.*;
import java.util.*;

public class QuotaManager {
    private static final String FILE_PATH = "quota.txt";
    private static final int FREE_LIMIT = 3; 
    private static final String SECRET_VIP_CODE = "VIP24H"; 
    private static final long ONE_DAY_MS = 24L * 60 * 60 * 1000;

    public static synchronized boolean canSendMessage(String userId) {
        Map<String, String> data = loadData();
        long now = System.currentTimeMillis();
        String today = java.time.LocalDate.now().toString();

        String record = data.getOrDefault(userId, "0|" + today + "|0");
        String[] parts = record.split("\\|");
        int count = Integer.parseInt(parts[0]);
        String savedDate = parts[1];
        long vipExpire = Long.parseLong(parts[2]);

        if (now < vipExpire) return true;

        if (!today.equals(savedDate)) {
            count = 0;
            savedDate = today;
        }

        if (count < FREE_LIMIT) {
            count++;
            data.put(userId, count + "|" + savedDate + "|" + vipExpire);
            saveData(data);
            return true;
        }
        return false;
    }

    public static synchronized boolean activateVip(String userId, String inputCode) {
        if (SECRET_VIP_CODE.equalsIgnoreCase(inputCode.trim()) || consumeOneTimeVipCode(inputCode)) {
            Map<String, String> data = loadData();
            String today = java.time.LocalDate.now().toString();
            long expireTime = System.currentTimeMillis() + ONE_DAY_MS;
            data.put(userId, "0|" + today + "|" + expireTime);
            saveData(data);
            return true;
        }
        return false;
    }

    private static Map<String, String> loadData() {
        Map<String, String> map = new HashMap<>();
        try {
            File file = new File(FILE_PATH);
            if (!file.exists()) return map;
            for (String line : Files.readAllLines(file.toPath())) {
                String[] kv = line.split("=", 2);
                if (kv.length == 2) map.put(kv[0], kv[1]);
            }
        } catch (IOException ignored) {}
        return map;
    }

    private static void saveData(Map<String, String> map) {
        try (PrintWriter out = new PrintWriter(new FileWriter(FILE_PATH))) {
            for (Map.Entry<String, String> entry : map.entrySet()) {
                out.println(entry.getKey() + "=" + entry.getValue());
            }
        } catch (IOException ignored) {}
    }

    public static synchronized void addBonusHours(String userId, int hours) {
        Map<String, String> data = loadData();
        String today = java.time.LocalDate.now().toString();
        String record = data.getOrDefault(userId, "0|" + today + "|0");
        String[] parts = record.split("\\|");
        int count = Integer.parseInt(parts[0]);
        String savedDate = parts[1];
        long vipExpire = Long.parseLong(parts[2]);

        long now = System.currentTimeMillis();
        if (vipExpire < now) vipExpire = now;
        vipExpire += hours * 3600L * 1000L;

        data.put(userId, count + "|" + savedDate + "|" + vipExpire);
        saveData(data);
    }

    private static final String CODES_FILE = "vip_codes.txt";

    public static synchronized String generateOneTimeVipCode() {
        String chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        java.util.Random rnd = new java.util.Random();
        StringBuilder sb = new StringBuilder("VIP-");
        for (int i = 0; i < 6; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        String newCode = sb.toString();
        try (java.io.FileWriter fw = new java.io.FileWriter(CODES_FILE, true)) {
            fw.write(newCode + "\n");
        } catch (Exception e) {}
        return newCode;
    }

    public static synchronized boolean consumeOneTimeVipCode(String inputCode) {
        if (inputCode == null || inputCode.trim().isEmpty()) return false;
        String target = inputCode.trim().toUpperCase();
        java.io.File f = new java.io.File(CODES_FILE);
        if (!f.exists()) return false;
        try {
            java.util.List<String> lines = java.nio.file.Files.readAllLines(f.toPath());
            boolean found = false;
            java.util.List<String> remaining = new java.util.ArrayList<>();
            for (String line : lines) {
                if (!found && line.trim().equalsIgnoreCase(target)) {
                    found = true; // Đã dùng -> xóa khỏi danh sách để chống dùng lại
                } else if (!line.trim().isEmpty()) {
                    remaining.add(line.trim());
                }
            }
            if (found) {
                java.nio.file.Files.write(f.toPath(), remaining);
                return true;
            }
        } catch (Exception e) {}
        return false;
    }

}

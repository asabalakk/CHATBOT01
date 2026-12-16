import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.*;

public class Honeycomb {
    public static class LinkStatus {
        public final int index;
        public final String fileName;
        public final boolean intact;
        public final String currentChainHash;

        public LinkStatus(int index, String fileName, boolean intact, String currentChainHash) {
            this.index = index;
            this.fileName = fileName;
            this.intact = intact;
            this.currentChainHash = currentChainHash;
        }
    }

    private static final List<String> ORDERED_LINKS = new ArrayList<>();
    private static final Map<String, String> BASELINE_CHAIN = new LinkedHashMap<>();

    public static synchronized void initGrid() {
        ORDERED_LINKS.clear();
        BASELINE_CHAIN.clear();
        File dir = new File(".");
        File[] files = dir.listFiles((d, name) -> name.endsWith(".java"));
        if (files == null) return;
        Arrays.sort(files, Comparator.comparing(File::getName));

        String prevHash = "GENESIS_HONEYCOMB_2026";
        for (File f : files) {
            String fileHash = sha256File(f);
            String chainHash = sha256Text(prevHash + "|" + f.getName() + "|" + fileHash);
            ORDERED_LINKS.add(f.getName());
            BASELINE_CHAIN.put(f.getName(), chainHash);
            prevHash = chainHash;
        }
        AutoBackup.backupAll(ORDERED_LINKS);
        BlackBox.logEvent("INIT", "Khoi tao luoi To Ong voi " + ORDERED_LINKS.size() + " mat xich.");
    }

    public static synchronized List<LinkStatus> inspectGrid() {
        List<LinkStatus> result = new ArrayList<>();
        String prevHash = "GENESIS_HONEYCOMB_2026";
        boolean brokenCascade = false;

        for (int i = 0; i < ORDERED_LINKS.size(); i++) {
            String name = ORDERED_LINKS.get(i);
            File f = new File(name);
            String fileHash = f.exists() ? sha256File(f) : "MISSING_FILE";
            String chainHash = sha256Text(prevHash + "|" + name + "|" + fileHash);
            String expected = BASELINE_CHAIN.get(name);

            boolean ok = !brokenCascade && chainHash.equals(expected);
            if (!ok) {
                brokenCascade = true;
            }
            result.add(new LinkStatus(i + 1, name, ok, chainHash));
            prevHash = chainHash;
        }
        return result;
    }

    public static synchronized String getSummaryReport() {
        List<LinkStatus> list = inspectGrid();
        int okCount = 0;
        StringBuilder sb = new StringBuilder();
        sb.append("🐝 *TRẠNG THÁI LƯỚI TỔ ONG (BLACKBOX-HONEYCOMB)*\n");
        sb.append("🔒 Hộp đen: ").append(BlackBox.isLocked() ? "🔴 ĐANG KHÓA (PHÁT HIỆN XÂM NHẬP)" : "🟢 AN TOÀN").append("\n\n");

        for (LinkStatus ls : list) {
            if (ls.intact) okCount++;
            sb.append(ls.intact ? "🟢" : "🔴")
              .append(" Mắt xích #").append(ls.index).append(": `").append(ls.fileName).append("` -> ")
              .append(ls.intact ? "Nguyên vẹn" : "*BỊ THAY ĐỔI!*").append("\n");
        }
        sb.append("\n📊 Tổng kết: *").append(okCount).append("/").append(list.size()).append("* mắt xích nguyên vẹn.");
        return sb.toString();
    }

    private static String sha256File(File f) {
        try {
            byte[] bytes = Files.readAllBytes(f.toPath());
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(bytes);
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return "ERR_READ";
        }
    }

    private static String sha256Text(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes("UTF-8"));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            return "ERR_HASH";
        }
    }
}

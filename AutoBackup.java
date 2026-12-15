import java.io.File;
import java.nio.file.*;
import java.util.List;

public class AutoBackup {
    private static final String BACKUP_DIR = ".honeycomb_backup";
    private static volatile long lastBackupTime = 0L;

    public static synchronized void backupAll(List<String> fileNames) {
        try {
            File dir = new File(BACKUP_DIR);
            if (!dir.exists()) dir.mkdirs();
            for (String name : fileNames) {
                File src = new File(name);
                if (src.exists()) {
                    Files.copy(src.toPath(), Paths.get(BACKUP_DIR, name), StandardCopyOption.REPLACE_EXISTING);
                }
            }
            lastBackupTime = System.currentTimeMillis();
        } catch (Exception e) {
            BlackBox.logEvent("BACKUP_ERR", e.getMessage());
        }
    }

    // Gọi khi có khách giao dịch hoặc định kỳ mỗi 1 tiếng (3600000ms)
    public static synchronized void backupIfNeeded(boolean forceOnCustomer) {
        if (BlackBox.isLocked()) return; // Không ghi đè bản backup sạch khi đang bị hack!
        long now = System.currentTimeMillis();
        if (forceOnCustomer || (now - lastBackupTime >= 3600_000L)) {
            File dir = new File(".");
            File[] files = dir.listFiles((d, name) -> name.endsWith(".java"));
            if (files != null) {
                try {
                    File bDir = new File(BACKUP_DIR);
                    if (!bDir.exists()) bDir.mkdirs();
                    for (File f : files) {
                        Files.copy(f.toPath(), Paths.get(BACKUP_DIR, f.getName()), StandardCopyOption.REPLACE_EXISTING);
                    }
                    lastBackupTime = now;
                } catch (Exception ignore) {}
            }
        }
    }

    // Vá tạm mắt xích bị đổi từ bản sạch để bot hoàn thành nốt đơn cho khách
    public static synchronized boolean healSingleFile(String fileName) {
        try {
            Path backupPath = Paths.get(BACKUP_DIR, fileName);
            if (Files.exists(backupPath)) {
                Files.copy(backupPath, Paths.get(fileName), StandardCopyOption.REPLACE_EXISTING);
                BlackBox.logEvent("AUTO_HEAL", "Da va tam file " + fileName + " de bao ve don khach hang.");
                return true;
            }
        } catch (Exception e) {
            BlackBox.logEvent("HEAL_ERR", e.getMessage());
        }
        return false;
    }

    // Khôi phục toàn bộ khi Sếp gõ /khoiphuc
    public static synchronized int restoreAllFromBackup() {
        int count = 0;
        try {
            File bDir = new File(BACKUP_DIR);
            File[] backups = bDir.listFiles((d, name) -> name.endsWith(".java"));
            if (backups != null) {
                for (File bf : backups) {
                    Files.copy(bf.toPath(), Paths.get(bf.getName()), StandardCopyOption.REPLACE_EXISTING);
                    count++;
                }
            }
            BlackBox.unlock();
            Honeycomb.initGrid();
        } catch (Exception e) {
            BlackBox.logEvent("RESTORE_ERR", e.getMessage());
        }
        return count;
    }
}

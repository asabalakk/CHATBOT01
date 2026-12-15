import java.io.*;
import java.nio.file.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

public class BackupManager {
    private static boolean schedulerStarted = false;
    private static final String[] FILES_TO_BACKUP = {
        "tudien.txt", "tudien_en.txt", "orders_ledger.txt",
        "feedback_log.txt", "custom_commands.txt", "TestCaseBank.java"
    };

    public static String createBackupZip() {
        String dateTag = LocalDate.now().format(DateTimeFormatter.ofPattern("dd-MM"));
        String zipName = "backup_" + dateTag + ".zip";
        int packedCount = 0;

        try (FileOutputStream fos = new FileOutputStream(zipName);
             ZipOutputStream zos = new ZipOutputStream(fos)) {
            for (String fileName : FILES_TO_BACKUP) {
                File f = new File(fileName);
                if (f.exists() && f.isFile()) {
                    zos.putNextEntry(new ZipEntry(f.getName()));
                    Files.copy(f.toPath(), zos);
                    zos.closeEntry();
                    packedCount++;
                }
            }
        } catch (Exception e) {
            return "❌ Lỗi tạo bản sao lưu: " + e.getMessage();
        }
        return "✅ Đã sao lưu thành công *" + zipName + "* (" + packedCount + " file dữ liệu quan trọng)!";
    }

    // Lệnh /khoiphuc: Tìm bản backup_*.zip mới nhất và khôi phục lại toàn bộ
    public static String restoreLatestBackup() {
        File dir = new File(".");
        File[] backups = dir.listFiles((d, name) -> name.startsWith("backup_") && name.endsWith(".zip"));
        if (backups == null || backups.length == 0) {
            return "📭 Chưa tìm thấy file sao lưu `backup_*.zip` nào trong thư mục.";
        }
        Arrays.sort(backups, Comparator.comparingLong(File::lastModified).reversed());
        File latest = backups[0];
        int restoredCount = 0;

        try (ZipInputStream zis = new ZipInputStream(new FileInputStream(latest))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                File outFile = new File(entry.getName());
                Files.copy(zis, outFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                zis.closeEntry();
                restoredCount++;
            }
        } catch (Exception e) {
            return "❌ Lỗi khi khôi phục từ " + latest.getName() + ": " + e.getMessage();
        }
        return "♻️ *KHÔI PHỤC DỮ LIỆU THÀNH CÔNG!*\n"
             + "• Nguồn khôi phục: *" + latest.getName() + "*\n"
             + "• Đã phục hồi nguyên vẹn *" + restoredCount + " file* (Từ điển + Đề thi + Đơn hàng + Doanh thu).";
    }

    // Lịch tự động sao lưu lúc 23:00 (11h đêm) mỗi ngày
    public static synchronized void start11PMScheduler(String botToken, String adminChatId) {
        if (schedulerStarted) return;
        schedulerStarted = true;

        ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "Backup-11PM-Scheduler");
            t.setDaemon(true);
            return t;
        });

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime next11PM = now.withHour(23).withMinute(0).withSecond(0).withNano(0);
        if (!now.isBefore(next11PM)) next11PM = next11PM.plusDays(1);
        long initialDelaySec = Duration.between(now, next11PM).getSeconds();
        long oneDaySec = TimeUnit.DAYS.toSeconds(1);

        scheduler.scheduleAtFixedRate(() -> {
            try {
                String msg = createBackupZip();
                ChatBot.sendTelegramMessage(botToken, adminChatId, "🌙 *SAO LƯU TỰ ĐỘNG 11H ĐÊM:*\n" + msg);
            } catch (Exception e) {
                System.err.println("Lỗi Backup 11PM: " + e.getMessage());
            }
        }, initialDelaySec, oneDaySec, TimeUnit.SECONDS);

        System.out.println("✅ Đã bật lịch Sao lưu tự động lúc 23:00 (11h đêm) mỗi ngày!");
    }
}

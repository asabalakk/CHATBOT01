import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.Date;

public class FreelanceHelper {
    public static String buildFreelancePrompt(String chuDe) {
        return "Hãy đóng vai một chuyên gia Freelancer dày dặn kinh nghiệm. " +
               "Viết một bản đề xuất công việc (Proposal) hoặc nội dung hoàn chỉnh, chuyên nghiệp, " +
               "thuyết phục khách hàng cho chủ đề/yêu cầu sau: " + chuDe;
    }

    public static String saveToDownloadFolder(String noiDung) {
        try {
            String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
            String fileName = "Job_" + timeStamp + ".txt";
            File dir = new File("/sdcard/Download");
            if (!dir.exists()) {
                dir = new File(System.getProperty("user.home"), "Downloads");
                dir.mkdirs();
            }
            File outFile = new File(dir, fileName);
            Files.write(Paths.get(outFile.getAbsolutePath()), noiDung.getBytes(StandardCharsets.UTF_8));
            return "Da luu file: " + outFile.getAbsolutePath();
        } catch (Exception e) {
            return "Khong the luu file: " + e.getMessage();
        }
    }
}

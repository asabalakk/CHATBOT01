import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

public class AutoLearn {

    // Cách 1: Phát hiện từ lặp / teencode lạ trong câu khách nói để hỏi Sếp 1 lần
    public static String detectUnknownAndAskBoss(String botToken, String adminChatId, String customerLabel, String rawText) {
        String norm = VietnameseNormalizer.normalize(rawText);

        // Nếu khách dạy ngược kiến thức gốc -> Hỏi Sếp cảnh báo
        if ("ASK_BOSS_CONFLICT".equals(ForgetFilter.validateBeforeLearn(norm, ""))) {
            ChatBot.sendTelegramMessage(botToken, adminChatId,
                "⚠️ *CẢNH BÁO DẠY NGƯỢC KIẾN THỨC:*\nKhách (" + customerLabel + ") vừa nói: _\"" + rawText + "\"_\nEm không tự học câu này vì trái với luật Mắt Thánh của Sếp!");
            return null;
        }

        // Bắt các từ lặp không dấu phổ biến (VD: "dep dep" -> "đẹp", "xinh xinh" -> "xinh", "to to" -> "to")
        Matcher mDup = Pattern.compile("\\b(dep|xinh|hien|ngau|sang|ro|to|nho)\\s+\\1\\b").matcher(norm);
        if (mDup.find() && !LearningMemory.hasPendingConfirm()) {
            String unknownPhrase = mDup.group(0);
            String baseWord = mDup.group(1);
            String guessed = baseWord.equals("dep") ? "đẹp" : (baseWord.equals("hien") ? "hiền" : (baseWord.equals("ro") ? "rõ" : baseWord));

            LearningMemory.setPendingConfirm(unknownPhrase, guessed, customerLabel);
            ChatBot.sendTelegramMessage(botToken, adminChatId,
                "🤔 *Não Mẹ xin hỏi Sếp 1 lần:*\nKhách (" + customerLabel + ") vừa nhắn từ `" + unknownPhrase + "`.\nSếp ơi, `" + unknownPhrase + "` là *" + guessed + "* phải không?\n👉 Sếp nhắn *\"ừ\"* là từ mai em tự biết luôn!");
        }
        return null;
    }

    // Cách 2: Mỗi tối tự đọc feedback_log.txt, cụm từ nào khách nhắc >= 3 lần thì tự học vào từ điển
    public static String runNightlyAutoLearnFromLogs() {
        Path logPath = Paths.get("feedback_log.txt");
        if (!Files.exists(logPath)) return "Chưa có log mới để tự học.";

        Map<String, Integer> freqMap = new HashMap<>();
        try {
            for (String line : Files.readAllLines(logPath, StandardCharsets.UTF_8)) {
                Matcher m = Pattern.compile("Khách chê: '(.*?)'").matcher(line);
                if (m.find()) {
                    String phrase = m.group(1).trim().toLowerCase();
                    if (!phrase.isEmpty()) {
                        freqMap.put(phrase, freqMap.getOrDefault(phrase, 0) + 1);
                    }
                }
            }
        } catch (IOException ignored) {}

        int learnedCount = 0;
        for (Map.Entry<String, Integer> e : freqMap.entrySet()) {
            if (e.getValue() >= 3 && "OK".equals(ForgetFilter.validateBeforeLearn(e.getKey(), ""))) {
                LearningMemory.recordLearnedWord(e.getKey(), "lỗi khách hay chê (" + e.getValue() + " lần)", "AutoLearn_Log");
                learnedCount++;
            }
        }
        return "AutoLearn đã quét log tối nay và tự học thêm " + learnedCount + " mẫu câu lặp lại >= 3 lần.";
    }
}

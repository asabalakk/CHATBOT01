import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

public class PromptBuilder {
    public static volatile boolean isDryRunTest = false;

    // Dịch từng cụm từ ngắn trong ô bằng từ điển chuyên ngành trước, sau đó mới dịch từ đơn
    private static String mapSlotToEn(String viPhrase) {
        if (viPhrase == null || viPhrase.trim().isEmpty()) return "";
        String clean = viPhrase.trim().toLowerCase();

        // Từ điển ánh xạ chuẩn xác cho từng ô
        Map<String, String> slotDict = new LinkedHashMap<>();
        slotDict.put("mắt thánh", "holy eye in golden circle");
        slotDict.put("thiên thần", "small angels");
        slotDict.put("cái cánh", "angel wings");
        slotDict.put("cô gái", "beautiful young woman");
        slotDict.put("con rồng vàng bay trên mây", "golden dragon flying in the clouds");
        slotDict.put("con rồng vàng", "golden dragon");
        slotDict.put("một thiên thần", "small angels");
        slotDict.put("thiên thần vòng tròn", "small angels in circular composition");
        slotDict.put("mắt", "holy eye");
        slotDict.put("vòng tròn", "circular composition, balanced round frame");
        slotDict.put("đối xứng", "symmetrical composition");
        slotDict.put("thiêng liêng", "sacred atmosphere, divine soft glow");
        slotDict.put("hiền hòa", "gentle expression, serene and peaceful");
        slotDict.put("uy nghiêm", "majestic, epic and powerful");
        slotDict.put("ánh vàng rực rỡ", "radiant golden light");
        slotDict.put("tia laser", "laser beams");
slotDict.put("kim tự tháp", "pyramid, triangle");
slotDict.put("tam giác", "triangle");
slotDict.put("đuôi mắt chọc", "sharp eye corners");
// Đọc thêm từ tudien_en.txt của Sếp nếu có
try {
Path p = Paths.get("tudien_en.txt");
if (Files.exists(p)) {
for (String l : Files.readAllLines(p, StandardCharsets.UTF_8)) {
l = l.trim();
if (l.isEmpty() || l.startsWith("#") || l.toLowerCase().startsWith("ne:") || !l.contains("=")) continue;
String[] parts = l.split("=", 2);
slotDict.put(parts[0].trim().toLowerCase(), parts[1].trim());
}
}
} catch (Exception ignored) {}
if (slotDict.containsKey(clean)) {
return slotDict.get(clean);
}
// Nếu chưa có trong từ điển thì gọi bộ dịch cụm ngắn của PostcardMaker
if (isDryRunTest) return clean.replace("phong cảnh", "scenic landscape").replace("kim tự tháp", "pyramid").replace("tia laser", "laser beams");
        String fallbackEn = PostcardMaker.translateViToEn(clean)
.replaceAll(",\s*(crisp details|studio cinematic|no text).*$", "").trim();
return fallbackEn;
}
public static String buildFromSlots(PromptExtractor.PromptSlots slots) {
List parts = new ArrayList<>();
// 1. Chủ thể chính
String subjEn = mapSlotToEn(slots.mainSubject);
if (!subjEn.isEmpty()) parts.add(subjEn);
// 2. Số lượng + Xung quanh
if (!slots.surrounding.isEmpty()) {
String surrEn = mapSlotToEn(slots.surrounding);
if (!slots.quantity.isEmpty()) {
parts.add("surrounded by exactly " + slots.quantity + " " + surrEn);
} else {
parts.add("surrounded by " + surrEn);
}
}
// 3. Bố cục
if (!slots.layout.isEmpty()) {
parts.add(mapSlotToEn(slots.layout));
}
// 4. Phong cách
if (!slots.style.isEmpty()) {
for (String st : slots.style.split(",")) {
String stEn = mapSlotToEn(st.trim());
if (!stEn.isEmpty()) parts.add(stEn);
}
} else {
parts.add("soft glow, harmonious lighting");
}
// 5. Đẩy qua PromptRouter (GĐ 3) để lấy thông số chủ đề (Person/Object/Landscape...)
String rawCombinedVi = slots.mainSubject + " " + slots.surrounding;
String baseEn = String.join(", ", parts);
String routedEn = PromptRouter.buildEnPrompt((rawCombinedVi + " " + slots.style + " " + slots.layout).trim(), baseEn);
// 6. Ép quy tắc chặn lỗi chuẩn của Sếp
StringBuilder finalPrompt = new StringBuilder(routedEn);
if (!slots.quantity.isEmpty()) {
finalPrompt.append(", exactly ").append(slots.quantity);
}
finalPrompt.append(", no extra, no deformed");
// 7. Các yếu tố Cấm từ bảng 6 ô
for (String forbid : slots.forbidden) {
String fEn = mapSlotToEn(forbid);
if (!fEn.isEmpty()) {
finalPrompt.append(", no ").append(fEn.replaceFirst("^no\s+", ""));
}
}
// Tự động cấm kim tự tháp nếu chủ thể là mắt thánh
if (slots.mainSubject.contains("mắt thánh") && !finalPrompt.toString().contains("no pyramid")) {
finalPrompt.append(", no pyramid, no triangle");
}
return finalPrompt.toString().replaceAll("\s*,\s*", ", ").replaceAll(",+", ",");
}
}
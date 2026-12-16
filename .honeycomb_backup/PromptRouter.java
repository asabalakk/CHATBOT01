import java.text.Normalizer;

public class PromptRouter {
    private static final String[] PERSON_KEYS = {
        "nguoi", "co gai", "chang trai", "em be", "tre em", "thien than", "thien su", "nu than",
        "chien binh", "cong chua", "hoang tu", "nhan vat", "chan dung", "phu nu",
        "dan ong", "thieu nu", "hoc sinh", "bac si", "ca si", "girl", "boy",
        "woman", "man", "baby", "child", "angel", "goddess", "warrior", "portrait", "person"
    };
    private static final String[] ANIMAL_KEYS = {
        "meo", "cho", "rong", "phuong hoang", "chim", "ho", "su tu", "ca", "ngua",
        "tho", "cao", "soi", "buom", "gau", "voi", "khi", "ran", "dai bang", "cu meo",
        "cat", "dog", "dragon", "phoenix", "bird", "tiger", "lion", "fish", "horse", "wolf", "fox"
    };
    private static final String[] OBJECT_KEYS = {
        "ly", "coc", "cafe", "ca phe", "tra", "banh", "xe", "dong ho", "dien thoai",
        "kiem", "sung", "nha", "sach", "den", "nhan", "vong", "binh", "tui", "giay", "mat thanh",
        "cup", "coffee", "tea", "cake", "car", "watch", "phone", "sword", "book", "lamp"
    };
    private static final String[] PLANT_KEYS = {
        "hoa", "cay", "rung", "la", "sen", "hong", "dao", "mai", "cuc", "lan",
        "bonsai", "co", "nam", "vuon", "tre", "truc", "flower", "tree", "forest",
        "rose", "lotus", "cherry blossom", "plant", "garden", "leaf"
    };
    private static final String[] LANDSCAPE_KEYS = {
        "song", "suoi", "may", "nui", "bien", "ho", "thac", "hoang hon", "binh minh",
        "bau troi", "vu tru", "thanh pho", "lang que", "phong canh", "canh dep",
        "dong ruong", "sa mac", "tuyet", "mua", "dem trang", "river", "stream",
        "cloud", "mountain", "sea", "ocean", "lake", "waterfall", "sunset", "sky", "landscape"
    };

    private static String normalize(String input) {
        if (input == null) return "";
        // Đi qua bộ chuẩn hóa Giai đoạn 1 trước, sau đó bỏ dấu để đối chiếu từ khóa
        String step1 = VietnameseNormalizer.normalize(input);
        String temp = step1.toLowerCase().replace("đ", "d");
        temp = Normalizer.normalize(temp, Normalizer.Form.NFD);
        return temp.replaceAll("\\p{InCombiningDiacriticalMarks}+", " ").replaceAll("\\s+", " ").trim();
    }

    public static boolean containsAny(String text, String[] keys) {
        for (String k : keys) {
            if (text.matches(".*\\b" + java.util.regex.Pattern.quote(k) + "\\b.*")) return true;
        }
        return false;
    }

    public static String buildEnPrompt(String rawViPrompt, String translatedEn) {
        String normVi = normalize(rawViPrompt);
        String baseEn = translatedEn.split("\\.")[0].replaceAll("[^a-zA-Z0-9, -]", " ").replaceAll("\\s+", " ").trim();
        if (baseEn.isEmpty()) baseEn = "artistic scene";

        // Thứ tự ưu tiên: Person -> Animal -> Object -> Plant -> Landscape (Fallback)
        if (containsAny(normVi, PERSON_KEYS)) {
            return PersonPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, ANIMAL_KEYS)) {
            return AnimalPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, OBJECT_KEYS)) {
            return ObjectPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, PLANT_KEYS)) {
            return PlantPrompt.enhance(baseEn);
        }
        // Fallback mặc định về Landscape để không bao giờ bị crash
        return LandscapePrompt.enhance(baseEn);
    }

    public static void main(String[] args) {
        System.out.println("Test 1 (Người + Vật): " + buildEnPrompt("mat thanh 12 thien than cam kiem", "holy eye with 12 angels holding swords"));
        System.out.println("Test 2 (Không rõ chủ đề): " + buildEnPrompt("khung canh huyen ao", "magical atmosphere"));
    }
}

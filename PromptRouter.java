import java.text.Normalizer;

public class PromptRouter {
    private static final String[] PERSON_KEYS = {
        "nguoi", "co gai", "chang trai", "em be", "tre em", "thien su", "nu than",
        "chien binh", "cong chua", "hoang tu", "nhan vat", "chan dung", "phu nu",
        "dan ong", "thieu nu", "hoc sinh", "bac si", "ca si", "girl", "boy",
        "woman", "man", "baby", "child", "angel", "goddess", "warrior", "portrait", "person"
    };
    private static final String[] ANIMAL_KEYS = {
        "meo", "cho", "rong", "phuong hoang", "chim", "ho", "su tu", "ca", "ngua",
        "tho", "cao", "soi", "buom", "gau", "voi", "khi", "ran", "dai bang", "cu meo",
        "cat", "dog", "dragon", "phoenix", "bird", "tiger", "lion", "fish", "horse", "wolf", "fox"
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
    private static final String[] OBJECT_KEYS = {
        "ly", "coc", "cafe", "ca phe", "tra", "banh", "xe", "dong ho", "dien thoai",
        "kiem", "sung", "nha", "sach", "den", "nhan", "vong", "binh", "tui", "giay",
        "cup", "coffee", "tea", "cake", "car", "watch", "phone", "sword", "book", "lamp"
    };

    private static String normalize(String input) {
        if (input == null) return "";
        String temp = input.toLowerCase().replace("đ", "d");
        temp = Normalizer.normalize(temp, Normalizer.Form.NFD);
        return temp.replaceAll("\\p{InCombiningDiacriticalMarks}+", " ").replaceAll("\\s+", " ").trim();
    }

    private static boolean containsAny(String text, String[] keys) {
        for (String k : keys) {
            if (text.contains(k)) return true;
        }
        return false;
    }

    public static String buildEnPrompt(String rawViPrompt, String translatedEn) {
        String normVi = normalize(rawViPrompt);
        String baseEn = translatedEn.split("\\.")[0].replaceAll("[^a-zA-Z0-9, -]", " ").replaceAll("\\s+", " ").trim();
        if (baseEn.isEmpty()) baseEn = "artistic scene";

        // Thu tu uu tien: Person -> Animal -> Plant -> Landscape -> Object -> Fallback
        if (containsAny(normVi, PERSON_KEYS)) {
            return PersonPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, ANIMAL_KEYS)) {
            return AnimalPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, PLANT_KEYS)) {
            return PlantPrompt.enhance(baseEn);
        }
        if (containsAny(normVi, LANDSCAPE_KEYS)) {
            return LandscapePrompt.enhance(baseEn);
        }
        if (containsAny(normVi, OBJECT_KEYS)) {
            return ObjectPrompt.enhance(baseEn);
        }
        return FallbackPrompt.enhance(baseEn);
    }
}

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// The single save slot and the settings
final class Save {
    static final Path FILE = System.getProperty("jpackage.app-path") == null ? Path.of("save.json")
        : Path.of(System.getenv().getOrDefault("APPDATA", System.getProperty("user.home")), "EscapeFromHUST", "save.json");

    // Progress.
    boolean storySeen;
    boolean tutorialDone;
    boolean shopTutorialPending;
    boolean shopTutorialDone;
    final Set<Integer> levelsCleared = new TreeSet<>();
    final Map<Integer, Double> bestGrade = new LinkedHashMap<>();
    final Set<Integer> clearedNormal = new TreeSet<>();
    final Set<Integer> clearedPerfect = new TreeSet<>();
    boolean graduated;
    final Map<Integer, Set<Integer>> coinsTaken = new LinkedHashMap<>();
    int bonusCoins;          // first-clear rewards
    int coinsSpent;
    final Set<Weapon> weapons = EnumSet.of(Weapon.PLUS, Weapon.TIMES);
    final Set<Passive> passives = EnumSet.of(Passive.NONE);
    Loadout loadout = Loadout.starter();
    boolean easy;
    // Lớp tài năng picked (only counts once unlocked).
    boolean talent;
    boolean introComicSeen;
    boolean hiddenEndingSeen;

    // Settings.
    int musicVolume = 7;
    int sfxVolume = 8;
    boolean fullScreen = true;
    boolean paperFilter = true;
    final Map<Controls.Action, Integer> keys = new LinkedHashMap<>();
    boolean devMode;

    boolean ownsWeapon(Weapon w) {
        return devMode || weapons.contains(w);
    }

    boolean unlocked(Passive p) {
        if (p.unlock == null || devMode) return true;
        Set<Integer> all = Set.of(App.LEVEL_1, App.LEVEL_2, App.LEVEL_3);
        return switch (p) {
            case HOC_BA -> clearedNormal.containsAll(all);
            case QUAN_HE -> clearedPerfect.containsAll(all);
            default -> false;
        };
    }

    // Lớp tài năng opens once all three levels are cleared on Khó.
    boolean talentUnlocked() {
        return devMode || clearedNormal.containsAll(Set.of(App.LEVEL_1, App.LEVEL_2, App.LEVEL_3));
    }

    boolean talentOn() {
        return talent && !easy && talentUnlocked();
    }

    // What the difficulty picker shows: Lớp tài năng can be picked while locked, marked as such.
    String difficultyPick() {
        return easy ? "Thường" : talent ? (talentUnlocked() ? "Lớp tài năng" : "Lớp tài năng (khóa)") : "Khó";
    }

    boolean pickedLockedTalent() {
        return talent && !easy && !talentUnlocked();
    }

    String difficultyName() {
        return easy ? "Thường" : talentOn() ? "Lớp tài năng" : "Khó";
    }

    boolean ownsPassive(Passive p) {
        if (p == Passive.NONE || devMode) return true;
        return p.unlock != null ? unlocked(p) : passives.contains(p);
    }

    List<Weapon> ownedWeapons() {
        List<Weapon> out = new ArrayList<>();
        for (Weapon w : Weapon.values()) if (ownsWeapon(w)) out.add(w);
        return out;
    }

    List<Passive> ownedPassives() {
        List<Passive> out = new ArrayList<>();
        for (Passive p : Passive.values()) if (ownsPassive(p)) out.add(p);
        return out;
    }

    int wallet() {
        if (devMode) return 99;
        int taken = 0;
        for (Set<Integer> s : coinsTaken.values()) taken += s.size();
        return taken + bonusCoins - coinsSpent;
    }

    Set<Integer> coinsTaken(int level) {
        return coinsTaken.computeIfAbsent(level, k -> new TreeSet<>());
    }

    static Save load() {
        Save s = new Save();
        try {
            if (!Files.exists(FILE)) return s;
            Map<String, String> m = parse(Files.readString(FILE, StandardCharsets.UTF_8));
            s.storySeen = bool(m, "storySeen");
            s.tutorialDone = bool(m, "tutorialDone");
            s.shopTutorialPending = bool(m, "shopTutorialPending");
            s.shopTutorialDone = bool(m, "shopTutorialDone");
            for (String v : list(m, "levelsCleared")) s.levelsCleared.add(Integer.parseInt(v));
            for (String v : list(m, "bestGrade")) {
                String[] kv = v.split(":");
                s.bestGrade.put(Integer.parseInt(kv[0]), Double.parseDouble(kv[1]));
            }
            for (String v : list(m, "coinsTaken")) {
                String[] kv = v.split(":");
                s.coinsTaken(Integer.parseInt(kv[0])).add(Integer.parseInt(kv[1]));
            }
            for (String v : list(m, "clearedNormal")) s.clearedNormal.add(Integer.parseInt(v));
            for (String v : list(m, "clearedPerfect")) s.clearedPerfect.add(Integer.parseInt(v));
            s.graduated = bool(m, "graduated");
            s.bonusCoins = integer(m, "bonusCoins", 0);
            s.coinsSpent = integer(m, "coinsSpent", 0);
            for (String v : list(m, "weapons")) s.weapons.add(Weapon.valueOf(v));
            for (String v : list(m, "passives")) {
                Passive p = passive(v);
                if (p != null) s.passives.add(p);
            }
            List<String> lo = list(m, "loadout");
            if (lo.size() == 3) s.loadout = new Loadout(Weapon.valueOf(lo.get(0)), Weapon.valueOf(lo.get(1)),
                passive(lo.get(2)) == null ? Passive.NONE : passive(lo.get(2)));
            s.easy = bool(m, "easy");
            s.talent = bool(m, "talent");
            s.introComicSeen = bool(m, "introComicSeen");
            s.hiddenEndingSeen = bool(m, "hiddenEndingSeen");
            s.devMode = bool(m, "devMode");
            s.musicVolume = integer(m, "musicVolume", 7);
            s.sfxVolume = integer(m, "sfxVolume", 8);
            s.fullScreen = !m.containsKey("fullScreen") || bool(m, "fullScreen");
            s.paperFilter = !m.containsKey("paperFilter") || bool(m, "paperFilter");
            for (String v : list(m, "keys")) {
                String[] kv = v.split(":");
                s.keys.put(Controls.Action.valueOf(kv[0]), Integer.parseInt(kv[1]));
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("Could not read save.json (" + e.getMessage() + "), starting fresh");
            return new Save();
        }
        return s;
    }

    void write() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("storySeen", storySeen);
        m.put("tutorialDone", tutorialDone);
        m.put("shopTutorialPending", shopTutorialPending);
        m.put("shopTutorialDone", shopTutorialDone);
        m.put("levelsCleared", new ArrayList<>(levelsCleared));
        List<String> grades = new ArrayList<>();
        bestGrade.forEach((k, v) -> grades.add(k + ":" + v));
        m.put("bestGrade", grades);
        List<String> coins = new ArrayList<>();
        coinsTaken.forEach((k, set) -> set.forEach(i -> coins.add(k + ":" + i)));
        m.put("coinsTaken", coins);
        m.put("clearedNormal", new ArrayList<>(clearedNormal));
        m.put("clearedPerfect", new ArrayList<>(clearedPerfect));
        m.put("graduated", graduated);
        m.put("bonusCoins", bonusCoins);
        m.put("coinsSpent", coinsSpent);
        m.put("weapons", new ArrayList<>(weapons));
        m.put("passives", new ArrayList<>(passives));
        m.put("loadout", List.of(loadout.first(), loadout.second(), loadout.passive()));
        m.put("easy", easy);
        m.put("talent", talent);
        m.put("introComicSeen", introComicSeen);
        m.put("hiddenEndingSeen", hiddenEndingSeen);
        m.put("devMode", devMode);
        m.put("musicVolume", musicVolume);
        m.put("sfxVolume", sfxVolume);
        m.put("fullScreen", fullScreen);
        m.put("paperFilter", paperFilter);
        List<String> k = new ArrayList<>();
        keys.forEach((a, code) -> k.add(a + ":" + code));
        m.put("keys", k);
        StringBuilder sb = new StringBuilder("{\n");
        int i = 0;
        for (Map.Entry<String, Object> e : m.entrySet()) {
            sb.append("  \"").append(e.getKey()).append("\": ").append(json(e.getValue()));
            sb.append(++i < m.size() ? ",\n" : "\n");
        }
        sb.append("}\n");
        try {
            if (FILE.getParent() != null) Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not write save.json: " + e.getMessage());
        }
    }

    private static String json(Object v) {
        if (v instanceof List<?> list) {
            StringBuilder sb = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) sb.append(", ");
                sb.append('"').append(list.get(i)).append('"');
            }
            return sb.append(']').toString();
        }
        if (v instanceof String s) return '"' + s + '"';
        return String.valueOf(v);
    }

    private static final Pattern ENTRY = Pattern.compile("\"(\\w+)\"\\s*:\\s*(\\[[^\\]]*\\]|\"[^\"]*\"|[^,}\\s]+)");

    private static Map<String, String> parse(String text) {
        Map<String, String> m = new LinkedHashMap<>();
        Matcher matcher = ENTRY.matcher(text);
        while (matcher.find()) m.put(matcher.group(1), matcher.group(2));
        return m;
    }

    private static Passive passive(String name) {
        try {
            return Passive.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;              // an old charm from before passives
        }
    }

    private static boolean bool(Map<String, String> m, String key) {
        return "true".equals(m.get(key));
    }

    private static int integer(Map<String, String> m, String key, int fallback) {
        try {
            return Integer.parseInt(m.get(key));
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static List<String> list(Map<String, String> m, String key) {
        List<String> out = new ArrayList<>();
        String v = m.get(key);
        if (v == null || !v.startsWith("[")) return out;
        Matcher q = Pattern.compile("\"([^\"]*)\"").matcher(v);
        while (q.find()) out.add(q.group(1));
        return out;
    }
}

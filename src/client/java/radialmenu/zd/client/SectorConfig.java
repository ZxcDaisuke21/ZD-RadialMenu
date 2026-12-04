package radialmenu.zd.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SectorConfig {
    public static final Logger LOGGER = LoggerFactory.getLogger("zdradialmenu");

    public static class Sector {
        public String name = "";
        public String command = "";
        public String icon = "";
        public String type = "command";
        public String keyBinding = "";

        public int nameColor = 0;
        public Sector[] children = new Sector[0];
    }

    public static class CustomCell {
        public int dx = 0;
        public int dy = 0;
        public int w = 56;
        public int h = 48;
        public int color = 0x60808080;
        public String shape = "rect";
        public boolean[][] shapeMask;
        public int shapeRef = 0;
    }


    public static class CustomShape {
        public int id = 0;
        public boolean[][] mask;
    }

    public static class ConfigFile {
        public String skin = "CLASSIC";
        public String submenuMode = "OVERLAY";

        public boolean soundsEnabled = true;

        public boolean hoverSoundOn = true;

        public boolean emptyNumbers = true;

        public boolean smoothUI = false;

        public boolean panelsEnabled = true;

        public boolean animationsEnabled = true;
        public int sectorCount = 6;
        public Sector[] sectors = new Sector[6];
        public CustomCell[] customLayout = new CustomCell[0];

        public int[] customPalette;

        public List<CustomShape> customShapes;

        public int gradientStart = 0;
        public int gradientEnd = 0;

        public String gradientMode = "RADIAL";

        public boolean contourEnabled = false;
        public int contourStart = 0;
        public int contourEnd = 0;
    }

    public static Sector[] sectors = new Sector[6];
    public static int sectorCount = 6;
    public static String skin = "CLASSIC";
    public static String submenuMode = "OVERLAY";
    public static boolean soundsEnabled = true;
    public static boolean hoverSoundOn = true;
    public static boolean emptyNumbers = true;
    public static boolean smoothUI = false;
    public static boolean panelsEnabled = true;
    public static boolean animationsEnabled = true;
    public static CustomCell[] customLayout = new CustomCell[0];
    public static int[] customPalette = null;
    public static List<CustomShape> customShapes = new ArrayList<>();
    public static int gradientStart = 0;
    public static int gradientEnd = 0;
    public static String gradientMode = "RADIAL";
    public static boolean contourEnabled = false;
    public static int contourStart = 0;
    public static int contourEnd = 0;



    private static final Map<Integer, Sector> removedSectors = new HashMap<>();
    private static final Map<Integer, CustomCell> removedCells = new HashMap<>();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, ItemStack> ICON_CACHE = new HashMap<>();

    static {
        for (int i = 0; i < sectors.length; i++) {
            sectors[i] = new Sector();
        }
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("zdradialmenu.json");
    }


    public static int nameColorOf(Sector s) {
        return s == null || s.nameColor == 0 ? 0xFFFFFFFF : s.nameColor;
    }



    public static int[] palette() {
        if (customPalette == null || customPalette.length != 12) {
            customPalette = new int[12];
        }
        for (int i = 0; i < 12; i++) {
            if (i < MenuSkin.SWATCHES.length) {
                if (customPalette[i] == 0) customPalette[i] = MenuSkin.SWATCHES[i];
            } else if (customPalette[i] == 0) {
                customPalette[i] = 0xFF808080;
            }
        }
        return customPalette;
    }

    public static void load() {
        sectorCount = 6;
        sectors = new Sector[6];
        for (int i = 0; i < sectors.length; i++) {
            sectors[i] = new Sector();
        }
        skin = "CLASSIC";
        submenuMode = "OVERLAY";
        soundsEnabled = true;
        hoverSoundOn = true;
        emptyNumbers = true;
        smoothUI = false;
        panelsEnabled = true;
        animationsEnabled = true;
        customLayout = new CustomCell[0];
        customPalette = null;
        customShapes = new ArrayList<>();
        gradientStart = 0;
        gradientEnd = 0;
        gradientMode = "RADIAL";
        contourEnabled = false;
        contourStart = 0;
        contourEnd = 0;
        ICON_CACHE.clear();
        try {
            Path p = path();
            LOGGER.info("[ZDRM] load: читаю {}", p);
            if (Files.exists(p)) {
                String text = Files.readString(p);
                boolean loaded = false;
                try {
                    ConfigFile cf = GSON.fromJson(text, ConfigFile.class);
                    if (cf != null && cf.sectors != null) {
                        applyConfig(cf);
                        loaded = true;
                    }
                } catch (Exception ignored) {
                }
                if (!loaded) {
                    Sector[] arr = GSON.fromJson(text, Sector[].class);
                    if (arr != null) {
                        sectorCount = Math.min(10, Math.max(1, arr.length));
                        sectors = new Sector[sectorCount];
                        for (int i = 0; i < sectorCount; i++) {
                            sectors[i] = i < arr.length && arr[i] != null ? arr[i] : new Sector();
                        }
                        applyLogging();
                    }
                } else {
                    applyLogging();
                }
            } else {
                LOGGER.info("[ZDRM] load: файла нет, стартую с пустыми слотами");
            }
        } catch (Exception e) {
            LOGGER.error("[ZDRM] load: ошибка", e);
        }
        LOGGER.info("[ZDRM] load: skin='{}', submenuMode='{}', sounds={}, hoverSound={}, numbers={}, smooth={}, panels={}, anims={}, слотов={}, customCells={}, shapes={}, grad={}..{} mode='{}', контур={} {}..{}",
                skin, submenuMode, soundsEnabled, hoverSoundOn, emptyNumbers, smoothUI, panelsEnabled, animationsEnabled,
                sectorCount, customLayout.length, customShapes.size(),
                String.format("%08X", gradientStart), String.format("%08X", gradientEnd), gradientMode,
                contourEnabled, String.format("%08X", contourStart), String.format("%08X", contourEnd));
    }

    private static void applyLogging() {
        for (int i = 0; i < sectors.length; i++) {
            LOGGER.info("[ZDRM] load: слот {} type='{}' icon='{}' name='{}' nameColor={}",
                    i, sectors[i].type, sectors[i].icon, sectors[i].name,
                    String.format("%08X", sectors[i].nameColor));
        }
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            ConfigFile cf = new ConfigFile();
            cf.skin = skin;
            cf.submenuMode = submenuMode;
            cf.soundsEnabled = soundsEnabled;
            cf.hoverSoundOn = hoverSoundOn;
            cf.emptyNumbers = emptyNumbers;
            cf.smoothUI = smoothUI;
            cf.panelsEnabled = panelsEnabled;
            cf.animationsEnabled = animationsEnabled;
            cf.sectorCount = sectorCount;
            cf.sectors = sectors;
            cf.customLayout = customLayout;
            cf.customPalette = customPalette;
            cf.customShapes = customShapes;
            cf.gradientStart = gradientStart;
            cf.gradientEnd = gradientEnd;
            cf.gradientMode = gradientMode;
            cf.contourEnabled = contourEnabled;
            cf.contourStart = contourStart;
            cf.contourEnd = contourEnd;
            Files.writeString(path(), GSON.toJson(cf));
            LOGGER.info("[ZDRM] save: skin='{}', submenuMode='{}', sounds={}, hoverSound={}, numbers={}, smooth={}, panels={}, anims={}, слотов={}, customCells={}, shapes={}, grad={}..{} mode='{}', контур={} {}..{}",
                    skin, submenuMode, soundsEnabled, hoverSoundOn, emptyNumbers, smoothUI, panelsEnabled, animationsEnabled,
                    sectorCount, customLayout.length, customShapes.size(),
                    String.format("%08X", gradientStart), String.format("%08X", gradientEnd), gradientMode,
                    contourEnabled, String.format("%08X", contourStart), String.format("%08X", contourEnd));
            ICON_CACHE.clear();
        } catch (Exception e) {
            LOGGER.error("[ZDRM] save: ошибка", e);
        }
    }



    public static void setSectorCount(int n) {
        n = Math.max(1, Math.min(10, n));
        if (n == sectors.length) return;
        ensureCustomCells();
        if (n < sectors.length) {
            for (int i = n; i < sectors.length; i++) {
                removedSectors.put(i, sectors[i]);
                if (i < customLayout.length && customLayout[i] != null) removedCells.put(i, customLayout[i]);
            }
            Sector[] arr = new Sector[n];
            System.arraycopy(sectors, 0, arr, 0, n);
            sectors = arr;
            sectorCount = n;
            CustomCell[] cells = new CustomCell[n];
            System.arraycopy(customLayout, 0, cells, 0, n);
            customLayout = cells;
        } else {
            Sector[] arr = new Sector[n];
            for (int i = 0; i < n; i++) {
                if (i < sectors.length) {
                    arr[i] = sectors[i];
                } else {
                    Sector rs = removedSectors.remove(i);
                    arr[i] = rs != null ? rs : new Sector();
                }
            }
            sectors = arr;
            sectorCount = n;
            ensureCustomCells();
        }
        LOGGER.info("[ZDRM] слотов стало {}", n);
    }


    public static void resetAllSectors() {
        for (int i = 0; i < sectors.length; i++) {
            sectors[i] = new Sector();
        }

        removedSectors.clear();
        removedCells.clear();
        ICON_CACHE.clear();
        save();
        LOGGER.info("[ZDRM] все слоты сброшены");
    }


    public static void addCustomCell() {
        ensureCustomCells();
        CustomCell[] old = customLayout;
        CustomCell[] next = new CustomCell[old.length + 1];
        System.arraycopy(old, 0, next, 0, old.length);
        next[old.length] = MenuSkin.defaultCell(old.length, old.length + 1);
        customLayout = next;
    }


    public static void removeCustomCell(int index) {
        ensureCustomCells();
        if (customLayout.length <= 1) return;
        int idx = Math.max(0, Math.min(index, customLayout.length - 1));
        CustomCell[] next = new CustomCell[customLayout.length - 1];
        for (int i = 0, j = 0; i < customLayout.length; i++) {
            if (i != idx) next[j++] = customLayout[i];
        }
        customLayout = next;
    }


    public static void resetCustomLayout() {
        int n = customLayout == null ? 6 : customLayout.length;
        CustomCell[] next = new CustomCell[n];
        for (int i = 0; i < n; i++) {
            next[i] = MenuSkin.defaultCell(i, n);
        }
        customLayout = next;
    }

    public static void ensureCustomCells() {
        if (customLayout == null) customLayout = new CustomCell[0];
        if (customLayout.length != sectors.length) {
            CustomCell[] arr = new CustomCell[sectors.length];
            for (int i = 0; i < arr.length; i++) {
                if (i < customLayout.length && customLayout[i] != null) {
                    arr[i] = customLayout[i];
                } else {
                    CustomCell rc = removedCells.remove(i);
                    arr[i] = rc != null ? rc : MenuSkin.defaultCell(i, sectors.length);
                }
            }
            customLayout = arr;
        }
    }



    public static class ProfileFile {
        public Map<String, String> profiles = new LinkedHashMap<>();
    }

    private static Path profilesPath() {
        return FabricLoader.getInstance().getConfigDir().resolve("zdradialmenu_profiles.json");
    }

    private static Map<String, String> readProfiles() {
        try {
            Path p = profilesPath();
            if (Files.exists(p)) {
                ProfileFile pf = GSON.fromJson(Files.readString(p), ProfileFile.class);
                if (pf != null && pf.profiles != null) return new LinkedHashMap<>(pf.profiles);
            }
        } catch (Exception e) {
            LOGGER.error("[ZDRM] profiles: ошибка чтения", e);
        }
        return new LinkedHashMap<>();
    }

    private static void writeProfiles(Map<String, String> all) {
        try {
            ProfileFile pf = new ProfileFile();
            pf.profiles = all;
            Files.createDirectories(profilesPath().getParent());
            Files.writeString(profilesPath(), GSON.toJson(pf));
        } catch (Exception e) {
            LOGGER.error("[ZDRM] profiles: ошибка записи", e);
        }
    }

    public static List<String> profileNames() {
        return new ArrayList<>(readProfiles().keySet());
    }

    public static void saveProfile(String name) {
        name = name == null ? "" : name.trim();
        if (name.isEmpty()) return;
        Map<String, String> all = readProfiles();
        all.put(name, GSON.toJson(snapshot()));
        writeProfiles(all);
        LOGGER.info("[ZDRM] профиль сохранён: '{}'", name);
    }

    public static boolean deleteProfile(String name) {
        Map<String, String> all = readProfiles();
        if (all.remove(name) == null) return false;
        writeProfiles(all);
        LOGGER.info("[ZDRM] профиль удалён: '{}'", name);
        return true;
    }

    public static boolean loadProfile(String name) {
        Map<String, String> all = readProfiles();
        String json = name == null ? null : all.get(name.trim());
        if (json == null) return false;
        try {
            ConfigFile cf = GSON.fromJson(json, ConfigFile.class);
            if (cf == null || cf.sectors == null) return false;
            applyConfig(cf);
            save();
            LOGGER.info("[ZDRM] профиль загружен: '{}'", name);
            return true;
        } catch (Exception e) {
            LOGGER.error("[ZDRM] loadProfile: ошибка", e);
            return false;
        }
    }


    private static ConfigFile snapshot() {
        ConfigFile cf = new ConfigFile();
        cf.skin = skin;
        cf.submenuMode = submenuMode;
        cf.soundsEnabled = soundsEnabled;
        cf.hoverSoundOn = hoverSoundOn;
        cf.emptyNumbers = emptyNumbers;
        cf.smoothUI = smoothUI;
        cf.panelsEnabled = panelsEnabled;
        cf.animationsEnabled = animationsEnabled;
        cf.sectorCount = sectorCount;
        cf.sectors = sectors;
        cf.customLayout = customLayout;
        cf.customPalette = customPalette;
        cf.customShapes = customShapes;
        cf.gradientStart = gradientStart;
        cf.gradientEnd = gradientEnd;
        cf.gradientMode = gradientMode;
        cf.contourEnabled = contourEnabled;
        cf.contourStart = contourStart;
        cf.contourEnd = contourEnd;
        return cf;
    }


    private static void applyConfig(ConfigFile cf) {
        skin = cf.skin == null ? "CLASSIC" : cf.skin;
        submenuMode = cf.submenuMode == null || cf.submenuMode.isEmpty()
                ? "OVERLAY" : cf.submenuMode;


        if (!"DONUT".equals(skin)) {
            submenuMode = "OVERLAY";
        } else if (!"OVERLAY".equals(submenuMode) && !"SEPARATE".equals(submenuMode)) {
            submenuMode = "OVERLAY";
        }
        soundsEnabled = cf.soundsEnabled;
        hoverSoundOn = cf.hoverSoundOn;
        emptyNumbers = cf.emptyNumbers;
        smoothUI = cf.smoothUI;
        panelsEnabled = cf.panelsEnabled;
        animationsEnabled = cf.animationsEnabled;
        customLayout = cf.customLayout == null ? new CustomCell[0] : cf.customLayout;
        for (int i = 0; i < customLayout.length; i++) {
            if (customLayout[i] == null) customLayout[i] = new CustomCell();
            if (customLayout[i].shapeRef < 0) customLayout[i].shapeRef = 0;
        }
        customPalette = cf.customPalette;
        customShapes = cf.customShapes == null ? new ArrayList<>() : cf.customShapes;

        for (int i = customShapes.size() - 1; i >= 0; i--) {
            CustomShape s = customShapes.get(i);
            if (s == null || s.mask == null || s.mask.length < 4 || s.mask.length > 64
                    || s.mask[0] == null || s.mask.length != s.mask[0].length) {
                customShapes.remove(i);
            }
        }
        gradientStart = cf.gradientStart;
        gradientEnd = cf.gradientEnd;
        gradientMode = "CIRCULAR".equals(cf.gradientMode) ? "CIRCULAR" : "RADIAL";
        contourEnabled = cf.contourEnabled;
        contourStart = cf.contourStart;
        contourEnd = cf.contourEnd;
        int n = cf.sectorCount;
        if (n < 1 || n > 10) {
            n = Math.min(10, Math.max(1, cf.sectors.length));
        }
        sectorCount = n;
        sectors = new Sector[n];
        for (int i = 0; i < n; i++) {
            sectors[i] = i < cf.sectors.length && cf.sectors[i] != null ? cf.sectors[i] : new Sector();
        }
        for (int i = 0; i < sectors.length; i++) {
            if (sectors[i].children == null) sectors[i].children = new Sector[0];
            if (sectors[i].icon == null) sectors[i].icon = "";
        }

        removedSectors.clear();
        removedCells.clear();
        ICON_CACHE.clear();
    }



    public static void ensureCustomShapes() {
        if (customShapes == null) customShapes = new ArrayList<>();
    }

    public static CustomShape addCustomShape(int id, boolean[][] mask) {
        ensureCustomShapes();
        CustomShape s = new CustomShape();
        s.id = id;
        s.mask = mask;
        customShapes.add(s);
        save();
        return s;
    }

    public static void removeCustomShape(int index) {
        ensureCustomShapes();
        if (index < 0 || index >= customShapes.size()) return;
        int removedId = customShapes.get(index).id;
        customShapes.remove(index);

        if (customLayout != null) {
            for (CustomCell c : customLayout) {
                if (c != null && c.shapeRef == removedId) c.shapeRef = 0;
            }
        }
        save();
    }

    public static CustomShape findShape(int id) {
        ensureCustomShapes();
        for (CustomShape s : customShapes) {
            if (s.id == id) return s;
        }
        return null;
    }

    public static ItemStack iconStack(Sector s) {
        if (s == null) return ItemStack.EMPTY;
        String icon = s.icon == null ? "" : s.icon.trim();
        if (icon.isEmpty()) return ItemStack.EMPTY;

        ItemStack cached = ICON_CACHE.get(icon);
        if (cached != null) return cached;

        ItemStack result;
        try {
            Identifier id = Identifier.of(icon);
            Item item = Registries.ITEM.get(id);
            if (id.equals(Registries.ITEM.getId(item))) {
                result = new ItemStack(item);
            } else {
                LOGGER.info("[ZDRM] iconStack: '{}' в реестре НЕ найден", icon);
                result = ItemStack.EMPTY;
            }
        } catch (Exception e) {
            LOGGER.info("[ZDRM] iconStack: '{}' не парсится: {}", icon, e.toString());
            result = ItemStack.EMPTY;
        }
        ICON_CACHE.put(icon, result);
        return result;
    }
}

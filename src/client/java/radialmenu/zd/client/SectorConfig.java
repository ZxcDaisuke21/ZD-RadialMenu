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

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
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
        public int gradientQuality = 1;
        public boolean lowPowerMode = false;
        public boolean glowEnabled = true;
        public int glowColor = 0xFFFFFF;
        public int glowIntensity = 60;
        public int glowRadius = 6;
        public int animationSpeed = 100;
        public int menuSize = 100;
        public int centerSize = 100;
        public int maxSubmenuDepth = 3;
        public boolean rightClickBack = true;
        public boolean editorLocked = false;
        public boolean rgbCycleEnabled = false;
        public int rgbSpeed = 50;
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
    public static int gradientQuality = 1;
    public static boolean lowPowerMode = false;
    public static boolean glowEnabled = true;
    public static int glowColor = 0xFFFFFF;
    public static int glowIntensity = 60;
    public static int glowRadius = 6;
    public static int animationSpeed = 100;
    public static int menuSize = 100;
    public static int centerSize = 100;
    public static int maxSubmenuDepth = 3;
    public static boolean rightClickBack = true;
    public static boolean editorLocked = false;
    public static boolean rgbCycleEnabled = false;
    public static int rgbSpeed = 50;

    private static final Map<Integer, Sector> removedSectors = new HashMap<>();
    private static final Map<Integer, CustomCell> removedCells = new HashMap<>();
    private static final Deque<String> undoHistory = new ArrayDeque<>();
    private static final Deque<String> redoHistory = new ArrayDeque<>();
    private static final int HISTORY_LIMIT = 40;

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

    public static int clampInt(int v, int min, int max) {
        return v < min ? min : Math.min(max, v);
    }

    public static double menuScale() {
        return clampInt(menuSize, 50, 200) / 100.0;
    }

    public static double centerScale() {
        return clampInt(centerSize, 50, 200) / 100.0;
    }

    public static int nameColorOf(Sector s) {
        return s == null || s.nameColor == 0 ? 0xFFFFFFFF : s.nameColor;
    }

    public static Sector[] validChildren(Sector s) {
        if (s == null || s.children == null) return new Sector[0];
        Sector[] out = new Sector[s.children.length];
        for (int i = 0; i < out.length; i++) {
            out[i] = s.children[i] != null ? s.children[i] : new Sector();
        }
        return out;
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

    public static CustomCell copyCell(CustomCell src) {
        if (src == null) return null;
        CustomCell c = new CustomCell();
        c.dx = src.dx;
        c.dy = src.dy;
        c.w = src.w;
        c.h = src.h;
        c.color = src.color;
        c.shape = src.shape;
        c.shapeRef = src.shapeRef;
        if (src.shapeMask != null) {
            c.shapeMask = new boolean[src.shapeMask.length][];
            for (int i = 0; i < src.shapeMask.length; i++) {
                c.shapeMask[i] = src.shapeMask[i] != null ? src.shapeMask[i].clone() : null;
            }
        }
        return c;
    }

    public static void load() {
        undoHistory.clear();
        redoHistory.clear();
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
        gradientQuality = 1;
        lowPowerMode = false;
        glowEnabled = true;
        glowColor = 0xFFFFFF;
        glowIntensity = 60;
        glowRadius = 6;
        animationSpeed = 100;
        menuSize = 100;
        centerSize = 100;
        maxSubmenuDepth = 3;
        rightClickBack = true;
        editorLocked = false;
        rgbCycleEnabled = false;
        rgbSpeed = 50;
        ICON_CACHE.clear();
        MenuSkin.invalidateGeometryCache();
        try {
            Path p = path();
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
                        validateSectors();
                    }
                }
                LOGGER.info("[ZDRM] конфигурация загружена");
            } else {
                LOGGER.info("[ZDRM] файла конфигурации нет, применены значения по умолчанию");
            }
        } catch (Exception e) {
            LOGGER.error("[ZDRM] load: ошибка", e);
        }
    }

    private static void validateSectors() {
        normalizeSectors(sectors, 0);
    }

    private static void normalizeSectors(Sector[] values, int depth) {
        if (values == null) return;
        for (int i = 0; i < values.length; i++) {
            Sector sector = values[i];
            if (sector == null) sector = values[i] = new Sector();
            if (sector.type == null || sector.type.isBlank()) sector.type = "command";
            if (!sector.type.equals("command") && !sector.type.equals("key")
                    && !sector.type.equals("submenu") && !sector.type.equals("profile")) {
                sector.type = "command";
            }
            if (sector.icon == null) sector.icon = "";
            if (sector.name == null) sector.name = "";
            if (sector.command == null) sector.command = "";
            if (sector.keyBinding == null) sector.keyBinding = "";
            if (sector.children == null) sector.children = new Sector[0];
            if (depth >= 8) sector.children = new Sector[0];
            else normalizeSectors(sector.children, depth + 1);
        }
    }

    /** Creates an independent copy of a sector, including all nested submenu entries. */
    public static Sector copySector(Sector source) {
        if (source == null) return new Sector();
        Sector copy = GSON.fromJson(GSON.toJson(source), Sector.class);
        if (copy == null) return new Sector();
        Sector[] holder = new Sector[]{copy};
        normalizeSectors(holder, 0);
        return holder[0];
    }

    /** Inserts a deep copy immediately after index. The caller owns the returned array. */
    public static Sector[] duplicateSector(Sector[] source, int index) {
        if (source == null || source.length == 0 || source.length >= 10
                || index < 0 || index >= source.length) return source;
        Sector[] result = new Sector[source.length + 1];
        System.arraycopy(source, 0, result, 0, index + 1);
        result[index + 1] = copySector(source[index]);
        System.arraycopy(source, index + 1, result, index + 2, source.length - index - 1);
        return result;
    }

    /** Captures the current configuration before a user-initiated editor action. */
    public static void recordHistory() {
        String current = GSON.toJson(snapshot());
        if (!undoHistory.isEmpty() && undoHistory.peekLast().equals(current)) return;
        undoHistory.addLast(current);
        while (undoHistory.size() > HISTORY_LIMIT) undoHistory.removeFirst();
        redoHistory.clear();
    }

    public static boolean canUndo() { return !undoHistory.isEmpty(); }
    public static boolean canRedo() { return !redoHistory.isEmpty(); }

    public static boolean undo() {
        if (undoHistory.isEmpty()) return false;
        redoHistory.addLast(GSON.toJson(snapshot()));
        String previous = undoHistory.removeLast();
        ConfigFile config = GSON.fromJson(previous, ConfigFile.class);
        if (config == null) return false;
        applyConfig(config);
        save();
        return true;
    }

    public static boolean redo() {
        if (redoHistory.isEmpty()) return false;
        undoHistory.addLast(GSON.toJson(snapshot()));
        String next = redoHistory.removeLast();
        ConfigFile config = GSON.fromJson(next, ConfigFile.class);
        if (config == null) return false;
        applyConfig(config);
        save();
        return true;
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            Files.writeString(path(), GSON.toJson(snapshot()));
            ICON_CACHE.clear();
            MenuSkin.invalidateGeometryCache();
        } catch (Exception e) {
            LOGGER.error("[ZDRM] save: ошибка", e);
        }
    }

    public static void setSectorCount(int n) {
        n = clampInt(n, 1, 10);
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
        save();
    }

    public static void resetAllSectors() {
        for (int i = 0; i < sectors.length; i++) {
            sectors[i] = new Sector();
        }
        removedSectors.clear();
        removedCells.clear();
        ICON_CACHE.clear();
        MenuSkin.invalidateGeometryCache();
        save();
    }

    public static void addCustomCell() {
        ensureCustomCells();
        CustomCell[] old = customLayout;
        CustomCell[] next = new CustomCell[old.length + 1];
        System.arraycopy(old, 0, next, 0, old.length);
        next[old.length] = copyCell(MenuSkin.defaultCell(old.length, old.length + 1));
        customLayout = next;
        MenuSkin.invalidateGeometryCache();
    }

    public static void removeCustomCell(int index) {
        ensureCustomCells();
        if (customLayout.length <= 1) return;
        int idx = clampInt(index, 0, customLayout.length - 1);
        CustomCell[] next = new CustomCell[customLayout.length - 1];
        for (int i = 0, j = 0; i < customLayout.length; i++) {
            if (i != idx) next[j++] = customLayout[i];
        }
        customLayout = next;
        MenuSkin.invalidateGeometryCache();
    }

    public static void resetCustomLayout() {
        int n = customLayout == null ? 6 : customLayout.length;
        CustomCell[] next = new CustomCell[n];
        for (int i = 0; i < n; i++) {
            next[i] = copyCell(MenuSkin.defaultCell(i, n));
        }
        customLayout = next;
        MenuSkin.invalidateGeometryCache();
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
                    arr[i] = rc != null ? rc : copyCell(MenuSkin.defaultCell(i, sectors.length));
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
    }

    public static boolean deleteProfile(String name) {
        Map<String, String> all = readProfiles();
        if (all.remove(name) == null) return false;
        writeProfiles(all);
        return true;
    }

    public static boolean renameProfile(String from, String to) {
        from = from == null ? "" : from.trim();
        to = to == null ? "" : to.trim();
        if (from.isEmpty() || to.isEmpty()) return false;
        Map<String, String> all = readProfiles();
        if (!from.equals(to) && all.containsKey(to)) return false;
        String data = all.get(from);
        if (data == null) return false;
        if (!from.equals(to)) {
            all.remove(from);
            all.put(to, data);
        }
        writeProfiles(all);
        return true;
    }

    public static boolean copyProfile(String from, String to) {
        from = from == null ? "" : from.trim();
        to = to == null ? "" : to.trim();
        if (from.isEmpty() || to.isEmpty()) return false;
        Map<String, String> all = readProfiles();
        String data = all.get(from);
        if (data == null) return false;
        all.put(to, data);
        writeProfiles(all);
        return true;
    }

    private static String safeName(String s) {
        return s.replaceAll("[^A-Za-z0-9_-]", "_");
    }

    public static boolean exportProfile(String name) {
        String json = readProfiles().get(name == null ? "" : name.trim());
        if (json == null) return false;
        try {
            Path p = FabricLoader.getInstance().getConfigDir()
                    .resolve("zdradialmenu_profile_" + safeName(name.trim()) + ".json");
            Files.writeString(p, json);
            return true;
        } catch (Exception e) {
            LOGGER.error("[ZDRM] profiles: ошибка экспорта", e);
            return false;
        }
    }

    public static int importProfiles() {
        File dir = FabricLoader.getInstance().getConfigDir().toFile();
        File[] list = dir.listFiles();
        if (list == null) return 0;
        String prefix = "zdradialmenu_profile_";
        Map<String, String> all = readProfiles();
        int n = 0;
        for (File f : list) {
            String fn = f.getName();
            if (!f.isFile() || !fn.startsWith(prefix) || !fn.endsWith(".json")) continue;
            String name = fn.substring(prefix.length(), fn.length() - 5);
            if (name.isEmpty()) continue;
            try {
                String text = Files.readString(f.toPath());
                if (GSON.fromJson(text, ConfigFile.class) == null) continue;
                all.put(name, text);
                n++;
            } catch (Exception ignored) {
            }
        }
        if (n > 0) writeProfiles(all);
        return n;
    }

    public static boolean loadProfile(String name) {
        Map<String, String> all = readProfiles();
        String json = name == null ? null : all.get(name.trim());
        if (json == null) return false;
        try {
            ConfigFile cf = GSON.fromJson(json, ConfigFile.class);
            if (cf == null || cf.sectors == null) return false;
            saveProfile("_backup");
            applyConfig(cf);
            save();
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
        cf.gradientQuality = gradientQuality;
        cf.lowPowerMode = lowPowerMode;
        cf.glowEnabled = glowEnabled;
        cf.glowColor = glowColor;
        cf.glowIntensity = glowIntensity;
        cf.glowRadius = glowRadius;
        cf.animationSpeed = animationSpeed;
        cf.menuSize = menuSize;
        cf.centerSize = centerSize;
        cf.maxSubmenuDepth = maxSubmenuDepth;
        cf.rightClickBack = rightClickBack;
        cf.editorLocked = editorLocked;
        cf.rgbCycleEnabled = rgbCycleEnabled;
        cf.rgbSpeed = rgbSpeed;
        return cf;
    }

    private static boolean[][] sanitizeMask(boolean[][] mask, int n) {
        if (mask == null) return null;
        boolean[][] out = new boolean[n][n];
        boolean ragged = false;
        for (int y = 0; y < Math.min(n, mask.length); y++) {
            boolean[] row = mask[y];
            if (row == null) {
                ragged = true;
                continue;
            }
            if (row.length != n) ragged = true;
            for (int x = 0; x < Math.min(n, row.length); x++) {
                out[y][x] = row[x];
            }
        }
        return ragged ? out : mask;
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
            CustomCell cell = customLayout[i];
            cell.w = clampInt(cell.w, 8, 160);
            cell.h = clampInt(cell.h, 8, 120);
            cell.dx = clampInt(cell.dx, -512, 512);
            cell.dy = clampInt(cell.dy, -512, 512);
            if (cell.shape == null || cell.shape.isBlank()) cell.shape = "rect";
            if (cell.shapeRef < 0) cell.shapeRef = 0;
            if (cell.shapeMask != null
                    && (cell.shapeMask.length < 4 || cell.shapeMask.length > 64)) {
                cell.shapeMask = null;
            }
            if (cell.shapeMask != null) {
                cell.shapeMask = sanitizeMask(cell.shapeMask, cell.shapeMask.length);
            }
        }
        customPalette = cf.customPalette;
        customShapes = cf.customShapes == null ? new ArrayList<>() : cf.customShapes;
        for (int i = customShapes.size() - 1; i >= 0; i--) {
            CustomShape s = customShapes.get(i);
            if (s == null || s.mask == null || s.mask.length < 4 || s.mask.length > 64) {
                customShapes.remove(i);
                continue;
            }
            s.mask = sanitizeMask(s.mask, s.mask.length);
        }
        gradientStart = cf.gradientStart;
        gradientEnd = cf.gradientEnd;
        gradientMode = "CIRCULAR".equals(cf.gradientMode) ? "CIRCULAR" : "RADIAL";
        contourEnabled = cf.contourEnabled;
        contourStart = cf.contourStart;
        contourEnd = cf.contourEnd;
        gradientQuality = clampInt(cf.gradientQuality, 0, 2);
        lowPowerMode = cf.lowPowerMode;
        glowEnabled = cf.glowEnabled;
        glowColor = cf.glowColor == 0 ? 0xFFFFFF : cf.glowColor & 0xFFFFFF;
        glowIntensity = clampInt(cf.glowIntensity, 0, 100);
        glowRadius = clampInt(cf.glowRadius, 2, 24);
        animationSpeed = clampInt(cf.animationSpeed, 50, 200);
        menuSize = clampInt(cf.menuSize, 50, 200);
        centerSize = clampInt(cf.centerSize, 50, 200);
        maxSubmenuDepth = clampInt(cf.maxSubmenuDepth, 1, 6);
        rightClickBack = cf.rightClickBack;
        editorLocked = cf.editorLocked;
        rgbCycleEnabled = cf.rgbCycleEnabled;
        rgbSpeed = clampInt(cf.rgbSpeed, 10, 200);
        Sector[] sourceSectors = cf.sectors == null ? new Sector[0] : cf.sectors;
        int n = cf.sectorCount;
        if (n < 1 || n > 10) {
            n = Math.min(10, Math.max(1, sourceSectors.length));
        }
        sectorCount = n;
        sectors = new Sector[n];
        for (int i = 0; i < n; i++) {
            sectors[i] = i < sourceSectors.length && sourceSectors[i] != null
                    ? sourceSectors[i] : new Sector();
        }
        validateSectors();
        removedSectors.clear();
        removedCells.clear();
        ICON_CACHE.clear();
        MenuSkin.invalidateGeometryCache();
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
        MenuSkin.invalidateGeometryCache();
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
                result = ItemStack.EMPTY;
            }
        } catch (Exception e) {
            result = ItemStack.EMPTY;
        }
        ICON_CACHE.put(icon, result);
        return result;
    }
}

package radialmenu.zd.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class SkinPresets {
    public static final class Cell {
        public int dx, dy, w, h;
        public int color = 0x60808080;
        public String shape = "rect";
        public boolean[][] shapeMask;
        public int shapeRef = 0;
    }

    public static final class Preset {
        public String name = "";
        public String desc = "";
        public List<Cell> cells = new ArrayList<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type LIST = TypeToken.getParameterized(List.class, Preset.class).getType();
    private static List<Preset> cache = null;

    private static String editingName = null;
    private static String activeCustom = "";

    private static SectorConfig.Sector[] backupSectors = null;
    private static int backupCount = 0;
    private static SectorConfig.CustomCell[] backupCells = null;
    private static boolean backupValid = false;

    private SkinPresets() {
    }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("zdradialmenu_skins.json");
    }

    public static synchronized List<Preset> all() {
        if (cache == null) load();
        return cache;
    }

    private static void load() {
        cache = new ArrayList<>();
        try {
            Path p = file();
            if (Files.exists(p)) {
                List<Preset> list = GSON.fromJson(
                        Files.readString(p, StandardCharsets.UTF_8), LIST);
                if (list != null) cache.addAll(list);
                for (Preset pre : cache) normalizePreset(pre);
                cache.removeIf(pre -> pre == null);
            }
        } catch (Exception e) {
            SectorConfig.LOGGER.error("[ZDRM] не удалось прочитать кастомные виды: {}", e.toString());
        }
    }

    public static synchronized void flush() {
        try {
            if (cache == null) cache = new ArrayList<>();
            for (Preset preset : cache) normalizePreset(preset);
            cache.removeIf(preset -> preset == null);
            Path p = file();
            Files.createDirectories(p.getParent());
            Files.writeString(p, GSON.toJson(cache), StandardCharsets.UTF_8);
        } catch (Exception e) {
            SectorConfig.LOGGER.error("[ZDRM] не удалось сохранить кастомные виды: {}", e.toString());
        }
    }

    private static void normalizePreset(Preset preset) {
        if (preset == null) return;
        if (preset.name == null) preset.name = "";
        if (preset.desc == null) preset.desc = "";
        if (preset.cells == null) preset.cells = new ArrayList<>();
        if (preset.cells.size() > 12) preset.cells = new ArrayList<>(preset.cells.subList(0, 12));
        for (int i = 0; i < preset.cells.size(); i++) {
            Cell cell = preset.cells.get(i);
            if (cell == null) {
                cell = new Cell();
                preset.cells.set(i, cell);
            }
            cell.w = Math.max(8, Math.min(160, cell.w));
            cell.h = Math.max(8, Math.min(120, cell.h));
            if (cell.shape == null || cell.shape.isBlank()) cell.shape = "rect";
            if (cell.shapeMask != null) {
                int rows = cell.shapeMask.length;
                if (rows < 4 || rows > 64) {
                    cell.shapeMask = null;
                } else {
                    boolean[][] safe = new boolean[rows][rows];
                    for (int y = 0; y < rows; y++) {
                        if (cell.shapeMask[y] == null) continue;
                        int cols = Math.min(rows, cell.shapeMask[y].length);
                        System.arraycopy(cell.shapeMask[y], 0, safe[y], 0, cols);
                    }
                    cell.shapeMask = safe;
                }
            }
        }
    }

    private static Preset find(String name) {
        for (Preset p : all()) {
            if (p.name.equals(name)) return p;
        }
        return null;
    }

    public static synchronized boolean exists(String name) {
        return find(name) != null;
    }

    private static Cell fromConfig(SectorConfig.CustomCell c) {
        Cell s = new Cell();
        s.dx = c.dx;
        s.dy = c.dy;
        s.w = c.w;
        s.h = c.h;
        s.color = c.color;
        s.shape = c.shape == null ? "rect" : c.shape;
        s.shapeRef = c.shapeRef;
        s.shapeMask = (c.shapeMask != null
                && c.shapeMask.length >= 4 && c.shapeMask.length <= 64) ? c.shapeMask : null;
        return s;
    }

    private static SectorConfig.CustomCell toConfig(Cell s) {
        SectorConfig.CustomCell c = new SectorConfig.CustomCell();
        c.dx = s.dx;
        c.dy = s.dy;
        c.w = s.w;
        c.h = s.h;
        c.color = s.color;
        c.shape = s.shape;
        c.shapeRef = s.shapeRef;
        c.shapeMask = s.shapeMask;
        return c;
    }

    private static SectorConfig.CustomCell[] toConfigArray(List<Cell> cells) {
        SectorConfig.CustomCell[] arr = new SectorConfig.CustomCell[cells.size()];
        for (int i = 0; i < arr.length; i++) {
            arr[i] = cells.get(i) != null
                    ? toConfig(cells.get(i))
                    : SectorConfig.copyCell(MenuSkin.defaultCell(i, cells.size()));
        }
        return arr;
    }

    private static List<Cell> cellsFromConfig(SectorConfig.CustomCell[] src, int count) {
        List<Cell> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            SectorConfig.CustomCell c = (src != null && i < src.length && src[i] != null)
                    ? src[i]
                    : SectorConfig.copyCell(MenuSkin.defaultCell(i, count));
            out.add(fromConfig(c));
        }
        return out;
    }

    public static synchronized List<Cell> snapshotCells() {
        SectorConfig.ensureCustomCells();
        return cellsFromConfig(SectorConfig.customLayout, SectorConfig.sectorCount);
    }

    public static synchronized Preset save(String name, String desc) {
        all();
        int n = 1;
        String target = name;
        while (exists(target)) {
            target = name + " (" + (++n) + ")";
        }
        Preset p = new Preset();
        p.name = target;
        p.desc = desc == null ? "" : desc;
        p.cells = snapshotCells();
        cache.add(p);
        flush();
        return p;
    }

    public static synchronized boolean delete(String name) {
        all();
        boolean removed = cache.removeIf(p -> p.name.equals(name));
        if (removed) {
            if (name.equals(activeCustom)) {
                activeCustom = "";
                if ("CUSTOM".equalsIgnoreCase(SectorConfig.skin)) {
                    SectorConfig.skin = "CLASSIC";
                    SectorConfig.save();
                }
            }
            if (name.equals(editingName)) editingName = null;
            flush();
        }
        return removed;
    }

    public static synchronized void apply(Preset p) {
        if (p == null) return;
        if (p.cells != null && !p.cells.isEmpty()) {
            SectorConfig.customLayout = toConfigArray(p.cells);
        }
        SectorConfig.ensureCustomCells();
        SectorConfig.skin = "CUSTOM";
        activeCustom = p.name;
        MenuSkin.invalidateGeometryCache();
    }

    public static String activeCustom() {
        return activeCustom;
    }

    public static void clearActiveCustom() {
        activeCustom = "";
    }

    public static synchronized void beginEditing(String name) {
        if (find(name) != null) editingName = name;
    }

    public static boolean isEditing() {
        return editingName != null;
    }

    public static String editingName() {
        return editingName;
    }

    private static Preset editing() {
        return editingName == null ? null : find(editingName);
    }

    public static synchronized void pushEditingToConfig() {
        Preset p = editing();
        if (p == null || backupValid) return;

        backupSectors = SectorConfig.sectors;
        backupCount = SectorConfig.sectorCount;
        backupCells = SectorConfig.customLayout == null
                ? new SectorConfig.CustomCell[0] : SectorConfig.customLayout.clone();
        backupValid = true;

        if (p.cells != null && !p.cells.isEmpty()) {
            SectorConfig.customLayout = toConfigArray(p.cells);
        }
        SectorConfig.ensureCustomCells();
        MenuSkin.invalidateGeometryCache();
    }

    public static synchronized void commitEditing() {
        Preset p = editing();
        if (p != null) {
            SectorConfig.ensureCustomCells();
            p.cells = cellsFromConfig(SectorConfig.customLayout, SectorConfig.sectorCount);
            flush();
        }
        restoreConfigBackup();
        editingName = null;
    }

    public static void cancelEditing() {
        restoreConfigBackup();
        editingName = null;
    }

    private static void restoreConfigBackup() {
        if (backupValid) {
            SectorConfig.sectors = backupSectors;
            SectorConfig.sectorCount = backupCount;
            SectorConfig.customLayout = backupCells;
            backupSectors = null;
            backupCells = null;
            backupValid = false;
        }
        if ("CUSTOM".equalsIgnoreCase(SectorConfig.skin) && !activeCustom.isEmpty()) {
            Preset a = find(activeCustom);
            if (a != null) apply(a);
        }
        MenuSkin.invalidateGeometryCache();
    }

    public static synchronized void resetEditLayout() {
        SectorConfig.ensureCustomCells();
        int n = SectorConfig.customLayout.length;
        SectorConfig.CustomCell[] next = new SectorConfig.CustomCell[n];
        for (int i = 0; i < n; i++) {
            next[i] = SectorConfig.copyCell(MenuSkin.defaultCell(i, Math.max(1, n)));
        }
        SectorConfig.customLayout = next;
        SectorConfig.save();
        MenuSkin.invalidateGeometryCache();
    }

    private static String safeName(String s) {
        return s.replaceAll("[^A-Za-z0-9А-Яа-яЁё_-]", "_");
    }

    public static synchronized boolean export(String name) {
        Preset p = find(name);
        if (p == null) return false;
        try {
            Path dir = FabricLoader.getInstance().getConfigDir();
            Path target = dir.resolve("zdradialmenu_skin_" + safeName(name) + ".json");
            int n = 1;
            while (Files.exists(target)) {
                target = dir.resolve("zdradialmenu_skin_" + safeName(name) + "_" + (++n) + ".json");
            }
            Files.writeString(target, GSON.toJson(p), StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            SectorConfig.LOGGER.error("[ZDRM] экспорт вида: ошибка", e);
            return false;
        }
    }

    public static synchronized int importAll() {
        File dir = FabricLoader.getInstance().getConfigDir().toFile();
        File[] list = dir.listFiles();
        if (list == null) return 0;
        String prefix = "zdradialmenu_skin_";
        int n = 0;
        for (File f : list) {
            String fn = f.getName();
            if (!f.isFile() || !fn.startsWith(prefix) || !fn.endsWith(".json")) continue;
            try {
                Preset p = GSON.fromJson(
                        Files.readString(f.toPath(), StandardCharsets.UTF_8), Preset.class);
                if (p == null || p.cells == null || p.cells.isEmpty()) continue;
                if (p.name == null || p.name.isEmpty()) {
                    p.name = fn.substring(prefix.length(), fn.length() - 5);
                }
                String base = p.name;
                int k = 1;
                while (exists(p.name)) {
                    p.name = base + " (" + (++k) + ")";
                }
                for (Cell c : p.cells) {
                    if (c != null && c.shapeMask != null
                            && (c.shapeMask.length < 4 || c.shapeMask.length > 64)) {
                        c.shapeMask = null;
                    }
                }
                cache.add(p);
                n++;
            } catch (Exception ignored) {
            }
        }
        if (n > 0) flush();
        return n;
    }
}

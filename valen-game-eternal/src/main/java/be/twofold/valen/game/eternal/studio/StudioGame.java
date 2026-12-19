package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.exr.*;
import be.twofold.valen.core.texture.png.*;
import be.twofold.valen.core.texture.tga.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.idtech.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class StudioGame implements Game {
    private static final String BASE = "V2 Base Resources";
    private static final String BASE_MAP = "V2 Base Map Resources";
    private static final List<AssetReader<?, Asset>> ASSET_READERS = List.of(
        new ExrReader(),
        new PngReader(),
        new TgaReader()
    );

    private final Decompressors decompressors;
    private final Map<String, Depot> depots;
    private final Wad7Index baseResources;
    private final Archive baseResourcesArchive;
    private final Wad7Index baseMapResources;
    private final Archive baseMapResourcesArchive;

    public StudioGame(Path path) throws IOException {
        this.decompressors = new Decompressors(path.resolve("oo2core_8_win64.dll"));
        this.depots = buildDepots(path);
        this.baseResources = Wad7Index.build(depots.get(BASE).files());
        this.baseResourcesArchive = Archive.of(baseResources.assets());
        this.baseMapResources = loadBaseMapResources();
        this.baseMapResourcesArchive = Archive.of(baseMapResources.assets());
    }

    private Map<String, Depot> buildDepots(Path path) throws IOException {
        var depots = new LinkedHashMap<String, Depot>();
        for (var assetPack : sortAssetPacks(loadAssetPacks(path))) {
            var depot = new Depot(assetPack.title(), assetPack.files());
            depots.put(depot.name(), depot);
        }

        // Base first, then the base map resources, then the rest by title
        var baseMap = depots.remove(BASE_MAP);
        if (baseMap != null) {
            depots.putFirst(baseMap.name(), baseMap);
        }

        var base = baseDepot(path);
        depots.putFirst(base.name(), base);
        return depots;
    }

    private Wad7Index loadBaseMapResources() throws IOException {
        var baseMap = depots.get(BASE_MAP);
        if (baseMap == null) {
            return new Wad7Index(Map.of(), List.of());
        }
        return Wad7Index.build(baseMap.files());
    }

    private List<AssetPack> sortAssetPacks(List<AssetPack> assetPacks) {
        return assetPacks.stream()
            .sorted(Comparator.comparing(AssetPack::title))
            .toList();
    }

    private List<AssetPack> loadAssetPacks(Path path) throws IOException {
        var doomLauncherSettingsPath = path.resolve("doom-launcher-settings.json");
        if (!Files.isRegularFile(doomLauncherSettingsPath)) {
            return List.of();
        }

        var idAssetsBasePath = Path.of(Json.read(doomLauncherSettingsPath)
            .getAsJsonObject("_settings")
            .get("idassets_base").getAsString());

        if (!Files.isDirectory(idAssetsBasePath)) {
            return List.of();
        }

        var assetPacks = new ArrayList<AssetPack>();
        for (var directory : IOUtils.listDirectories(idAssetsBasePath)) {
            AssetPack.read(directory).ifPresent(assetPacks::add);
        }
        return assetPacks;
    }

    private Depot baseDepot(Path path) throws IOException {
        var base = path.resolve("idStudio/base");
        var files = IOUtils.listFiles(base).stream()
            .filter(p -> p.getFileName().toString().endsWith(".wad7"))
            .toList();

        return new Depot(BASE, files);
    }

    @Override
    public List<String> archiveNames() {
        return List.copyOf(depots.keySet());
    }

    @Override
    public AssetLoader open(String name) throws IOException {
        var depot = depots.get(name);
        Check.argument(depot != null, () -> "Unknown depot: " + name);

        return switch (name) {
            case BASE -> newLoader(baseResourcesArchive, Map.of());
            case BASE_MAP -> newLoader(Archive.layered(baseMapResourcesArchive, baseResourcesArchive), Map.of());
            default -> {
                var loadedResources = Wad7Index.build(depot.files());
                var archive = Archive.layered(Archive.of(loadedResources.assets()), baseMapResourcesArchive, baseResourcesArchive);
                yield newLoader(archive, loadedResources.sources());
            }
        };
    }

    @Override
    public void close() throws IOException {
        IOUtils.closeAll(baseResources.sources().values());
        IOUtils.closeAll(baseMapResources.sources().values());
    }

    private AssetLoader newLoader(Archive archive, Map<Path, BinaryReader> owned) {
        var shared = new HashMap<Path, BinaryReader>();
        shared.putAll(baseResources.sources());
        shared.putAll(baseMapResources.sources());

        var sources = new HashMap<Path, BinaryReader>();
        sources.putAll(shared);
        sources.putAll(owned);

        var storageManager = new StorageManager(sources, shared.keySet(), decompressors);
        return new AssetLoader(archive, storageManager, List.copyOf(ASSET_READERS));
    }
}

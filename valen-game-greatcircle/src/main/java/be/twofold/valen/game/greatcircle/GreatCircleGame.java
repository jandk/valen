package be.twofold.valen.game.greatcircle;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.greatcircle.reader.decl.*;
import be.twofold.valen.game.greatcircle.reader.decl.material2.*;
import be.twofold.valen.game.greatcircle.reader.decl.renderparm.*;
import be.twofold.valen.game.greatcircle.reader.deformmodel.*;
import be.twofold.valen.game.greatcircle.reader.hair.*;
import be.twofold.valen.game.greatcircle.reader.image.*;
import be.twofold.valen.game.greatcircle.reader.md6mesh.*;
import be.twofold.valen.game.greatcircle.reader.md6skl.*;
import be.twofold.valen.game.greatcircle.reader.packagemapspec.*;
import be.twofold.valen.game.greatcircle.reader.staticmodel.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.mask.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public final class GreatCircleGame implements Game {
    private static final DeclReader DECL_READER = new DeclReader();
    private static final List<AssetReader<?, GreatCircleAsset>> ASSET_READERS = List.of(
        new DeformModelReader(true),
        new HairReader(),
        new ImageReader(true),
        new MaterialReader(DECL_READER),
        new Md6MeshReader(true),
        new Md6SklReader(),
        new RenderParmReader(),
        new StaticModelReader(true)
    );
    private static final String SOUNDBANK_NAME = "sound";

    private final Path base;
    private final PackageMapSpec spec;
    private final StreamDbIndex streamDbIndex;
    private final ResourcesIndex commonResources;
    private final Decompressors decompressors;
    private final ContainerMask masks;

    public GreatCircleGame(Path path) throws IOException {
        this.base = path.resolve("base");
        this.spec = PackageMapSpec.read(base.resolve("packagemapspec_pc.json"));
        this.decompressors = new Decompressors(path.resolve("oo2core_9_win64.dll"));
        this.masks = readMasks();
        this.streamDbIndex = loadStreamDbIndex(spec);
        this.commonResources = ResourcesIndex.build(filterResources(spec, "common"), masks);
    }

    private ContainerMask readMasks() throws IOException {
        var metaResources = ResourcesIndex.build(List.of(base.resolve("meta_pc.resources")), ContainerMask.empty());
        try (var metaStorageManager = new StorageManager(metaResources.sources(), Set.of(), decompressors)) {
            var metaLoader = new AssetLoader(Archive.of(metaResources.assets()), metaStorageManager, List.of());
            return ContainerMask.load(metaLoader, IdTechGame.GREAT_CIRCLE);
        }
    }

    @Override
    public List<String> archiveNames() {
        List<String> names = spec.maps().stream()
            .map(SpecMap::name)
            .collect(Collectors.toList());
        names.add(SOUNDBANK_NAME);
        return names;
    }

    @Override
    public AssetLoader open(String name) throws IOException {
        if (!name.equals(SOUNDBANK_NAME)) {
            return openArchive(name);
        } else {
            return openSoundbank();
        }
    }

    private AssetLoader openArchive(String name) throws IOException {
        var loadedResources = ResourcesIndex.build(filterResources(spec, name), masks, commonResources.sources().keySet());

        var archive = Archive.layered(
            Archive.of(loadedResources.assets()),
            Archive.of(commonResources.assets())
        );

        var sources = new HashMap<Path, BinaryReader>();
        sources.putAll(streamDbIndex.sources());
        sources.putAll(commonResources.sources());
        sources.putAll(loadedResources.sources());

        var shared = new HashSet<Path>();
        shared.addAll(streamDbIndex.sources().keySet());
        shared.addAll(commonResources.sources().keySet());

        var storageManager = new GreatCircleStorageManager(
            sources,
            shared,
            streamDbIndex.index(),
            decompressors
        );

        return new AssetLoader(archive, storageManager, List.copyOf(ASSET_READERS));
    }

    private AssetLoader openSoundbank() throws IOException {
        var path = base.resolve(SOUNDBANK_NAME);
        return SoundbankIndex.build(path);
    }

    private StreamDbIndex loadStreamDbIndex(PackageMapSpec spec) throws IOException {
        var paths = spec.files().stream()
            .map(SpecFile::name)
            .filter(s -> s.endsWith(".streamdb"))
            .map(base::resolve)
            .toList();

        return StreamDbIndex.build(paths);
    }

    private List<Path> filterResources(PackageMapSpec spec, String... names) {
        var uniqueNames = Set.of(names);
        var fileRefs = spec.maps().stream()
            .filter(map -> uniqueNames.contains(map.name()))
            .flatMap(map -> map.fileRefs().stream())
            .collect(Collectors.toUnmodifiableSet());

        return spec.files().stream()
            .filter(f -> fileRefs.contains(f.id()))
            .map(SpecFile::name)
            .filter(s -> s.endsWith(".resources"))
            .map(base::resolve)
            .toList();
    }


    @Override
    public void close() throws IOException {
        // Unload for the next game
        DECL_READER.clearCache();
        closeAll(commonResources.sources());
        closeAll(streamDbIndex.sources());
    }

    private void closeAll(Map<Path, BinaryReader> sources) throws IOException {
        for (var reader : sources.values()) {
            reader.close();
        }
    }
}

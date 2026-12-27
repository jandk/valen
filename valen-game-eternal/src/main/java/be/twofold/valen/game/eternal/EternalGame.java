package be.twofold.valen.game.eternal;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.eternal.reader.binaryfile.*;
import be.twofold.valen.game.eternal.reader.decl.*;
import be.twofold.valen.game.eternal.reader.decl.material2.*;
import be.twofold.valen.game.eternal.reader.decl.renderparm.*;
import be.twofold.valen.game.eternal.reader.file.FileReader;
import be.twofold.valen.game.eternal.reader.filecompressed.*;
import be.twofold.valen.game.eternal.reader.image.*;
import be.twofold.valen.game.eternal.reader.json.*;
import be.twofold.valen.game.eternal.reader.mapfilestaticinstances.*;
import be.twofold.valen.game.eternal.reader.md6anim.*;
import be.twofold.valen.game.eternal.reader.md6model.*;
import be.twofold.valen.game.eternal.reader.md6skel.*;
import be.twofold.valen.game.eternal.reader.packagemapspec.*;
import be.twofold.valen.game.eternal.reader.staticmodel.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.mask.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public final class EternalGame implements Game {
    private static final DeclReader DECL_READER = new DeclReader();
    private static final List<AssetReader<?, EternalAsset>> ASSET_READERS = List.of(
        DECL_READER,
        // Binary converters
        new BinaryFileReader(),
        new FileCompressedReader(),
        new FileReader(),
        new JsonReader(),

        // Actual readers
        new ImageReader(true),
        new MapFileStaticInstancesReader(),
        new MaterialReader(DECL_READER),
        new Md6AnimReader(),
        new Md6ModelReader(true),
        new Md6SkelReader(),
        new RenderParmReader(),
        new StaticModelReader(true)
    );
    private static final String SOUNDBANK_NAME = "sound/soundbanks/pc";

    private final Path base;
    private final PackageMapSpec spec;
    private final StreamDbIndex streamDbIndex;
    private final ResourcesIndex commonResources;
    private final Decompressors decompressors;
    private final ContainerMask masks;

    EternalGame(Path path) throws IOException {
        this.base = path.resolve("base");
        this.spec = PackageMapSpecReader.read(base.resolve("packagemapspec.json"));
        this.decompressors = new Decompressors(path.resolve("oo2core_8_win64.dll"));
        this.masks = readMasks();
        this.streamDbIndex = loadStreamDbIndex(base, spec);
        this.commonResources = ResourcesIndex.build(filterResources(spec, "common", "warehouse"), masks);
    }

    private ContainerMask readMasks() throws IOException {
        var metaResources = ResourcesIndex.build(List.of(base.resolve("meta.resources")), ContainerMask.empty());
        try (var metaStorageManager = new StorageManager(metaResources.sources(), Set.of(), decompressors)) {
            var metaLoader = new AssetLoader(Archive.of(metaResources.assets()), metaStorageManager, List.of());
            return ContainerMask.load(metaLoader, IdTechGame.ETERNAL);
        }
    }

    @Override
    public List<String> archiveNames() {
        var names = spec.maps().stream()
            .filter(map -> spec.mapFiles().get(map).stream()
                .anyMatch(file -> file.endsWith(".resources")))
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

        var storageManager = new EternalStorageManager(
            sources,
            shared,
            streamDbIndex.index(),
            decompressors
        );

        return new AssetLoader(archive, storageManager, List.copyOf(ASSET_READERS));
    }

    private AssetLoader openSoundbank() throws IOException {
        var path = base.resolve(SOUNDBANK_NAME);
        return SoundbankIndex.build(path, decompressors);
    }

    private StreamDbIndex loadStreamDbIndex(Path base, PackageMapSpec spec) throws IOException {
        var paths = spec.files().stream()
            .filter(s -> s.endsWith(".streamdb"))
            .map(base::resolve)
            .toList();

        return StreamDbIndex.build(paths);
    }

    private List<Path> filterResources(PackageMapSpec spec, String... names) {
        return Arrays.stream(names)
            .flatMap(map -> spec.mapFiles().get(map).stream())
            .filter(file -> file.endsWith(".resources"))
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

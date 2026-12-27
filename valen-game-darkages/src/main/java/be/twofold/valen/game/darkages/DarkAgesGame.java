package be.twofold.valen.game.darkages;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.darkages.reader.anim.*;
import be.twofold.valen.game.darkages.reader.basemodel.*;
import be.twofold.valen.game.darkages.reader.binaryfile.*;
import be.twofold.valen.game.darkages.reader.bink.*;
import be.twofold.valen.game.darkages.reader.decl.*;
import be.twofold.valen.game.darkages.reader.decl.material2.*;
import be.twofold.valen.game.darkages.reader.decl.renderparm.*;
import be.twofold.valen.game.darkages.reader.image.*;
import be.twofold.valen.game.darkages.reader.model.*;
import be.twofold.valen.game.darkages.reader.packagemapspec.*;
import be.twofold.valen.game.darkages.reader.skeleton.*;
import be.twofold.valen.game.darkages.reader.strandshair.*;
import be.twofold.valen.game.darkages.reader.vegetation.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.mask.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.*;

public final class DarkAgesGame implements Game {
    private static final DeclReader DECL_READER = new DeclReader();
    private static final List<AssetReader<?, DarkAgesAsset>> ASSET_READERS = List.of(
        DECL_READER,
        new BinaryFileReader(),
        new BinkReader(),
        new ImageReader(true),
        new MaterialReader(DECL_READER),
        new Md6AnimReader(),
        new Md6ModelReader(true),
        new Md6SkelReader(),
        new RenderParmReader(),
        new StaticModelReader(true),
        new StrandsHairReader(),
        new VegetationReader(true)
    );
    private static final String SOUNDBANK_PREFIX = "sound/soundbanks/";
    private static final String SOUNDBANK1_NAME = SOUNDBANK_PREFIX + "pc";
    private static final String SOUNDBANK2_NAME = SOUNDBANK_PREFIX + "hhpc";

    private final Path base;
    private final PackageMapSpec spec;
    private final StreamDbIndex streamDbIndex;
    private final ResourcesIndex commonResources;
    private final Decompressors decompressors;
    private final ContainerMask masks;

    DarkAgesGame(Path path) throws IOException {
        this.base = path.resolve("base");
        this.spec = PackageMapSpecReader.read(base.resolve("packagemapspec.json"));
        this.decompressors = new Decompressors(null);
        this.masks = readMasks();
        this.streamDbIndex = loadStreamDbIndex(base, spec);
        this.commonResources = ResourcesIndex.build(filterResources(spec, "common", "warehouse", "init"), masks);
    }

    private ContainerMask readMasks() throws IOException {
        var metaResources = ResourcesIndex.build(List.of(base.resolve("meta.resources")), ContainerMask.empty());
        try (var metaStorageManager = new StorageManager(metaResources.sources(), Set.of(), decompressors)) {
            var metaLoader = new AssetLoader(Archive.of(metaResources.assets()), metaStorageManager, List.of());
            return ContainerMask.load(metaLoader, IdTechGame.DARK_AGES);
        }
    }

    @Override
    public List<String> archiveNames() {
        var names = spec.maps().stream()
            .filter(map -> spec.mapFiles().get(map).stream()
                .anyMatch(file -> file.endsWith(".resources")))
            .collect(Collectors.toList());
        names.add(SOUNDBANK1_NAME);
        names.add(SOUNDBANK2_NAME);
        return names;
    }

    public AssetLoader open(String name) throws IOException {
        if (!name.startsWith(SOUNDBANK_PREFIX)) {
            return openArchive(name);
        } else {
            return openSoundbank(name);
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

        var storageManager = new DarkAgesStorageManager(
            sources,
            shared,
            streamDbIndex.index(),
            decompressors
        );

        return new AssetLoader(archive, storageManager, List.copyOf(ASSET_READERS));
    }

    private AssetLoader openSoundbank(String name) throws IOException {
        var path = base.resolve(name);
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

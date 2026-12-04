package be.twofold.valen.game.greatcircle;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.greatcircle.reader.soundmetadata.*;
import be.twofold.valen.game.idtech.reader.mask.*;
import be.twofold.valen.middleware.wwise.bnk.*;
import be.twofold.valen.middleware.wwise.shared.*;
import be.twofold.valen.middleware.wwise.wem.*;
import wtf.reversed.toolbox.hash.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class SoundbankIndex {
    private final Map<Path, BinaryReader> sources = new LinkedHashMap<>();

    private final Path soundbankPath;
    private final Path externalPath;

    public SoundbankIndex(Path root) {
        this.soundbankPath = root.resolve("soundbanks/pc");
        this.externalPath = root.resolve("externalsources/pc");
    }

    public static AssetLoader build(Path path) throws IOException {
        return new SoundbankIndex(path).load();
    }

    private AssetLoader load() throws IOException {
        var mediaNames = loadMediaNames();

        var assets = new ArrayList<WwiseAsset>();
        assets.addAll(loadSoundbankAssets(mediaNames));
        assets.addAll(loadExternalAssets());

        return new AssetLoader(
            Archive.of(assets),
            new StorageManager(sources, Set.of(), new Decompressors(null)),
            List.of(new WemReader())
        );
    }

    private Map<MediaId, String> loadMediaNames() throws IOException {
        var metadata = SoundMetadata.load(soundbankPath.resolve("soundmetadata.bin"));

        var links = new HircLinks();
        for (var bank : metadata.banks()) {
            try (var reader = BinaryReader.open(soundbankPath.resolve(bank.name() + ".bnk"))) {
                links.addAll(BankFile.read(reader).links());
            }
        }

        var eventNames = new HashMap<Integer, String>();
        for (var event : metadata.events()) {
            eventNames.put(event.id(), event.name());
        }
        return links.mediaNames(eventNames);
    }

    private List<WwiseAsset> loadSoundbankAssets(Map<MediaId, String> mediaNames) throws IOException {
        var result = new ArrayList<WwiseAsset>();
        for (var packPath : listPacks(soundbankPath)) {
            var bankName = packPath.getFileName().toString().replace(".pack", "");
            for (var asset : openPacks(List.of(packPath))) {
                var mediaId = MediaId.parse(asset.id().path().baseName());
                var name = mediaNames.get(mediaId);
                var fileName = name != null ? name + "#" + mediaId : mediaId.toString();
                var assetId = new WwiseAssetId(mediaId, bankName + "/" + fileName + ".wem");
                result.add(new WwiseAsset(assetId, asset.location()));
            }
        }
        return result;
    }

    private List<WwiseAsset> loadExternalAssets() throws IOException {
        var result = new ArrayList<WwiseAsset>();
        for (var directory : listDirectories(externalPath)) {
            var prefix = "externalsources/" + directory.getFileName();
            for (var asset : openPacks(listPacks(directory))) {
                var name = asset.id().fullName();
                var mediaId = MediaId.of(HashFunction.fnv1_32().hash(name.toLowerCase(Locale.ROOT)).asInt());
                var assetId = new WwiseAssetId(mediaId, prefix + "/" + name);
                result.add(new WwiseAsset(assetId, asset.location()));
            }
        }
        return result;
    }

    private List<GreatCircleAsset> openPacks(List<Path> packPaths) throws IOException {
        var index = ResourcesIndex.build(packPaths, ContainerMask.empty());
        sources.putAll(index.sources());
        return index.assets();
    }

    private static List<Path> listPacks(Path path) throws IOException {
        try (var stream = Files.list(path)) {
            return stream
                .filter(p -> Files.isRegularFile(p) && p.getFileName().toString().endsWith(".pack"))
                .toList();
        }
    }

    private static List<Path> listDirectories(Path path) throws IOException {
        try (var stream = Files.list(path)) {
            return stream
                .filter(Files::isDirectory)
                .toList();
        }
    }
}

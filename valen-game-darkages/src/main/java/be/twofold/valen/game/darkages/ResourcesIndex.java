package be.twofold.valen.game.darkages;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.darkages.reader.resources.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.mask.*;
import org.slf4j.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

record ResourcesIndex(
    Map<Path, BinaryReader> sources,
    List<DarkAgesAsset> assets
) {
    private static final Logger log = LoggerFactory.getLogger(ResourcesIndex.class);

    ResourcesIndex {
        sources = Map.copyOf(sources);
        assets = List.copyOf(assets);
    }

    static ResourcesIndex build(List<Path> paths, ContainerMask masks) throws IOException {
        return build(paths, masks, Set.of());
    }

    static ResourcesIndex build(List<Path> paths, ContainerMask masks, Set<Path> opened) throws IOException {
        var sources = new HashMap<Path, BinaryReader>();
        var assets = new ArrayList<DarkAgesAsset>();
        for (var path : paths) {
            log.info("Loading Resources: {}", path);

            Resources resources;
            if (opened.contains(path)) {
                try (var reader = BinaryReader.open(path)) {
                    resources = Resources.read(reader);
                }
            } else {
                var reader = BinaryReader.open(path);
                sources.put(path, reader);
                resources = Resources.read(reader);
            }
            var entries = resources.entries();
            var mask = masks.get(resources.hash(), entries.size());
            for (var i = 0; i < entries.size(); i++) {
                var entry = entries.get(i);
                if (mask.get(i) && entry.uncompressedSize() > 0) {
                    var mappedEntry = mapResourceEntry(resources, entry, path);
                    assets.add(mappedEntry);
                }
            }
        }

        return new ResourcesIndex(sources, assets);
    }

    private static DarkAgesAsset mapResourceEntry(Resources resources, ResourcesEntry entry, Path path) {
        var name = getString(resources, entry, 1);
        var type = getString(resources, entry, 0);

        var resourceType = ResourceType.of(type);
        var resourceKey = new DarkAgesAssetID(name, resourceType, entry.variation());

        var location = new Location.FileSlice(
            path, entry.dataOffset(), Math.toIntExact(entry.dataSize())
        );
        Location finalLocation = switch (entry.compMode()) {
            case RES_COMP_MODE_NONE -> location;
            case RES_COMP_MODE_KRAKEN -> new Location.Compressed(
                location, CompressionType.OODLE, Math.toIntExact(entry.uncompressedSize())
            );
            case RES_COMP_MODE_KRAKEN_CHUNKED -> new Location.Compressed(
                new Location.FileSlice(
                    location.path(), location.offset() + 12, location.size() - 12
                ),
                CompressionType.OODLE, Math.toIntExact(entry.uncompressedSize())
            );
            default -> throw new UnsupportedOperationException(entry.compMode().toString());
        };

        return new DarkAgesAsset(
            resourceKey,
            finalLocation,
            entry.defaultHash(),
            entry.version()
        );
    }

    private static String getString(Resources resources, ResourcesEntry entry, int offset) {
        var i1 = Math.toIntExact(entry.strings() + offset);
        var i2 = Math.toIntExact(resources.stringIndex().get(i1));
        return resources.strings().values().get(i2);
    }
}

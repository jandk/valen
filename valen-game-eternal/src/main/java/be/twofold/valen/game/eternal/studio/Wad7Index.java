package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.eternal.reader.wad7.*;
import org.slf4j.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

record Wad7Index(
    Map<Path, BinaryReader> sources,
    List<StudioAsset> assets
) {
    private static final Logger log = LoggerFactory.getLogger(Wad7Index.class);

    Wad7Index {
        sources = Map.copyOf(sources);
        assets = List.copyOf(assets);
    }

    static Wad7Index build(List<Path> paths) throws IOException {
        var sources = new HashMap<Path, BinaryReader>();
        var assets = new ArrayList<StudioAsset>();
        for (var path : paths) {
            log.info("Loading Wad7: {}", path);

            var reader = BinaryReader.open(path);
            sources.put(path, reader);
            var wad7 = Wad7.read(reader);
            for (var entry : wad7.entries()) {
                assets.add(mapEntry(entry, path));
            }
        }

        return new Wad7Index(sources, assets);
    }

    private static StudioAsset mapEntry(Wad7Entry entry, Path path) {
        var slice = new Location.FileSlice(path, entry.offset(), entry.compressedSize());
        Location location = switch (entry.compression()) {
            case NONE -> slice;
            case SELKIE -> new Location.Compressed(slice, CompressionType.OODLE, entry.totalSize());
        };
        return new StudioAsset(new StudioAssetID(entry.filename()), location, entry.checksum());
    }
}

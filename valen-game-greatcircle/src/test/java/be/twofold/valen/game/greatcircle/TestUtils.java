package be.twofold.valen.game.greatcircle;

import be.twofold.valen.core.game.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

public abstract class TestUtils {
    private static final Set<String> SKIP = Set.of(
        // Unused variant: mip 0 is shared with the mtlkind=normal variant, mips 1-2 were stripped
        "textures/tiles/glass/glass_edge_01a_n.png$bc5$streamed"
    );

    public static void testReader(AssetReader.Binary<?, GreatCircleAsset> reader) throws IOException {
        try (var game = new GreatCircleGameFactory().load(Path.of(Constants.ExecutablePath))) {
            for (var archiveName : game.archiveNames()) {
                try (var loader = game.open(archiveName)) {
                    readAllInMap(loader, reader);
                }
            }
        }
    }

    private static void readAllInMap(AssetLoader loader, AssetReader.Binary<?, GreatCircleAsset> reader) {
        var entries = loader.all()
            .filter(asset -> asset instanceof GreatCircleAsset greatCircleAsset
                && asset.location().size() != 0
                && !SKIP.contains(asset.id().fullName())
                && reader.canRead(greatCircleAsset))
            .map(GreatCircleAsset.class::cast)
            .sorted()
            .toList();

        System.out.println("Trying to read " + entries.size() + " entries");

        for (var asset : entries) {
            try {
                var bytes = loader.load(asset.id(), Bytes.class);
                reader.read(BinaryReader.wrap(bytes), asset, loader);
            } catch (FileNotFoundException e) {
                System.err.println(e.getMessage());
            } catch (IOException e) {
                if (!e.getMessage().startsWith("Decompression failed")) {
                    fail("Failure when reading " + asset.id().fullName(), e);
                }
            } catch (Exception e) {
                fail("Failure when reading " + asset.id().fullName(), e);
            }
        }
    }

}

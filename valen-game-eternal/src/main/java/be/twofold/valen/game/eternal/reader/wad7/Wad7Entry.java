package be.twofold.valen.game.eternal.reader.wad7;

import be.twofold.valen.game.idtech.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.time.*;

public record Wad7Entry(
    String filename,
    long offset,
    int totalSize,
    int compressedSize,
    Wad7Compression compression,
    Instant timestamp,
    long checksum
) {
    public static Wad7Entry read(BinaryReader reader) throws IOException {
        var filename = IdStrings.read(reader);
        var offset = reader.readLong();
        var totalSize = reader.readInt();
        var compressedSize = reader.readInt();
        var compression = Wad7Compression.read(reader);
        var timestamp = Instant.ofEpochSecond(reader.readInt());
        var checksum = reader.readLong();

        if (compression == Wad7Compression.NONE) {
            Check.state(totalSize == compressedSize, "Wad7Entry: compressedSize != totalSize");
        }

        return new Wad7Entry(
            filename,
            offset,
            totalSize,
            compressedSize,
            compression,
            timestamp,
            checksum
        );
    }
}

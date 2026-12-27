package be.twofold.valen.game.source.readers.vpk;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public record VpkArchiveMD5Entry(
    int archiveIndex,
    int startingOffset,
    int count,
    Bytes md5Checksum
) {
    public static VpkArchiveMD5Entry read(BinaryReader reader) throws IOException {
        var archiveIndex = reader.readInt();
        var startingOffset = reader.readInt();
        var count = reader.readInt();
        var md5Checksum = reader.readBytes(16);

        return new VpkArchiveMD5Entry(
            archiveIndex,
            startingOffset,
            count,
            md5Checksum
        );
    }
}

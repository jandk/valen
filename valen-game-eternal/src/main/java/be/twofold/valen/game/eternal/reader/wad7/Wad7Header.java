package be.twofold.valen.game.eternal.reader.wad7;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Wad7Header(
    long contentId,
    short patchVersion,
    short chunkId,
    byte segmentId,
    long tableOffset,
    long tableSize
) {
    public static Wad7Header read(BinaryReader reader) throws IOException {
        reader.expectInt(0xCAC0D007); // magic
        reader.expectByte((byte) 7); // majorVersion
        reader.expectByte((byte) 0); // minorVersion

        var contentId = reader.readLong();
        var patchVersion = reader.readShort();
        var chunkId = reader.readShort();
        var segmentId = reader.readByte();

        var tableOffset = reader.readLong();
        var tableSize = reader.readLong();

        return new Wad7Header(
            contentId,
            patchVersion,
            chunkId,
            segmentId,
            tableOffset,
            tableSize
        );
    }
}

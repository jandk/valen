package be.twofold.valen.game.greatcircle.reader.image;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record ImageMipInfo(
    int level,
    int destZ,
    int width,
    int height,
    int depth,
    int decompressedSize,
    long hash,
    boolean streamed,
    int size,
    int cumulativeSize
) {
    public static ImageMipInfo read(BinaryReader reader) throws IOException {
        var level = reader.readInt();
        var destZ = reader.readInt();
        var width = reader.readInt();
        var height = reader.readInt();
        var depth = reader.readInt();
        var decompressedSize = reader.readInt();
        var hash = reader.readLong();
        var streamed = reader.readBool(BoolFormat.INT);
        var size = reader.readInt();
        var cumulativeSize = reader.readInt();

        return new ImageMipInfo(
            level,
            destZ,
            width,
            height,
            depth,
            decompressedSize,
            hash,
            streamed,
            size,
            cumulativeSize
        );
    }
}

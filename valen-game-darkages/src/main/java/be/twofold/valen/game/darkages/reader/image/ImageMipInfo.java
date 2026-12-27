package be.twofold.valen.game.darkages.reader.image;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record ImageMipInfo(
    int level,
    int destZ,
    int width,
    int height,
    int depth,
    int decompressedSize,
    boolean flagIsCompressed,
    int compressedSize,
    int cumulativeSize
) {
    public static ImageMipInfo read(BinaryReader reader) throws IOException {
        var level = reader.readInt();
        var destZ = reader.readInt();
        var width = reader.readInt();
        var height = reader.readInt();
        var depth = reader.readInt();
        var decompressedSize = reader.readInt();
        var flagIsCompressed = reader.readBool(BoolFormat.INT);
        var compressedSize = reader.readInt();
        var cumulativeSize = reader.readInt();

        return new ImageMipInfo(
            level,
            destZ,
            width,
            height,
            depth,
            decompressedSize,
            flagIsCompressed,
            compressedSize,
            cumulativeSize
        );
    }
}

package be.twofold.valen.game.eternal.reader.image;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record ImageMipInfo(
    int level,
    int destZ,
    int width,
    int height,
    int decompressedSize,
    int flagIsCompressed,
    int compressedSize,
    int cumulativeSize
) {
    public static ImageMipInfo read(BinaryReader reader) throws IOException {
        var level = reader.readInt();
        var destZ = reader.readInt();
        var width = reader.readInt();
        var height = reader.readInt();
        reader.expectInt(1); // depth
        var decompressedSize = reader.readInt();
        var flagIsCompressed = reader.readInt();
        var compressedSize = reader.readInt();
        var cumulativeSize = reader.readInt();

        return new ImageMipInfo(
            level,
            destZ,
            width,
            height,
            decompressedSize,
            flagIsCompressed,
            compressedSize,
            cumulativeSize
        );
    }
}

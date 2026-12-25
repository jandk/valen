package be.twofold.valen.game.doom.readers.image;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public record ImageMip(
    int level,
    int destZ,
    int width,
    int height,
    int dataSize,
    Bytes data
) {
    public static ImageMip read(BinaryReader reader) throws IOException {
        var level = reader.readInt();
        var destZ = reader.readInt();
        var width = reader.readInt();
        var height = reader.readInt();
        var dataSize = reader.readInt();
        var data = reader.readBytes(dataSize);

        return new ImageMip(
            level,
            destZ,
            width,
            height,
            dataSize,
            data
        );
    }
}

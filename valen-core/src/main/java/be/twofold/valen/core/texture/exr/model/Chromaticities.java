package be.twofold.valen.core.texture.exr.model;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Chromaticities(
    float redX,
    float redY,
    float greenX,
    float greenY,
    float blueX,
    float blueY,
    float whiteX,
    float whiteY
) {
    public static Chromaticities read(BinaryReader reader) throws IOException {
        var redX = reader.readFloat();
        var redY = reader.readFloat();
        var greenX = reader.readFloat();
        var greenY = reader.readFloat();
        var blueX = reader.readFloat();
        var blueY = reader.readFloat();
        var whiteX = reader.readFloat();
        var whiteY = reader.readFloat();

        return new Chromaticities(
            redX,
            redY,
            greenX,
            greenY,
            blueX,
            blueY,
            whiteX,
            whiteY
        );
    }
}

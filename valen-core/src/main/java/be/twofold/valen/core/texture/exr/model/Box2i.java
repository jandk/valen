package be.twofold.valen.core.texture.exr.model;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Box2i(
    int xMin,
    int yMin,
    int xMax,
    int yMax
) {
    public static Box2i read(BinaryReader reader) throws IOException {
        var xMin = reader.readInt();
        var yMin = reader.readInt();
        var xMax = reader.readInt();
        var yMax = reader.readInt();

        return new Box2i(
            xMin,
            yMin,
            xMax,
            yMax
        );
    }
}

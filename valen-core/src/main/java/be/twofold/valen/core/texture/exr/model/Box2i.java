package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Box2i(
    int xMin,
    int yMin,
    int xMax,
    int yMax
) implements Writable {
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

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeInt(xMin);
        writer.writeInt(yMin);
        writer.writeInt(xMax);
        writer.writeInt(yMax);
    }
}

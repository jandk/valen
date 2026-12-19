package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public record Channel(
    String name,
    PixelType pixelType,
    boolean pLinear,
    int xSampling,
    int ySampling
) implements Writable {
    public Channel {
        Check.nonNull(name, "name");
        Check.nonNull(pixelType, "pixelType");
    }

    public static Channel read(BinaryReader reader) throws IOException {
        var name = reader.readString(StringFormat.NULL_TERM);
        var pixelType = PixelType.read(reader);
        var pLinear = reader.readBool(BoolFormat.BYTE);
        reader.expectZeros(3);
        var xSampling = reader.readInt();
        var ySampling = reader.readInt();

        return new Channel(
            name,
            pixelType,
            pLinear,
            xSampling,
            ySampling
        );
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeString(name, StringFormat.NULL_TERM);
        pixelType.write(writer);
        writer.writeBool(pLinear, BoolFormat.BYTE);
        writer.writeZeros(3);
        writer.writeInt(xSampling);
        writer.writeInt(ySampling);
    }
}

package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public record Preview(
    int width,
    int height,
    Bytes data
) implements Writable {
    public Preview {
        Check.nonNull(data, "data");
    }

    public static Preview read(BinaryReader reader) throws IOException {
        var width = reader.readInt();
        var height = reader.readInt();
        var data = reader.readBytes(width * height * 4);

        return new Preview(
            width,
            height,
            data
        );
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeInt(width);
        writer.writeInt(height);
        writer.writeBytes(data);
    }
}

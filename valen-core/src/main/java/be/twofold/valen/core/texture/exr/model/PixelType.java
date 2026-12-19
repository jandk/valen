package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public enum PixelType implements ValueEnum<Integer>, Writable {
    UINT(0, 4),
    HALF(1, 2),
    FLOAT(2, 4),
    ;

    private final int value;
    private final int size;

    PixelType(int value, int size) {
        this.value = value;
        this.size = size;
    }

    public static PixelType read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(PixelType.class, reader.readInt());
    }

    @Override
    public Integer value() {
        return value;
    }

    public int size() {
        return size;
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeInt(value);
    }
}

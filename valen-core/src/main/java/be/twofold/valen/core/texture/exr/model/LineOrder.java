package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public enum LineOrder implements ValueEnum<Byte>, Writable {
    INCREASING_Y(0),
    DECREASING_Y(1),
    RANDOM_Y(2),
    ;

    private final byte value;

    LineOrder(int value) {
        this.value = (byte) value;
    }

    public static LineOrder read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(LineOrder.class, reader.readByte());
    }

    @Override
    public Byte value() {
        return value;
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeByte(value);
    }
}

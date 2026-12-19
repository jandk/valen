package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public enum Compression implements ValueEnum<Byte>, Writable {
    NO_COMPRESSION(0, 1),
    RLE_COMPRESSION(1, 1),
    ZIPS_COMPRESSION(2, 1),
    ZIP_COMPRESSION(3, 16),
    PIZ_COMPRESSION(4, 32),
    PXR24_COMPRESSION(5, 16),
    B44_COMPRESSION(6, 32),
    B44A_COMPRESSION(7, 32),
    DWAA_COMPRESSION(8, 32),
    DWAB_COMPRESSION(9, 256),
    ;

    private final byte value;
    private final int linesPerBlock;

    Compression(int value, int linesPerBlock) {
        this.value = (byte) value;
        this.linesPerBlock = linesPerBlock;
    }

    public static Compression read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(Compression.class, reader.readByte());
    }

    @Override
    public Byte value() {
        return value;
    }

    public int linesPerBlock() {
        return linesPerBlock;
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeByte(value);
    }
}

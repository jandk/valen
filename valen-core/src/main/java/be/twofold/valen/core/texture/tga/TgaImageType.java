package be.twofold.valen.core.texture.tga;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public enum TgaImageType implements ValueEnum<Integer> {
    INDEXED(1),
    TRUE_COLOR(2),
    GRAYSCALE(3),
    INDEXED_RLE(9),
    TRUE_COLOR_RLE(10),
    GRAYSCALE_RLE(11),
    ;

    private final int value;

    TgaImageType(int value) {
        this.value = value;
    }

    public static TgaImageType read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(TgaImageType.class, reader.readUnsignedByte());
    }

    @Override
    public Integer value() {
        return value;
    }

    public boolean indexed() {
        return switch (this) {
            case INDEXED, INDEXED_RLE -> true;
            default -> false;
        };
    }

    public boolean rle() {
        return switch (this) {
            case INDEXED_RLE, TRUE_COLOR_RLE, GRAYSCALE_RLE -> true;
            default -> false;
        };
    }
}

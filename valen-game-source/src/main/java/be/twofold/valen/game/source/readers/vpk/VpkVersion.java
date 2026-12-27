package be.twofold.valen.game.source.readers.vpk;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

public enum VpkVersion implements ValueEnum<Integer> {
    ONE(1, 12),
    TWO(2, 28),
    ;

    private final int value;
    private final int size;

    VpkVersion(int value, int size) {
        this.value = value;
        this.size = size;
    }

    public static VpkVersion read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(VpkVersion.class, reader.readInt());
    }

    public int size() {
        return size;
    }

    @Override
    public Integer value() {
        return value;
    }
}

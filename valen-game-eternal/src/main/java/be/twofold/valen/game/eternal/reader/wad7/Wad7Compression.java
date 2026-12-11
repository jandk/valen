package be.twofold.valen.game.eternal.reader.wad7;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;

/**
 * Pretty sure this is just the oodle compression type. But I've only seen 0 and 11.
 */
public enum Wad7Compression implements ValueEnum<Integer> {
    NONE(0),
    SELKIE(11),
    ;

    private final int value;

    Wad7Compression(int value) {
        this.value = value;
    }

    public static Wad7Compression read(BinaryReader reader) throws IOException {
        return ValueEnum.fromValue(Wad7Compression.class, reader.readInt());
    }

    @Override
    public Integer value() {
        return value;
    }
}

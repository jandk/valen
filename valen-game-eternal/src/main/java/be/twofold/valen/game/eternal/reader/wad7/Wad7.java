package be.twofold.valen.game.eternal.reader.wad7;

import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.*;
import java.util.*;

public record Wad7(
    Wad7Header header,
    List<Wad7Entry> entries
) {
    public static Wad7 read(BinaryReader reader) throws IOException {
        reader.order(ByteOrder.BIG_ENDIAN);
        var header = Wad7Header.read(reader);

        var entryBytes = reader
            .position(header.tableOffset())
            .readBytes(Math.toIntExact(header.tableSize()));

        List<Wad7Entry> entries;
        try (var entryReader = BinaryReader.wrap(entryBytes).order(ByteOrder.BIG_ENDIAN)) {
            entries = entryReader.readObjects(entryReader.readInt(), Wad7Entry::read);
        }

        return new Wad7(
            header,
            entries
        );
    }
}

package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.util.*;

record Exr(
    ExrHeader header,
    List<Long> offsetTable
) implements Writable {
    Exr {
        Check.nonNull(header, "header");
        offsetTable = List.copyOf(offsetTable);
    }

    static Exr read(BinaryReader reader) throws IOException {
        var magic = reader.readInt();
        if (magic != 0x0131_2F76) {
            throw new IOException(String.format("Invalid magic number: 0x%08X", magic));
        }

        var version = reader.readInt();
        if ((version & 0xFF) != 2) {
            throw new IOException("Only version 2 is supported");
        }
        if ((version & 0xFFFF_FF00) != 0) {
            throw new IOException("Unsupported flags set");
        }

        var header = ExrHeader.read(reader);
        var dataWindow = header.dataWindow();
        var numLines = dataWindow.yMax() - dataWindow.yMin() + 1;
        var linesPerBlock = header.compression().linesPerBlock();
        var numBlocks = (numLines + linesPerBlock - 1) / linesPerBlock;

        var offsetTable = new ArrayList<Long>(numBlocks);
        for (var i = 0; i < numBlocks; i++) {
            offsetTable.add(reader.readLong());
        }

        return new Exr(header, offsetTable);
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        writer.writeInt(0x0131_2F76);
        writer.writeInt(0x0000_0002);
        header.write(writer);
        for (var offset : offsetTable) {
            writer.writeLong(offset);
        }
    }
}

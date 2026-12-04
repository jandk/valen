package be.twofold.valen.export.dds;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.*;
import java.util.*;

public record DdsHeader(
    Set<DdsHeaderFlags> flags,
    int height,
    int width,
    int pitchOrLinearSize,
    int depth,
    int mipMapCount,
    DdsPixelFormat pixelFormat,
    Set<DdsHeaderCaps1> caps1,
    Set<DdsHeaderCaps2> caps2,
    Optional<DdsHeaderDxt10> header10
) {
    public static final int SIZE = 124;
    public static final int MAGIC = 0x20534444;

    public DdsHeader {
        flags = Set.copyOf(flags);
        Objects.requireNonNull(pixelFormat);
        caps1 = Set.copyOf(caps1);
        caps2 = Set.copyOf(caps2);
    }

    public static DdsHeader fromBuffer(ByteBuffer buffer) throws DdsException {
        if (buffer.getInt() != MAGIC) {
            throw new DdsException("Invalid magic");
        }
        if (buffer.getInt() != SIZE) {
            throw new DdsException("Invalid size");
        }
        var flags = DdsHeaderFlags.fromValue(buffer.getInt());
        var height = buffer.getInt();
        var width = buffer.getInt();
        var pitchOrLinearSize = buffer.getInt();
        var depth = buffer.getInt();
        var mipMapCount = buffer.getInt();
        buffer.position(buffer.position() + 44);
        var pixelFormat = DdsPixelFormat.fromBuffer(buffer);
        var caps1 = DdsHeaderCaps1.fromValue(buffer.getInt());
        var caps2 = DdsHeaderCaps2.fromValue(buffer.getInt());
        buffer.position(buffer.position() + 12);
        var header10 = pixelFormat.fourCC() == DdsPixelFormatFourCC.DX10 ? DdsHeaderDxt10.fromBuffer(buffer) : null;

        return new DdsHeader(
            flags,
            height,
            width,
            pitchOrLinearSize,
            depth,
            mipMapCount,
            pixelFormat,
            caps1,
            caps2,
            Optional.ofNullable(header10)
        );
    }

    public void writeTo(BinaryWriter writer) throws IOException {
        writer.writeInt(MAGIC); // "DDS "
        writer.writeInt(SIZE); // size
        writer.writeInt(FlagEnum.toValue(flags));
        writer.writeInt(height);
        writer.writeInt(width);
        writer.writeInt(pitchOrLinearSize);
        writer.writeInt(depth);
        writer.writeInt(mipMapCount);
        writer.writeZeros(11 * Integer.BYTES); // reserved
        pixelFormat.writeTo(writer);
        writer.writeInt(FlagEnum.toValue(caps1));
        writer.writeInt(FlagEnum.toValue(caps2));
        writer.writeInt(0); // caps3
        writer.writeInt(0); // caps4
        writer.writeInt(0); // reserved
        if (header10.isPresent()) {
            header10.get().writeTo(writer);
        }
    }
}

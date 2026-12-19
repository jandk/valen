package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.texture.exr.model.*;
import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.math.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.charset.*;

record ExrAttribute(
    String name,
    String type,
    Object value
) implements Writable {
    ExrAttribute {
        Check.nonNull(name, "name");
        Check.nonNull(type, "type");
        Check.nonNull(value, "value");
    }

    static ExrAttribute read(BinaryReader reader) throws IOException {
        var name = reader.readString(StringFormat.NULL_TERM);
        var type = reader.readString(StringFormat.NULL_TERM);
        var value = readValue(reader, type, reader.readInt());

        return new ExrAttribute(
            name,
            type,
            value
        );
    }

    private static Object readValue(BinaryReader reader, String type, int size) throws IOException {
        return switch (type) {
            case "box2i" -> Box2i.read(reader);
            case "chlist" -> ChannelList.read(reader);
            case "chromaticities" -> Chromaticities.read(reader);
            case "compression" -> Compression.read(reader);
            case "float" -> reader.readFloat();
            case "lineOrder" -> LineOrder.read(reader);
            case "preview" -> Preview.read(reader);
            case "string" -> reader.readString(size, StandardCharsets.US_ASCII);
            case "v2f" -> Vector2.read(reader);
            default -> throw new UnsupportedOperationException("Unsupported type: " + type);
        };
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        var buffer = new BytesBinaryWriter();
        writeValue(buffer);
        var bytes = buffer.toBytes();

        writer.writeString(name, StringFormat.NULL_TERM);
        writer.writeString(type, StringFormat.NULL_TERM);
        writer.writeInt(bytes.length());
        writer.writeBytes(bytes);

    }

    private void writeValue(BinaryWriter writer) throws IOException {
        switch (value) {
            case Writable writable -> writable.write(writer);
            case Float f -> writer.writeFloat(f);
            case String s -> writer.writeBytes(Bytes.wrap(s.getBytes(StandardCharsets.US_ASCII)));
            case Vector2 v2 -> {
                writer.writeFloat(v2.x());
                writer.writeFloat(v2.y());
            }
            default -> throw new UnsupportedOperationException("Unsupported EXR attribute value: " + value.getClass());
        }
    }
}

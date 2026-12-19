package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.texture.exr.model.*;
import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.math.*;

import java.io.*;
import java.util.*;

record ExrHeader(
    Map<String, ExrAttribute> attributes
) implements Writable {
    ExrHeader {
        attributes = Map.copyOf(attributes);
    }

    static ExrHeader read(BinaryReader reader) throws IOException {
        var attributes = new HashMap<String, ExrAttribute>();
        while (reader.readByte() != 0) {
            reader.position(reader.position() - 1);
            var attribute = ExrAttribute.read(reader);
            attributes.put(attribute.name(), attribute);
        }

        return new ExrHeader(attributes);
    }

    <T> T get(ExrAttributeType<T> type) {
        var attribute = attributes.get(type.name());
        if (attribute == null) {
            throw new IllegalArgumentException("Attribute " + type.name() + " not found");
        }

        return type.clazz().cast(attribute.value());
    }

    ChannelList channels() {
        return get(ExrAttributeType.CHANNELS);
    }

    Compression compression() {
        return get(ExrAttributeType.COMPRESSION);
    }

    Box2i dataWindow() {
        return get(ExrAttributeType.DATA_WINDOW);
    }

    Box2i displayWindow() {
        return get(ExrAttributeType.DISPLAY_WINDOW);
    }

    LineOrder lineOrder() {
        return get(ExrAttributeType.LINE_ORDER);
    }

    float pixelAspectRatio() {
        return get(ExrAttributeType.PIXEL_ASPECT_RATIO);
    }

    Vector2 screenWindowCenter() {
        return get(ExrAttributeType.SCREEN_WINDOW_CENTER);
    }

    float screenWindowWidth() {
        return get(ExrAttributeType.SCREEN_WINDOW_WIDTH);
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        var sorted = attributes.values().stream()
            .sorted(Comparator.comparing(ExrAttribute::name))
            .toList();
        for (var attribute : sorted) {
            attribute.write(writer);
        }
        writer.writeByte((byte) 0);
    }
}

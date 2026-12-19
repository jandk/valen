package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.texture.exr.model.*;
import wtf.reversed.toolbox.math.*;
import wtf.reversed.toolbox.util.*;

record ExrAttributeType<T>(
    String name,
    String type,
    Class<T> clazz
) {
    static final ExrAttributeType<ChannelList> CHANNELS = new ExrAttributeType<>("channels", "chlist", ChannelList.class);
    static final ExrAttributeType<Compression> COMPRESSION = new ExrAttributeType<>("compression", "compression", Compression.class);
    static final ExrAttributeType<Box2i> DATA_WINDOW = new ExrAttributeType<>("dataWindow", "box2i", Box2i.class);
    static final ExrAttributeType<Box2i> DISPLAY_WINDOW = new ExrAttributeType<>("displayWindow", "box2i", Box2i.class);
    static final ExrAttributeType<LineOrder> LINE_ORDER = new ExrAttributeType<>("lineOrder", "lineOrder", LineOrder.class);
    static final ExrAttributeType<Float> PIXEL_ASPECT_RATIO = new ExrAttributeType<>("pixelAspectRatio", "float", Float.class);
    static final ExrAttributeType<Vector2> SCREEN_WINDOW_CENTER = new ExrAttributeType<>("screenWindowCenter", "v2f", Vector2.class);
    static final ExrAttributeType<Float> SCREEN_WINDOW_WIDTH = new ExrAttributeType<>("screenWindowWidth", "float", Float.class);

    ExrAttributeType {
        Check.nonNull(name, "name");
        Check.nonNull(type, "type");
        Check.nonNull(clazz, "clazz");
    }

    ExrAttribute of(T value) {
        return new ExrAttribute(name, type, value);
    }
}

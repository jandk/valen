package be.twofold.valen.core.geometry;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

public record VertexBuffer<T extends Slice>(
    T data,
    VertexFormat<T> format
) {
    public VertexBuffer {
        Check.nonNull(data, "data");
        Check.nonNull(format, "format");
        Check.multipleOf(data.length(), format.components(), "data");
    }

    public int vertexCount() {
        return data.length() / format.components();
    }
}

package be.twofold.valen.core.geometry;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

public record VertexFormat<T extends Slice>(
    ComponentType<T> type,
    int components,
    boolean normalized
) {
    public static final VertexFormat<Floats.Mutable> FLOAT2 = new VertexFormat<>(ComponentType.FLOAT, 2, false);
    public static final VertexFormat<Floats.Mutable> FLOAT3 = new VertexFormat<>(ComponentType.FLOAT, 3, false);
    public static final VertexFormat<Floats.Mutable> FLOAT4 = new VertexFormat<>(ComponentType.FLOAT, 4, false);
    public static final VertexFormat<Bytes.Mutable> UNORM8X4 = new VertexFormat<>(ComponentType.UNSIGNED_BYTE, 4, true);

    public VertexFormat {
        Check.nonNull(type, "type");
        Check.positive(components, "components");
    }

    public T allocate(int capacity) {
        return type.allocate(capacity);
    }
}

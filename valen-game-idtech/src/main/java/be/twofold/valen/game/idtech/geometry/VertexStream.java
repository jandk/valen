package be.twofold.valen.game.idtech.geometry;

import wtf.reversed.toolbox.util.*;

public record VertexStream(
    int offset,
    int stride
) {
    public VertexStream {
        Check.nonNegative(offset, "offset");
        Check.nonNegative(stride, "stride");
    }
}

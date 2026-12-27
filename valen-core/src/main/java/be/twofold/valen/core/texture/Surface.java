package be.twofold.valen.core.texture;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

public record Surface(
    TextureFormat format,
    int width,
    int height,
    int depth,
    Bytes data
) {
    public Surface {
        Check.nonNull(format, "format");
        Check.positive(width, "width");
        Check.positive(height, "height");
        Check.positive(depth, "depth");
        Check.nonNull(data, "data");
        int expectedSize = format.surfaceSize(width, height, depth);
        Check.argument(data.length() == expectedSize,
            () -> String.format("Expected %d bytes, got %d", expectedSize, data.length()));
    }

    public int offset(int x, int y, int z) {
        return ((z * height + y) * width + x) * format.blockSize();
    }

    public int sliceOffset(int slice) {
        Check.index(slice, depth);
        return format.surfaceSize(width, height, slice);
    }

    public Surface slice(int z) {
        var size = format.surfaceSize(width, height, 1);
        return new Surface(format, width, height, 1, data.slice(sliceOffset(z), size));
    }
}

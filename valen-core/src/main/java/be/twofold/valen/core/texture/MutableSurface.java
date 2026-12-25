package be.twofold.valen.core.texture;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

public record MutableSurface(
    TextureFormat format,
    int width,
    int height,
    int depth,
    Bytes.Mutable data
) {
    public static MutableSurface allocate(int width, int height, int depth, TextureFormat format) {
        var data = Bytes.allocate(format.surfaceSize(width, height, depth));
        return new MutableSurface(format, width, height, depth, data);
    }

    public Surface asReadOnly() {
        return new Surface(format, width, height, depth, data.asReadOnly());
    }

    public int offset(int x, int y, int z) {
        return ((z * height + y) * width + x) * format.blockSize();
    }

    public void copyFrom(
        Surface src, int srcX, int srcY,
        int dstX, int dstY, int w, int h
    ) {
        copyCheck(src, srcX, srcY, w, h);
        copyCheck(asReadOnly(), dstX, dstY, w, h);
        Check.argument(src.format() == format, "format mismatch");

        int blockWidth = format.blockWidth();
        int blockHeight = format.blockHeight();
        Check.multipleOf(srcX, blockWidth, "srcX");
        Check.multipleOf(srcY, blockHeight, "srcY");
        Check.multipleOf(dstX, blockWidth, "dstX");
        Check.multipleOf(dstY, blockHeight, "dstY");

        var srcTileX = Math.ceilDiv(srcX, blockWidth);
        var srcTileY = Math.ceilDiv(srcY, blockHeight);
        var srcTileWidth = src.width() / blockWidth;

        var dstTileX = Math.ceilDiv(dstX, blockWidth);
        var dstTileY = Math.ceilDiv(dstY, blockHeight);
        var dstTileWidth = width / blockWidth;

        var tileStride = Math.ceilDiv(w, blockWidth) * format.blockSize();
        var tileHeight = Math.ceilDiv(h, blockHeight);

        for (var ty = 0; ty < tileHeight; ty++) {
            var srcIndex = ((srcTileY + ty) * srcTileWidth + srcTileX) * format.blockSize();
            var dstIndex = ((dstTileY + ty) * dstTileWidth + dstTileX) * format.blockSize();
            src.data().slice(srcIndex, tileStride).copyTo(data, dstIndex);
        }
    }

    private static void copyCheck(Surface surface, int x, int y, int w, int h) {
        Check.fromIndexSize(x, w, surface.width());
        Check.fromIndexSize(y, h, surface.height());
        Check.argument(surface.depth() == 1, "depth must be 1");
    }
}

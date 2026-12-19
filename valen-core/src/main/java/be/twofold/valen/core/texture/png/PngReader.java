package be.twofold.valen.core.texture.png;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import javax.imageio.*;
import javax.imageio.stream.*;
import java.awt.image.*;
import java.io.*;
import java.lang.invoke.*;
import java.nio.*;

public final class PngReader implements AssetReader.Binary<Texture, Asset> {
    private static final VarHandle VH_INT_LE = MethodHandles
        .byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN)
        .withInvokeExactBehavior();

    @Override
    public boolean canRead(Asset asset) {
        return asset.id().path().extension().equalsIgnoreCase("png");
    }

    @Override
    public Texture read(BinaryReader reader, Asset asset, LoadingContext context) throws IOException {
        var image = ImageIO.read(new MemoryCacheImageInputStream(reader.readRemaining().asInputStream()));
        if (image == null) {
            throw new IOException("Not a readable PNG: " + asset.id());
        }
        if (image.getColorModel() instanceof IndexColorModel palette) {
            return fromIndexed(image, palette);
        }

        var buffer = image.getRaster().getDataBuffer();
        var surface = switch (buffer) {
            case DataBufferByte bytes -> fromBytes(image, bytes.getData());
            case DataBufferUShort shorts -> fromShorts(image, shorts.getData());
            default ->
                throw new UnsupportedOperationException("Unsupported PNG buffer: " + buffer.getClass().getSimpleName());
        };
        return Texture.fromSurface(surface);
    }

    private Surface fromBytes(BufferedImage image, byte[] data) {
        var format = switch (image.getType()) {
            case BufferedImage.TYPE_4BYTE_ABGR -> {
                for (var i = 0; i < data.length; i += 4) {
                    VH_INT_LE.set(data, i, Integer.reverseBytes((int) VH_INT_LE.get(data, i)));
                }
                yield TextureFormat.R8G8B8A8_SRGB;
            }
            case BufferedImage.TYPE_3BYTE_BGR -> TextureFormat.B8G8R8_SRGB;
            case BufferedImage.TYPE_BYTE_GRAY -> TextureFormat.R8_SRGB;
            case BufferedImage.TYPE_CUSTOM -> {
                if (image.getRaster().getNumBands() == 2) {
                    yield TextureFormat.L8A8_UNORM;
                }
                throw new UnsupportedOperationException("Unsupported PNG image type: " + image.getType());
            }
            default -> throw new UnsupportedOperationException("Unsupported PNG image type: " + image.getType());
        };
        return new Surface(format, image.getWidth(), image.getHeight(), 1, Bytes.wrap(data));
    }

    private Surface fromShorts(BufferedImage image, short[] data) {
        var bands = image.getRaster().getNumBands();
        var format = switch (bands) {
            case 1 -> TextureFormat.R16_UNORM;
            case 4 -> TextureFormat.R16G16B16A16_UNORM;
            default -> throw new UnsupportedOperationException("Unsupported 16-bit PNG band count: " + bands);
        };

        var bytes = new byte[data.length * Short.BYTES];
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(data);
        return new Surface(format, image.getWidth(), image.getHeight(), 1, Bytes.wrap(bytes));
    }

    private Texture fromIndexed(BufferedImage image, IndexColorModel palette) {
        var width = image.getWidth();
        var height = image.getHeight();
        var alpha = palette.hasAlpha();
        var data = new byte[width * height * (alpha ? 4 : 3)];
        var row = new int[width];
        var raster = image.getRaster();
        for (int y = 0, o = 0; y < height; y++) {
            raster.getPixels(0, y, width, 1, row);
            for (var index : row) {
                data[o++] = (byte) palette.getRed(index);
                data[o++] = (byte) palette.getGreen(index);
                data[o++] = (byte) palette.getBlue(index);
                if (alpha) {
                    data[o++] = (byte) palette.getAlpha(index);
                }
            }
        }
        var format = alpha ? TextureFormat.R8G8B8A8_SRGB : TextureFormat.R8G8B8_SRGB;
        return Texture.fromSurface(new Surface(format, width, height, 1, Bytes.wrap(data)));
    }
}

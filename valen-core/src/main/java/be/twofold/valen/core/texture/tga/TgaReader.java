package be.twofold.valen.core.texture.tga;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.lang.invoke.*;
import java.nio.*;

public final class TgaReader implements AssetReader.Binary<Texture, Asset> {
    private static final VarHandle VH_SHORT_LE = MethodHandles
        .byteArrayViewVarHandle(short[].class, ByteOrder.LITTLE_ENDIAN)
        .withInvokeExactBehavior();
    private static final VarHandle VH_INT_LE = MethodHandles
        .byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN)
        .withInvokeExactBehavior();

    @Override
    public boolean canRead(Asset asset) {
        return asset.id().path().extension().equalsIgnoreCase("tga");
    }

    @Override
    public Texture read(BinaryReader reader, Asset asset, LoadingContext context) throws IOException {
        var header = TgaHeader.read(reader);
        var format = mapFormat(header);
        reader.skip(header.idLength());
        var palette = readColorMap(reader, header);

        var n = header.width() * header.height();
        var inBpp = Math.ceilDiv(header.pixelDepth(), 8);
        var outBpp = format.blockSize();
        var data = new byte[n * outBpp];
        var offset = n * (outBpp - inBpp);
        var length = n * inBpp;

        if (header.imageType().rle()) {
            decodeRle(reader, data, offset, length, inBpp);
        } else {
            reader.readBytes(Bytes.Mutable.wrap(data, offset, length));
        }

        if (!header.topToBottom()) {
            flipRows(data, offset, header.width() * inBpp, header.height());
        }
        if (palette != null) {
            applyColorMap(data, offset, inBpp, outBpp, palette, header);
        } else if ((inBpp == 2) && (inBpp != outBpp)) {
            expand16(data, offset, n, outBpp, header.pixelDepth() == 16 && header.alphaDepth() == 1);
        }

        var dataBytes = Bytes.wrap(data);
        var surface = new Surface(format, header.width(), header.height(), 1, dataBytes);
        return Texture.fromSurface(surface);
    }

    private TextureFormat mapFormat(TgaHeader header) {
        return switch (header.imageType()) {
            case INDEXED, INDEXED_RLE -> switch (header.colorMapEntrySize()) {
                case 15, 24 -> TextureFormat.B8G8R8_SRGB;
                case 16, 32 -> TextureFormat.B8G8R8A8_SRGB;
                default ->
                    throw new UnsupportedOperationException("Unsupported TGA color map entry size: " + header.colorMapEntrySize());
            };
            case TRUE_COLOR, TRUE_COLOR_RLE -> switch (header.pixelDepth()) {
                case 15, 24 -> TextureFormat.B8G8R8_SRGB;
                case 16, 32 -> TextureFormat.B8G8R8A8_SRGB;
                default ->
                    throw new UnsupportedOperationException("Unsupported TGA true color pixel depth: " + header.pixelDepth());
            };
            case GRAYSCALE, GRAYSCALE_RLE -> switch (header.pixelDepth()) {
                case 8 -> TextureFormat.R8_SRGB;
                case 16 -> TextureFormat.L8A8_UNORM;
                default ->
                    throw new UnsupportedOperationException("Unsupported TGA grayscale pixel depth: " + header.pixelDepth());
            };
        };
    }

    private byte[] readColorMap(BinaryReader reader, TgaHeader header) throws IOException {
        if (!header.imageType().indexed()) {
            reader.skip(header.colorMapSize());
            return null;
        }

        if (!header.hasColorMap()) {
            throw new IOException("Indexed TGA without a color map");
        }
        if ((header.pixelDepth() != 8) && (header.pixelDepth() != 16)) {
            throw new IOException("Invalid TGA index depth: " + header.pixelDepth());
        }

        var length = header.colorMapLength();
        var entrySize = header.colorMapEntrySize();
        var alpha = (entrySize == 16) && (header.alphaDepth() == 1);

        var colorMap = new byte[length * 4];
        for (int i = 0, o = 0; i < length; i++, o += 4) {
            switch (entrySize) {
                case 15, 16 -> VH_INT_LE.set(colorMap, o, unpack16(reader.readUnsignedShort(), alpha));
                case 24 -> {
                    colorMap[o/**/] = reader.readByte();
                    colorMap[o + 1] = reader.readByte();
                    colorMap[o + 2] = reader.readByte();
                    colorMap[o + 3] = (byte) 0xFF;
                }
                case 32 -> {
                    colorMap[o/**/] = reader.readByte();
                    colorMap[o + 1] = reader.readByte();
                    colorMap[o + 2] = reader.readByte();
                    colorMap[o + 3] = reader.readByte();
                }
            }
        }
        return colorMap;
    }

    private int unpack16(int value, boolean alpha) {
        var b = expand5(value & 0x1F);
        var g = expand5((value >> 5) & 0x1F);
        var r = expand5((value >> 10) & 0x1F);
        var a = (!alpha || ((value & 0x8000) != 0)) ? 0xFF : 0x00;
        return b | (g << 8) | (r << 16) | (a << 24);
    }

    private int expand5(int value) {
        return (value << 3) | (value >> 2);
    }

    private void decodeRle(BinaryReader reader, byte[] dst, int offset, int length, int bpp) throws IOException {
        var end = offset + length;
        for (var o = offset; o < end; ) {
            var packet = reader.readUnsignedByte();
            var count = Math.min(((packet & 0x7F) + 1) * bpp, end - o);
            if ((packet & 0x80) != 0) {
                for (var b = 0; b < bpp; b++) {
                    dst[o + b] = reader.readByte();
                }

                // Same trick as in LZUtils
                var filled = bpp;
                while (filled < count) {
                    var chunk = Math.min(filled, count - filled);
                    System.arraycopy(dst, o, dst, o + filled, chunk);
                    filled += chunk;
                }
            } else {
                reader.readBytes(Bytes.Mutable.wrap(dst, o, count));
            }
            o += count;
        }
    }

    private void flipRows(byte[] data, int offset, int stride, int height) {
        var temp = new byte[stride];

        for (int top = 0, bot = height - 1; top < bot; top++, bot--) {
            var t = offset + top * stride;
            var b = offset + bot * stride;
            System.arraycopy(data, t, temp, 0, stride);
            System.arraycopy(data, b, data, t, stride);
            System.arraycopy(temp, 0, data, b, stride);
        }
    }

    private void applyColorMap(byte[] data, int offset, int inBpp, int outBpp, byte[] colorMap, TgaHeader header) throws IOException {
        var n = header.width() * header.height();
        var first = header.colorMapFirst();
        var entries = colorMap.length / 4;

        for (var p = 0; p < n - 1; p++) {
            var entry = readIndex(data, offset + p * inBpp, inBpp, first, entries);
            VH_INT_LE.set(data, p * outBpp, (int) VH_INT_LE.get(colorMap, entry * 4));
        }

        // With 3-byte output, a 4-byte write for the last pixel would run past the end
        var entry = readIndex(data, offset + (n - 1) * inBpp, inBpp, first, entries);
        System.arraycopy(colorMap, entry * 4, data, (n - 1) * outBpp, outBpp);
    }

    private int readIndex(byte[] data, int i, int inBpp, int first, int entries) throws IOException {
        var index = inBpp == 1
            ? Byte.toUnsignedInt(data[i])
            : Short.toUnsignedInt((short) VH_SHORT_LE.get(data, i));
        var entry = index - first;
        if (entry < 0 || entry >= entries) {
            throw new IOException("TGA color map index out of range: " + index);
        }
        return entry;
    }

    private void expand16(byte[] data, int offset, int n, int outBpp, boolean alpha) {
        for (var p = 0; p < n - 1; p++) {
            var i = offset + p * 2;
            var value = Short.toUnsignedInt((short) VH_SHORT_LE.get(data, i));
            VH_INT_LE.set(data, p * outBpp, unpack16(value, alpha));
        }

        var i = offset + (n - 1) * 2;
        var bgra = unpack16(Byte.toUnsignedInt(data[i]) | Byte.toUnsignedInt(data[i + 1]) << 8, alpha);
        var o = (n - 1) * outBpp;
        for (var b = 0; b < outBpp; b++) {
            data[o + b] = (byte) (bgra >> (b * 8));
        }
    }
}

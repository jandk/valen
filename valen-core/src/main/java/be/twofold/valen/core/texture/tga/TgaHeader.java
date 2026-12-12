package be.twofold.valen.core.texture.tga;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record TgaHeader(
    int idLength,
    boolean hasColorMap,
    TgaImageType imageType,
    int colorMapFirst,
    int colorMapLength,
    int colorMapEntrySize,
    int xOrigin,
    int yOrigin,
    int width,
    int height,
    int pixelDepth,
    int imageDescriptor
) {
    public static TgaHeader read(BinaryReader reader) throws IOException {
        var idLength = reader.readUnsignedByte();
        var hasColorMap = reader.readBool(BoolFormat.BYTE);
        var imageType = TgaImageType.read(reader);
        var colorMapFirst = reader.readUnsignedShort();
        var colorMapLength = reader.readUnsignedShort();
        var colorMapEntrySize = reader.readUnsignedByte();
        var xOrigin = reader.readUnsignedShort();
        var yOrigin = reader.readUnsignedShort();
        var width = reader.readUnsignedShort();
        var height = reader.readUnsignedShort();
        var pixelDepth = reader.readUnsignedByte();
        var imageDescriptor = reader.readUnsignedByte();

        if (width == 0 || height == 0) {
            throw new IOException("Unsupported TGA width or height: " + width + "x" + height);
        }
        if ((imageDescriptor & 0xD0) != 0) { // rtl and/or interleaved
            throw new UnsupportedOperationException("Unsupported TGA image descriptor: " + imageDescriptor);
        }

        return new TgaHeader(
            idLength,
            hasColorMap,
            imageType,
            colorMapFirst,
            colorMapLength,
            colorMapEntrySize,
            xOrigin,
            yOrigin,
            width,
            height,
            pixelDepth,
            imageDescriptor
        );
    }

    int colorMapSize() {
        return hasColorMap
            ? colorMapLength * Math.ceilDiv(colorMapEntrySize, 8)
            : 0;
    }

    int alphaDepth() {
        return imageDescriptor & 0x0F;
    }

    boolean topToBottom() {
        return (imageDescriptor & 0x20) != 0;
    }
}

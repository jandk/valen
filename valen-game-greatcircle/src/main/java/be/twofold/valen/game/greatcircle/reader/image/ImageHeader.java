package be.twofold.valen.game.greatcircle.reader.image;

import be.twofold.valen.game.idtech.reader.image.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public record ImageHeader(
    byte version,
    TextureType textureType,
    TextureMaterialKind materialKind,
    int width,
    int height,
    int depth,
    int arraySize,
    int numLevels,
    int borderWidth,
    float albedoSpecularBias,
    float albedoSpecularScale,
    boolean environment,
    TextureFormat format,
    short atlasPadding,
    boolean streamed,
    boolean singleStream,
    boolean noMips,
    boolean fftBloom,
    int minMip,
    int numStreamedMips,
    int streamedSize,
    boolean singleStreamOverride
) {
    public static ImageHeader read(BinaryReader reader) throws IOException {
        // headerMagic: "BIM" + version
        reader.expectByte((byte) 'B');
        reader.expectByte((byte) 'I');
        reader.expectByte((byte) 'M');
        var version = reader.readByte();
        if (version < 29 || version > 31) {
            throw new IOException("Unsupported image version: " + version);
        }

        var textureType = TextureType.read(reader);
        var materialKind = TextureMaterialKind.read(reader);
        var width = reader.readInt();
        var height = reader.readInt();
        var depth = reader.readInt();
        var arraySize = version >= 31 ? reader.readInt() : 1;
        var numLevels = reader.readInt();
        var borderWidth = reader.readInt();
        var albedoSpecularBias = reader.readFloat();
        var albedoSpecularScale = reader.readFloat();
        var environment = reader.readBool(BoolFormat.BYTE);
        var format = toTextureFormat(reader.readInt());
        var atlasPadding = reader.readShort();
        var streamed = reader.readBool(BoolFormat.BYTE);
        var singleStream = reader.readBool(BoolFormat.BYTE);
        var noMips = reader.readBool(BoolFormat.BYTE);
        var fftBloom = reader.readBool(BoolFormat.BYTE);
        var minMip = reader.readInt();
        var numStreamedMips = reader.readInt();
        var streamedSize = reader.readInt(); // ignored
        var singleStreamOverride = reader.readBool(BoolFormat.BYTE);

        return new ImageHeader(
            version,
            textureType,
            materialKind,
            width,
            height,
            depth,
            arraySize,
            numLevels,
            borderWidth,
            albedoSpecularBias,
            albedoSpecularScale,
            environment,
            format,
            atlasPadding,
            streamed,
            singleStream,
            noMips,
            fftBloom,
            minMip,
            numStreamedMips,
            streamedSize,
            singleStreamOverride
        );
    }


    private static TextureFormat toTextureFormat(int value) {
        return switch (value) {
            case +0 -> TextureFormat.FMT_NONE;
            case +1 -> TextureFormat.FMT_RGBA32F;
            case +2 -> TextureFormat.FMT_RGBA16F;
            case +3 -> TextureFormat.FMT_RGBA8;
            case +4 -> TextureFormat.FMT_ARGB8;
            case +5 -> TextureFormat.FMT_ALPHA;
            case +6 -> TextureFormat.FMT_L8A8;
            case +7 -> TextureFormat.FMT_RG8;
            case +8 -> TextureFormat.FMT_LUM8_DEPRECATED;
            case +9 -> TextureFormat.FMT_INT8_DEPRECATED;
            case 10 -> TextureFormat.FMT_BC1;
            case 11 -> TextureFormat.FMT_BC3;
            case 12 -> TextureFormat.FMT_DEPTH;
            case 13 -> TextureFormat.FMT_DEPTH_STENCIL;
            case 14 -> TextureFormat.FMT_X32F;
            case 15 -> TextureFormat.FMT_Y16F_X16F;
            case 16 -> TextureFormat.FMT_X16;
            case 17 -> TextureFormat.FMT_Y16_X16;
            case 18 -> TextureFormat.FMT_RGB565;
            case 19 -> TextureFormat.FMT_R8;
            case 20 -> TextureFormat.FMT_R11FG11FB10F;
            case 21 -> TextureFormat.FMT_X16F;
            case 22 -> TextureFormat.FMT_BC6H_UF16;
            case 23 -> TextureFormat.FMT_BC7;
            case 24 -> TextureFormat.FMT_BC4;
            case 25 -> TextureFormat.FMT_BC5;
            case 26 -> TextureFormat.FMT_RG16F;
            case 27 -> TextureFormat.FMT_R10G10B10A2;
            case 28 -> TextureFormat.FMT_RG32F;
            case 29 -> TextureFormat.FMT_R32_UINT;
            case 30 -> TextureFormat.FMT_R16_UINT;
            case 31 -> TextureFormat.FMT_DEPTH16;
            case 32 -> TextureFormat.FMT_RGBA8_SRGB;
            case 33 -> TextureFormat.FMT_BC1_SRGB;
            case 34 -> TextureFormat.FMT_BC3_SRGB;
            case 35 -> TextureFormat.FMT_BC7_SRGB;
            case 36 -> TextureFormat.FMT_BC6H_SF16;
            case 37 -> TextureFormat.FMT_ASTC_4X4;
            case 38 -> TextureFormat.FMT_ASTC_4X4_SRGB;
            case 39 -> TextureFormat.FMT_ASTC_5X4;
            case 40 -> TextureFormat.FMT_ASTC_5X4_SRGB;
            case 41 -> TextureFormat.FMT_ASTC_5X5;
            case 42 -> TextureFormat.FMT_ASTC_5X5_SRGB;
            case 43 -> TextureFormat.FMT_ASTC_6X5;
            case 44 -> TextureFormat.FMT_ASTC_6X5_SRGB;
            case 45 -> TextureFormat.FMT_ASTC_6X6;
            case 46 -> TextureFormat.FMT_ASTC_6X6_SRGB;
            case 47 -> TextureFormat.FMT_ASTC_8X5;
            case 48 -> TextureFormat.FMT_ASTC_8X5_SRGB;
            case 49 -> TextureFormat.FMT_ASTC_8X6;
            case 50 -> TextureFormat.FMT_ASTC_8X6_SRGB;
            case 51 -> TextureFormat.FMT_ASTC_8X8;
            case 52 -> TextureFormat.FMT_ASTC_8X8_SRGB;
            case 53 -> TextureFormat.FMT_DEPTH32F;
            case 54 -> TextureFormat.FMT_BC1_ZERO_ALPHA;
            case 55 -> TextureFormat.FMT_R8_UINT;
            case 56 -> TextureFormat.FMT_R9G9B9E5;
            case 57 -> TextureFormat.FMT_RGBA32_UINT;
            case 58 -> TextureFormat.FMT_RG32_UINT;
            case 59 -> TextureFormat.FMT_STENCIL;
            case 60 -> TextureFormat.FMT_RGBA8_SNORM;
            default -> throw new UnsupportedOperationException("Unsupported texture format value " + value);
        };
    }

    int totalMipCount() {
        var count = numLevels * Math.max(arraySize, 1);
        return switch (textureType) {
            case TT_2D, TT_3D -> count;
            case TT_CUBIC -> count * 6;
        };
    }
}

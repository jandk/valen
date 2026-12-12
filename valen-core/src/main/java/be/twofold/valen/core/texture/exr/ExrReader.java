package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import be.twofold.valen.core.texture.exr.model.*;
import be.twofold.valen.core.texture.exr.model.Channel;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public final class ExrReader implements AssetReader.Binary<Texture, Asset> {
    @Override
    public boolean canRead(Asset asset) {
        return asset.id().path().extension().equalsIgnoreCase("exr");
    }

    @Override
    public Texture read(BinaryReader reader, Asset asset, LoadingContext context) throws IOException {
        var exr = Exr.read(reader);
        var header = exr.header();
        if (header.compression() != Compression.NO_COMPRESSION) {
            throw new UnsupportedOperationException("Unsupported EXR compression: " + header.compression());
        }

        var channels = header.channels().channels();
        var mapping = mapChannels(channels);
        var format = mapFormat(mapping);

        var window = header.dataWindow();
        var width = window.xMax() - window.xMin() + 1;
        var height = window.yMax() - window.yMin() + 1;
        var bpp = format.blockSize();
        var data = new byte[width * height * bpp];
        var line = new byte[width * channels.size() * 2];

        for (var offset : exr.offsetTable()) {
            reader.position(offset);
            var y = reader.readInt() - window.yMin();
            var size = reader.readInt();
            if (y < 0 || y >= height || size != line.length) {
                throw new IOException("Invalid EXR chunk: y=" + y + ", size=" + size);
            }
            reader.readBytes(Bytes.Mutable.wrap(line));
            scatterLine(line, data, y * width * bpp, width, mapping, bpp);
        }

        var surface = new Surface(format, width, height, 1, Bytes.wrap(data));
        return Texture.fromSurface(surface);
    }

    private int[] mapChannels(List<Channel> channels) {
        var mapping = new int[channels.size()];
        for (var i = 0; i < channels.size(); i++) {
            var channel = channels.get(i);
            if (channel.xSampling() != 1 || channel.ySampling() != 1 || channel.pixelType() != PixelType.HALF) {
                throw new UnsupportedOperationException("Unsupported EXR channel: " + channel);
            }
            mapping[i] = switch (channel.name()) {
                case "R" -> 0;
                case "G" -> 1;
                case "B" -> 2;
                case "A" -> 3;
                default -> -1;
            };
        }
        return mapping;
    }

    private TextureFormat mapFormat(int[] mapping) {
        var components = Arrays.stream(mapping).max().orElse(-1) + 1;
        return switch (components) {
            case 1 -> TextureFormat.R16_SFLOAT;
            case 2 -> TextureFormat.R16G16_SFLOAT;
            case 3 -> TextureFormat.R16G16B16_SFLOAT;
            case 4 -> TextureFormat.R16G16B16A16_SFLOAT;
            default -> throw new UnsupportedOperationException("EXR has no R, G, B or A channel");
        };
    }

    private void scatterLine(byte[] src, byte[] dst, int dstOffset, int width, int[] mapping, int bpp) {
        var s = 0;
        for (var ch : mapping) {
            if (ch < 0) {
                s += width * 2;
                continue;
            }
            for (int x = 0, d = dstOffset + ch * 2; x < width; x++, s += 2, d += bpp) {
                dst[d/**/] = src[s/**/];
                dst[d + 1] = src[s + 1];
            }
        }
    }
}

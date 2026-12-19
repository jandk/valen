package be.twofold.valen.core.texture.exr;

import be.twofold.valen.core.export.*;
import be.twofold.valen.core.texture.*;
import be.twofold.valen.core.texture.exr.model.*;
import be.twofold.valen.core.texture.exr.model.Channel;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.math.*;

import java.io.*;
import java.util.*;
import java.util.function.*;
import java.util.stream.*;
import java.util.zip.*;

public final class ExrExporter extends TextureExporter {
    public ExrExporter() {
        super(false);
    }

    @Override
    public String getID() {
        return "texture.exr";
    }

    @Override
    public String getName() {
        return "OpenEXR";
    }

    @Override
    public String getExtension() {
        return "exr";
    }

    @Override
    public Class<Texture> getSupportedType() {
        return Texture.class;
    }

    @Override
    protected TextureFormat chooseFormat(TextureFormat format) {
        return format.hasAlpha()
            ? TextureFormat.R16G16B16A16_SFLOAT
            : TextureFormat.R16G16B16_SFLOAT;
    }

    @Override
    protected void doExport(Texture texture, BinaryWriter writer) throws IOException {
        var alpha = texture.format().hasAlpha();
        var names = alpha ? List.of("A", "B", "G", "R") : List.of("B", "G", "R");
        var components = alpha ? new int[]{3, 2, 1, 0} : new int[]{2, 1, 0};
        var stride = texture.format().blockSize();

        var width = texture.width();
        var height = texture.height();
        var src = texture.surfaces().getFirst().data().toArray();
        var lineSize = width * stride;

        var blocks = new ArrayList<byte[]>();
        try (var deflater = new Deflater()) {
            for (var y = 0; y < height; y += 16) {
                var lines = Math.min(16, height - y);
                var raw = new byte[lines * lineSize];
                for (var line = 0; line < lines; line++) {
                    gatherLine(src, (y + line) * lineSize, raw, line * lineSize, width, components, stride);
                }
                blocks.add(encodeBlock(raw, deflater));
            }
        }

        var window = new Box2i(0, 0, width - 1, height - 1);
        var channels = names.stream()
            .map(name -> new Channel(name, PixelType.HALF, false, 1, 1))
            .toList();

        var attributes = List.of(
            ExrAttributeType.CHANNELS.of(new ChannelList(channels)),
            ExrAttributeType.COMPRESSION.of(Compression.ZIP_COMPRESSION),
            ExrAttributeType.DATA_WINDOW.of(window),
            ExrAttributeType.DISPLAY_WINDOW.of(window),
            ExrAttributeType.LINE_ORDER.of(LineOrder.INCREASING_Y),
            ExrAttributeType.PIXEL_ASPECT_RATIO.of(1.0f),
            ExrAttributeType.SCREEN_WINDOW_CENTER.of(new Vector2(0.0f, 0.0f)),
            ExrAttributeType.SCREEN_WINDOW_WIDTH.of(1.0f)
        );

        var header = new ExrHeader(attributes.stream()
            .collect(Collectors.toMap(ExrAttribute::name, Function.identity())));

        var buffer = new BytesBinaryWriter();
        new Exr(header, List.of()).write(buffer);
        var offset = buffer.position() + 8L * blocks.size();
        var offsets = new ArrayList<Long>();
        for (var block : blocks) {
            offsets.add(offset);
            offset += 8 + block.length;
        }

        new Exr(header, offsets).write(writer);
        for (int i = 0; i < blocks.size(); i++) {
            var block = blocks.get(i);
            writer.writeInt(i * 16);
            writer.writeInt(block.length);
            writer.writeBytes(Bytes.wrap(block));
        }
    }

    private void gatherLine(byte[] src, int srcOff, byte[] dst, int dstOff, int width, int[] mapping, int stride) {
        var dstPos = dstOff;
        for (var ch : mapping) {
            for (int x = 0, srcPos = srcOff + ch * 2; x < width; x++, srcPos += stride, dstPos += 2) {
                dst[dstPos/**/] = src[srcPos/**/];
                dst[dstPos + 1] = src[srcPos + 1];
            }
        }
    }

    private byte[] encodeBlock(byte[] raw, Deflater deflater) {
        var n = raw.length;
        var tmp = new byte[n];
        var half = (n + 1) / 2;
        for (int i = 0, o = 0; i < n; i += 2, o++) {
            tmp[o /*  */] = raw[i/**/];
            tmp[o + half] = raw[i + 1];
        }
        var prev = tmp[0];
        for (var i = 1; i < n; i++) {
            var current = tmp[i];
            tmp[i] = (byte) (current - prev + 128);
            prev = current;
        }

        deflater.reset();
        deflater.setInput(tmp);
        deflater.finish();
        var out = new byte[n];
        var count = 0;
        while (!deflater.finished() && count < n) {
            count += deflater.deflate(out, count, n - count);
        }
        return deflater.finished() && count < n ? Arrays.copyOf(out, count) : raw;
    }
}

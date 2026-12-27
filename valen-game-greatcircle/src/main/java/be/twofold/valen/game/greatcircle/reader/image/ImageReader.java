package be.twofold.valen.game.greatcircle.reader.image;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import be.twofold.valen.core.texture.shader.node.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.greatcircle.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.image.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.lang.invoke.*;
import java.util.*;

public final class ImageReader implements AssetReader.Binary<Texture, GreatCircleAsset> {
    private final boolean readStreams;

    public ImageReader(boolean readStreams) {
        this.readStreams = readStreams;
    }

    @Override
    public boolean canRead(GreatCircleAsset asset) {
        return asset.id().type() == ResourceType.of("image")
            && !asset.id().path().extension().equals("bimage");
    }

    @Override
    public Texture read(BinaryReader reader, GreatCircleAsset asset, LoadingContext context) throws IOException {
        var image = Image.read(reader);
        var header = image.header();
        var streamed = readStreamed(image, context);

        var format = header.format().toImageFormat();
        var cubeMap = header.textureType() == TextureType.TT_CUBIC;

        var builder = Texture.builder()
            .cubeMap(cubeMap)
            .decorator(ShaderNode.scaleAndBias(header.albedoSpecularScale(), header.albedoSpecularBias()));

        for (var i = 0; i < header.totalMipCount(); i++) {
            var info = image.mipInfos().get(i);
            var data = i < streamed.size() ? streamed.get(i) : image.mipData()[i];
            if (data != null) {
                builder.add(info.destZ(), new Surface(format, info.width(), info.height(), info.depth(), data));
            }
        }
        return builder.build();
    }

    @Override
    public Optional<Meta.Node> readMetadata(GreatCircleAsset asset, LoadingContext context) throws IOException {
        try (var reader = BinaryReader.wrap(context.open(asset.location()))) {
            var image = Image.read(reader);
            return Optional.of(Meta.build(MethodHandles.lookup(), image));
        }
    }

    private List<Bytes> readStreamed(Image image, LoadingContext context) throws IOException {
        if (!readStreams) {
            return List.of();
        }
        if (image.header().singleStream()) {
            throw new UnsupportedOperationException("Single stream not supported");
        }
        return readMultiStream(image, context);
    }

    private List<Bytes> readMultiStream(Image image, LoadingContext context) throws IOException {
        var mips = new ArrayList<Bytes>();
        for (var i = 0; i < image.header().numStreamedMips(); i++) {
            var mipInfo = image.mipInfos().get(i);
            var mip = context.open(new GreatCircleStreamLocation(mipInfo.hash(), mipInfo.decompressedSize()));
            mips.add(!mip.isEmpty() ? mip : null);
        }
        return mips;
    }
}

package be.twofold.valen.game.eternal.reader.image;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import be.twofold.valen.core.texture.shader.node.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.eternal.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.image.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.lang.invoke.*;
import java.util.*;

public final class ImageReader implements AssetReader.Binary<Texture, EternalAsset> {
    private final boolean readStreams;

    public ImageReader(boolean readStreams) {
        this.readStreams = readStreams;
    }

    @Override
    public boolean canRead(EternalAsset asset) {
        return asset.id().type() == ResourceType.of("image");
    }

    @Override
    public Texture read(BinaryReader reader, EternalAsset asset, LoadingContext context) throws IOException {
        var image = Image.read(reader);
        var header = image.header();
        var streamed = readStreamed(image, asset.hash(), context);

        var format = header.textureFormat().toImageFormat();
        var cubeMap = header.textureType() == TextureType.TT_CUBIC;
        var faces = cubeMap ? 6 : 1;

        var builder = Texture.builder()
            .cubeMap(cubeMap)
            .decorator(ShaderNode.scaleAndBias(header.albedoSpecularScale(), header.albedoSpecularBias()));

        for (var i = 0; i < header.totalMipCount(); i++) {
            var info = image.mipInfos().get(i);
            var data = i < streamed.size() ? streamed.get(i) : image.mipData()[i];
            if (data != null) {
                builder.add(i % faces, new Surface(format, info.mipPixelWidth(), info.mipPixelHeight(), 1, data));
            }
        }
        return builder.build();
    }

    @Override
    public Optional<Meta.Node> readMetadata(EternalAsset asset, LoadingContext context) throws IOException {
        try (var reader = BinaryReader.wrap(context.open(asset.location()))) {
            var image = Image.read(reader);
            return Optional.of(Meta.build(MethodHandles.lookup(), image));
        }
    }

    private List<Bytes> readStreamed(Image image, long hash, LoadingContext context) throws IOException {
        if (!readStreams) {
            return List.of();
        }
        return image.header().singleStream()
            ? readSingleStream(image, hash, context)
            : readMultiStream(image, hash, context);
    }

    private List<Bytes> readSingleStream(Image image, long hash, LoadingContext context) throws IOException {
        var lastMip = image.mipInfos().getLast();
        var uncompressedSize = lastMip.cumulativeSizeStreamDb() + lastMip.decompressedSize();
        var bytes = context.open(new EternalStreamLocation(hash, uncompressedSize));
        try (var reader = BinaryReader.wrap(bytes)) {
            var mips = new ArrayList<Bytes>();
            for (var i = 0; i < image.header().totalMipCount(); i++) {
                mips.add(reader.readBytes(image.mipInfos().get(i).decompressedSize()));
            }
            return mips;
        }
    }

    private List<Bytes> readMultiStream(Image image, long hash, LoadingContext context) throws IOException {
        var mips = new ArrayList<Bytes>();
        for (var i = 0; i < image.header().numStreamedMips(); i++) {
            var mipInfo = image.mipInfos().get(i);
            var mipHash = hash << 4 | (image.header().mipCount() - mipInfo.mipLevel());
            var mip = context.open(new EternalStreamLocation(mipHash, mipInfo.decompressedSize()));
            mips.add(mip.length() > 0 ? mip : null);
        }
        return mips;
    }
}

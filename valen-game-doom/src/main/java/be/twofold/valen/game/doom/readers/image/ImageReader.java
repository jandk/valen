package be.twofold.valen.game.doom.readers.image;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.texture.*;
import be.twofold.valen.core.texture.shader.node.*;
import be.twofold.valen.game.doom.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.reader.image.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;
import java.util.function.*;

public final class ImageReader implements AssetReader.Binary<Texture, DoomAsset> {
    private static final Set<ResourceType> TYPES = Set.of(
        ResourceType.of("decalatlas"),
        ResourceType.of("image"),
        ResourceType.of("lightatlas"),
        ResourceType.of("transsortatlas")
    );

    @Override
    public boolean canRead(DoomAsset asset) {
        return TYPES.contains(asset.id().type())
            || asset instanceof DoomAsset.Resource resource && resource.isBImage();
    }

    @Override
    public Texture read(BinaryReader reader, DoomAsset asset, LoadingContext context) throws IOException {
        var image = Image.read(reader);
        var header = image.header();

        var format = header.format().toImageFormat();
        var cubeMap = header.textureType() == TextureType.TT_CUBIC;
        int faces = cubeMap ? 6 : 1;

        var builder = Texture.builder()
            .cubeMap(cubeMap)
            .decorator(convertYCoCg(asset.id().name()));

        for (int mip = 0, i = 0; mip < header.numLevels(); mip++) {
            for (var face = 0; face < faces; face++, i++) {
                var imageMip = image.mips().get(i);
                builder.add(face, new Surface(format, imageMip.width(), imageMip.height(), 1, imageMip.data()));
            }
        }

        return builder.build();
    }

    private static UnaryOperator<ShaderNode> convertYCoCg(String name) {
        if (name.startsWith("generated/swf/")) {
            // SWF images: Co A Cg Y
            return node -> {
                var swizzled = ShaderNode.merge(builder -> builder
                    .channel(Channel.ALPHA, node, Channel.RED)
                    .channel(Channel.RED, node, Channel.GREEN)
                    .channel(Channel.BLUE, node, Channel.BLUE)
                    .channel(Channel.GREEN, node, Channel.ALPHA));
                return ShaderNode.yCoCgToRgb(swizzled, 132.0f / 255.0f, false);
            };
        }
        if (name.contains("$ycocgdxt5")) {
            // "YCoCg-DXT5": Co Cg S Y
            return node -> {
                var swizzled = ShaderNode.merge(builder -> builder
                    .channel(Channel.ALPHA, node, Channel.RED)
                    .channel(Channel.RED, node, Channel.GREEN)
                    .channel(Channel.GREEN, node, Channel.BLUE)
                    .channel(Channel.BLUE, node, Channel.ALPHA));
                return ShaderNode.yCoCgToRgb(swizzled, 128.0f / 255.0f, true);
            };
        }
        return UnaryOperator.identity();
    }
}

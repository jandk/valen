package be.twofold.valen.core.texture;

import be.twofold.valen.core.texture.shader.*;
import be.twofold.valen.core.texture.shader.node.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;
import java.util.function.*;

public record Texture(
    List<List<Surface>> layers,
    boolean cubeMap,
    UnaryOperator<ShaderNode> decorator
) {
    public Texture {
        Check.nonEmpty(layers, "layers");
        Check.nonEmpty(layers.getFirst(), "layers[0]");
        Check.nonNull(decorator, "decorator");
        layers = layers.stream().map(List::copyOf).toList();

        var first = layers.getFirst().getFirst();
        var mipCount = layers.getFirst().size();
        for (var layer : layers) {
            Check.argument(layer.size() == mipCount, "All layers need the same mip count");
            for (var mip = 0; mip < mipCount; mip++) {
                checkSurface(layer.get(mip), first.format(),
                    Math.max(1, first.width() >> mip),
                    Math.max(1, first.height() >> mip),
                    Math.max(1, first.depth() >> mip)
                );
            }
        }
        if (cubeMap) {
            Check.argument(layers.size() == 6, "Cube maps need exactly 6 faces");
            Check.argument(first.depth() == 1, "Cube maps can't be volumes");
            Check.argument(first.width() == first.height(), "Cube map faces must be square");
        }
        if (first.depth() > 1) {
            Check.argument(layers.size() == 1, "Volume textures can't be arrays");
        }
    }

    private static void checkSurface(Surface surface, TextureFormat format, int width, int height, int depth) {
        Check.argument(surface.format() == format,
            () -> String.format("Surface format %s does not match texture format %s", surface.format(), format));
        Check.argument(surface.width() == width,
            () -> String.format("Surface width %s does not match expected %s", surface.width(), width));
        Check.argument(surface.height() == height,
            () -> String.format("Surface height %s does not match expected %s", surface.height(), height));
        Check.argument(surface.depth() == depth,
            () -> String.format("Surface depth %s does not match expected %s", surface.depth(), depth));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static Texture of(Surface surface) {
        return of(surface, UnaryOperator.identity());
    }

    public static Texture of(Surface surface, UnaryOperator<ShaderNode> decorator) {
        return builder().decorator(decorator).add(0, surface).build();
    }

    public TextureFormat format() {
        return first().format();
    }

    public int width() {
        return first().width();
    }

    public int height() {
        return first().height();
    }

    public int depth() {
        return first().depth();
    }

    public int layerCount() {
        return layers.size();
    }

    public int mipCount() {
        return layers.getFirst().size();
    }

    public TextureKind kind() {
        if (cubeMap) {
            return TextureKind.CUBE_MAP;
        }
        return depth() > 1 ? TextureKind.TEXTURE_3D : TextureKind.TEXTURE_2D;
    }

    public Surface first() {
        return layers.getFirst().getFirst();
    }

    public Surface surface(int layer, int mip) {
        return layers.get(layer).get(mip);
    }

    public int sliceCount(int mip) {
        return kind() == TextureKind.TEXTURE_3D
            ? surface(0, mip).depth()
            : layerCount();
    }

    public Surface slice(int slice, int mip) {
        Check.index(slice, sliceCount(mip));
        return kind() == TextureKind.TEXTURE_3D
            ? surface(0, mip).slice(slice)
            : surface(slice, mip);
    }

    public Texture convertSlice(int slice, int mip, TextureFormat dstFormat, boolean reconstructZ) {
        return of(slice(slice, mip), decorator).convert(dstFormat, reconstructZ);
    }

    public Texture firstSliceOnly() {
        return of(slice(0, 0), decorator);
    }

    public Texture convert(TextureFormat dstFormat, boolean reconstructZ) {
        var format = format();
        var source = ShaderNode.source();
        var current = decorator.apply(source);
        if (format == dstFormat && (format.isCompressed() || current == source)) {
            return this;
        }

        if (format.channelCount() == 1 && dstFormat.channelCount() >= 3) {
            current = ShaderNode.splat(current, Channel.RED, Channel.GREEN, Channel.BLUE);
        }
        if (reconstructZ &&
            format.channelCount() == 2 &&
            format != TextureFormat.L8A8_UNORM &&
            dstFormat.channelCount() >= 3
        ) {
            current = ShaderNode.reconstructZ(current);
        }

        var shader = Shader.of(current, dstFormat);
        var layers = this.layers.stream()
            .map(mips -> mips.stream()
                .map(surface -> shader.execute(source.bind(surface)))
                .toList())
            .toList();
        return new Texture(layers, cubeMap, UnaryOperator.identity());
    }

    public static final class Builder {
        private final List<List<Surface>> layers = new ArrayList<>();
        private boolean cubeMap;
        private UnaryOperator<ShaderNode> decorator = UnaryOperator.identity();

        private Builder() {
        }

        public Builder add(int layer, Surface surface) {
            while (layers.size() <= layer) {
                layers.add(new ArrayList<>());
            }
            layers.get(layer).add(surface);
            return this;
        }

        public Builder cubeMap(boolean cubeMap) {
            this.cubeMap = cubeMap;
            return this;
        }

        public Builder decorator(UnaryOperator<ShaderNode> decorator) {
            this.decorator = Check.nonNull(decorator, "decorator");
            return this;
        }

        public Texture build() {
            return new Texture(layers, cubeMap, decorator);
        }
    }
}

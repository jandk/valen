package be.twofold.valen.core.geometry;

import be.twofold.valen.core.material.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;
import java.util.function.*;

@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public record Mesh(
    Ints indices,
    int vertexCount,
    Map<Semantic, VertexBuffer<?>> attributes,
    Optional<Skin> skin,
    Optional<String> name,
    Optional<Material> material,
    List<BlendShape> blendShapes
) {
    public Mesh {
        Check.nonNull(indices, "indices");
        Check.nonNegative(vertexCount, "vertexCount");
        Check.argument(attributes.containsKey(Semantic.POSITION), "mesh has no positions");
        attributes.forEach((semantic, buffer) -> Check.argument(
            buffer.vertexCount() == vertexCount,
            "attribute " + semantic + " has wrong vertex count"));
        attributes = Collections.unmodifiableMap(new LinkedHashMap<>(attributes));
        skin.ifPresent(s -> Check.argument(s.vertexCount() == vertexCount, "skin has wrong vertex count"));
        blendShapes = List.copyOf(blendShapes);
    }

    public static Builder builder(Ints indices, int vertexCount) {
        return new Builder(indices, vertexCount);
    }

    public Builder toBuilder() {
        return new Builder(indices, vertexCount)
            .attributes(attributes)
            .skin(skin.orElse(null))
            .name(name.orElse(null))
            .material(material.orElse(null))
            .blendShapes(blendShapes);
    }

    public int faceCount() {
        return indices.length() / 3;
    }

    public Floats positions() {
        return attribute(Semantic.POSITION, Floats.class).orElseThrow();
    }

    public Optional<Floats> normals() {
        return attribute(Semantic.NORMAL, Floats.class);
    }

    public Optional<Floats> tangents() {
        return attribute(Semantic.TANGENT, Floats.class);
    }

    public List<Floats> texCoords() {
        return attributes.entrySet().stream()
            .filter(e -> e.getKey() instanceof Semantic.TexCoord)
            .sorted(Comparator.comparingInt(e -> ((Semantic.TexCoord) e.getKey()).set()))
            .map(e -> (Floats) e.getValue().data())
            .toList();
    }

    public List<Bytes> colors() {
        return attributes.entrySet().stream()
            .filter(e -> e.getKey() instanceof Semantic.Color)
            .sorted(Comparator.comparingInt(e -> ((Semantic.Color) e.getKey()).set()))
            .map(e -> (Bytes) e.getValue().data())
            .toList();
    }

    public Map<String, VertexBuffer<?>> custom() {
        var result = new LinkedHashMap<String, VertexBuffer<?>>();
        attributes.forEach((semantic, buffer) -> {
            if (semantic instanceof Semantic.Custom custom) {
                result.put(custom.name(), buffer);
            }
        });
        return Collections.unmodifiableMap(result);
    }

    public Mesh mapJoints(IntUnaryOperator mapper) {
        return withSkin(skin.map(s -> s.mapJoints(mapper)));
    }

    public Mesh withSkin(Optional<Skin> skin) {
        return new Mesh(indices, vertexCount, attributes, skin, name, material, blendShapes);
    }

    private <T extends Slice> Optional<T> attribute(Semantic semantic, Class<T> type) {
        VertexBuffer<?> buffer = attributes.get(semantic);
        return buffer == null ? Optional.empty() : Optional.of(type.cast(buffer.data()));
    }

    public static final class Builder {
        private final Ints indices;
        private final int vertexCount;
        private final Map<Semantic, VertexBuffer<?>> attributes = new LinkedHashMap<>();
        private int texCoordCount = 0;
        private int colorCount = 0;
        private Optional<Skin> skin = Optional.empty();
        private Optional<String> name = Optional.empty();
        private Optional<Material> material = Optional.empty();
        private List<BlendShape> blendShapes = List.of();

        private Builder(Ints indices, int vertexCount) {
            this.indices = Check.nonNull(indices, "indices");
            this.vertexCount = Check.nonNegative(vertexCount, "vertexCount");
        }

        public Builder attribute(Semantic semantic, VertexBuffer<?> buffer) {
            attributes.put(semantic, buffer);
            return this;
        }

        public Builder remove(Semantic semantic) {
            attributes.remove(semantic);
            return this;
        }

        public Builder position(Floats positions) {
            return attribute(Semantic.POSITION, buffer(positions, VertexFormat.FLOAT3));
        }

        public Builder normal(Floats normals) {
            return attribute(Semantic.NORMAL, buffer(normals, VertexFormat.FLOAT3));
        }

        public Builder tangent(Floats tangents) {
            return attribute(Semantic.TANGENT, buffer(tangents, VertexFormat.FLOAT4));
        }

        public Builder addTexCoord(Floats texCoord) {
            return attribute(new Semantic.TexCoord(texCoordCount++), buffer(texCoord, VertexFormat.FLOAT2));
        }

        public Builder addColor(Bytes color) {
            return attribute(new Semantic.Color(colorCount++), buffer(color, VertexFormat.UNORM8X4));
        }

        public Builder custom(String name, VertexBuffer<?> buffer) {
            return attribute(new Semantic.Custom(name), buffer);
        }

        public Builder skin(Skin skin) {
            this.skin = Optional.ofNullable(skin);
            return this;
        }

        public Builder name(String name) {
            this.name = Optional.ofNullable(name);
            return this;
        }

        public Builder material(Material material) {
            this.material = Optional.ofNullable(material);
            return this;
        }

        public Builder blendShapes(List<BlendShape> blendShapes) {
            this.blendShapes = List.copyOf(blendShapes);
            return this;
        }

        public Mesh build() {
            return new Mesh(indices, vertexCount, attributes, skin, name, material, blendShapes);
        }

        private Builder attributes(Map<Semantic, VertexBuffer<?>> attributes) {
            this.attributes.putAll(attributes);
            this.texCoordCount = (int) attributes.keySet().stream().filter(s -> s instanceof Semantic.TexCoord).count();
            this.colorCount = (int) attributes.keySet().stream().filter(s -> s instanceof Semantic.Color).count();
            return this;
        }

        private static <T extends Slice> VertexBuffer<T> buffer(Slice data, VertexFormat<T> format) {
            @SuppressWarnings("unchecked")
            T typed = (T) data;
            return new VertexBuffer<>(typed, format);
        }
    }
}

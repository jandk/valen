package be.twofold.valen.core.geometry.read;

import be.twofold.valen.core.geometry.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;

/**
 * Read-time version of Mesh.
 * <p>
 * Contains Accessors to know how to read the different VertexBuffers.
 */
public record MeshFormat(
    int indexCount,
    int vertexCount,
    Accessor<Ints.Mutable> indices,
    Map<Semantic, Accessor<?>> accessors
) {
    public MeshFormat {
        Check.nonNegative(indexCount, "indexCount");
        Check.nonNegative(vertexCount, "vertexCount");
        Check.nonNull(indices, "indices");
        accessors = Collections.unmodifiableMap(new LinkedHashMap<>(accessors));
    }

    public static Builder builder(int indexCount, int vertexCount) {
        return new Builder(indexCount, vertexCount);
    }

    public static final class Builder {
        private final int indexCount;
        private final int vertexCount;
        private Accessor<Ints.Mutable> indices;
        private final Map<Semantic, Accessor<?>> accessors = new LinkedHashMap<>();

        private Builder(int indexCount, int vertexCount) {
            this.indexCount = Check.nonNegative(indexCount, "indexCount");
            this.vertexCount = Check.nonNegative(vertexCount, "vertexCount");
        }

        public Builder indices(int offset, int stride, AttributeReader<Ints.Mutable> reader) {
            this.indices = new Accessor<>(offset, stride, reader, new VertexFormat<>(ComponentType.UNSIGNED_INT, 1, false));
            return this;
        }

        public Builder positions(int offset, int stride, AttributeReader<Floats.Mutable> reader) {
            return accessor(Semantic.POSITION, offset, stride, reader, VertexFormat.FLOAT3);
        }

        public Builder normals(int offset, int stride, AttributeReader<Floats.Mutable> reader) {
            return accessor(Semantic.NORMAL, offset, stride, reader, VertexFormat.FLOAT3);
        }

        public Builder tangents(int offset, int stride, AttributeReader<Floats.Mutable> reader) {
            return accessor(Semantic.TANGENT, offset, stride, reader, VertexFormat.FLOAT4);
        }

        public Builder texCoords(int set, int offset, int stride, AttributeReader<Floats.Mutable> reader) {
            return accessor(new Semantic.TexCoord(set), offset, stride, reader, VertexFormat.FLOAT2);
        }

        public Builder colors(int set, int offset, int stride, AttributeReader<Bytes.Mutable> reader) {
            return accessor(new Semantic.Color(set), offset, stride, reader, VertexFormat.UNORM8X4);
        }

        public <T extends Slice> Builder custom(String name, int offset, int stride, int components, AttributeReader<T> reader, ComponentType<T> componentType) {
            return accessor(new Semantic.Custom(name), offset, stride, reader, new VertexFormat<>(componentType, components, false));
        }

        public MeshFormat build() {
            return new MeshFormat(indexCount, vertexCount, indices, accessors);
        }

        private <T extends Slice> Builder accessor(Semantic semantic, int offset, int stride, AttributeReader<T> reader, VertexFormat<T> format) {
            accessors.put(semantic, new Accessor<>(offset, stride, reader, format));
            return this;
        }
    }
}

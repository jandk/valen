package be.twofold.valen.game.idtech.geometry;

import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.geometry.read.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.util.*;
import java.util.stream.*;

public final class GeometryReader {
    private GeometryReader() {
    }

    public static Mesh readEmbeddedMesh(BinaryReader reader, LodInfo surface) throws IOException {
        var masks = GeometryVertexMask.FixedOrder.stream()
            .filter(mask -> (surface.vertexMask() & mask.mask()) == mask.mask())
            .toList();

        var stride = masks.stream()
            .mapToInt(GeometryVertexMask::size)
            .sum();

        var offset = 0;
        var texCoordSets = GeometryVertexMask.texCoordSets(masks);
        var builder = MeshFormat.builder(surface.numIndices(), surface.numVertices());
        for (var mask : masks) {
            buildAccessors(offset, stride, mask, surface, SkinningMode.None, texCoordSets, builder);
            offset += mask.size();
        }

        var indexOffset = stride * surface.numVertices();
        builder.indices(indexOffset, Short.BYTES, AttributeReader.readShortAsInts());

        // Accessor offsets are absolute, and embedded geometry starts wherever the header left
        // off, so hand the reader a slice that begins at the vertex data.
        var length = indexOffset + surface.numIndices() * Short.BYTES;
        return new MeshReader(true)
            .readMesh(reader.readSlice(length), builder.build());
    }

    public static List<Mesh> readStreamedMeshes7(BinaryReader reader, List<LodInfo> surfaces, List<? extends GeoMemoryLayout> layouts, boolean animated) {
        var cursors = layouts.stream().collect(Collectors.toUnmodifiableMap(
            GeoMemoryLayout::combinedVertexMask, LayoutCursor::new));
        var skinningMode = animated ? SkinningMode.Fixed4 : SkinningMode.None;

        var meshes = new ArrayList<Mesh>();
        for (var surface : surfaces) {
            var cursor = cursors.get(surface.vertexMask());
            Check.state(cursor != null, () -> "No memory layout for vertex mask " + Integer.toHexString(surface.vertexMask()));

            var builder = MeshFormat.builder(surface.numIndices(), surface.numVertices());
            for (var v = 0; v < cursor.masks.size(); v++) {
                var mask = cursor.masks.get(v);
                buildAccessors(cursor.vertexOffsets[v], mask.size(), mask, surface, skinningMode, cursor.texCoordSets, builder);
                cursor.vertexOffsets[v] += surface.numVertices() * mask.size();
            }
            builder.indices(cursor.indexOffset, Short.BYTES, AttributeReader.readShortAsInts());
            cursor.indexOffset += surface.numIndices() * Short.BYTES;

            meshes.add(new MeshReader(true)
                .readMesh(reader, builder.build()));
        }
        return meshes;
    }

    public static List<Mesh> readStreamedMeshes8(BinaryReader reader, List<LodInfo> surfaces, boolean animated) {
        var meshes = new ArrayList<Mesh>();
        var surfaceStart = 0;
        for (var surface : surfaces) {
            var masks = GeometryVertexMask.fromMultiple(surface.vertexMask());
            var skinningMode = mapSkinningMode(masks, animated);
            var texCoordSets = GeometryVertexMask.texCoordSets(masks);
            var builder = MeshFormat.builder(surface.numIndices(), surface.numVertices());

            var offset = 0;
            for (var mask : masks) {
                var size = mask.size();
                offset = alignUp(offset, size);
                buildAccessors(surfaceStart + offset, size, mask, surface, skinningMode, texCoordSets, builder);
                offset += surface.numVertices() * size;
            }

            offset = alignUp(offset, Short.BYTES);
            builder.indices(surfaceStart + offset, Short.BYTES, AttributeReader.readShortAsInts());
            offset += surface.numIndices() * Short.BYTES;
            surfaceStart = alignUp(surfaceStart + offset, 8);

            meshes.add(new MeshReader(true)
                .readMesh(reader, builder.build()));
        }

        return meshes;
    }

    private static int alignUp(int value, int alignment) {
        if (alignment == 0) {
            return value;
        }
        var remainder = value % alignment;
        return remainder == 0 ? value : value + alignment - remainder;
    }

    private static SkinningMode mapSkinningMode(List<GeometryVertexMask> masks, boolean animated) {
        if (!animated) {
            return SkinningMode.None;
        } else if (masks.contains(GeometryVertexMask.SKINNING_1)) {
            return SkinningMode.Skinning1;
        } else if (masks.contains(GeometryVertexMask.SKINNING_4)) {
            return SkinningMode.Skinning4;
        } else if (masks.contains(GeometryVertexMask.SKINNING_6)) {
            return SkinningMode.Skinning6;
        } else if (masks.contains(GeometryVertexMask.SKINNING_8)) {
            return SkinningMode.Skinning8;
        } else {
            return SkinningMode.Fixed4;
        }
    }

    private static void buildAccessors(int offset, int stride, GeometryVertexMask mask, LodInfo surface, SkinningMode skinningMode, Map<GeometryVertexMask, Integer> texCoordSets, MeshFormat.Builder builder) {
        switch (mask) {
            case POSITION_SHORT ->
                builder.positions(offset, stride, IdTechGeoReader.readPackedPosition(surface.vertexScale(), surface.vertexOffset()));
            case POSITION ->
                builder.positions(offset, stride, AttributeReader.readVector3(surface.vertexScale(), surface.vertexOffset()));
            case NORMAL_TANGENT -> {
                builder
                    .normals(offset, stride, IdTechGeoReader.readPackedNormal())
                    .tangents(offset, stride, IdTechGeoReader.readPackedTangent());
                switch (skinningMode) {
                    case None -> {
                    }
                    case Skinning1 -> builder.joints(offset, stride, 1, IdTechGeoReader.readBone1());
                    case Fixed4 -> builder.weights(offset, stride, 4, IdTechGeoReader.readWeights(4));
                    case Skinning4, Skinning6, Skinning8 -> {
                        var influence = surface.maxInfluence();
                        if (packedWeightCount(influence) != 0) {
                            builder.weights(offset, stride, 4, IdTechGeoReader.readWeights(influence));
                        }
                    }
                }
            }
            case MATERIAL_UV, MATERIAL_UV1, MATERIAL_UV2 ->
                builder.texCoords(texCoordSets.get(mask), offset, stride, AttributeReader.readVector2(surface.uvScale(), surface.uvOffset()));
            case LIGHTMAP_UV -> {
                if (skinningMode == SkinningMode.None) {
                    builder.texCoords(texCoordSets.get(mask), offset, stride, AttributeReader.readVector2(surface.uvScale(), surface.uvOffset()));
                }
            }
            case MATERIAL_UV_SHORT, MATERIAL_UV1_SHORT, LIGHTMAP_UV_SHORT, MATERIAL_UV2_SHORT ->
                builder.texCoords(texCoordSets.get(mask), offset, stride, IdTechGeoReader.readPackedUV(surface.uvScale(), surface.uvOffset()));
            case COLOR -> {
                if (skinningMode == SkinningMode.Fixed4) {
                    // Fixed4 skinning stores the joint indices in the color stream
                    builder.joints(offset, stride, 4, AttributeReader.copyBytesAsShorts(4));
                } else {
                    builder.colors(0, offset, stride, AttributeReader.copyBytes(4));
                }
            }
            case MATERIALS -> {
            }
            case SKINNING_1 -> {
                if (skinningMode != SkinningMode.None) {
                    builder.weights(offset, stride, 1, (_, dst, index) -> dst.set(index, 1.0f));
                }
            }
            case SKINNING_4, SKINNING_6, SKINNING_8 -> {
                var influence = surface.maxInfluence();
                var extra = extraWeightCount(influence);
                builder.joints(offset, stride, influence, AttributeReader.copyBytesAsShorts(influence));
                if (extra != 0) {
                    builder.custom("W", offset + influence, stride, extra,
                        AttributeReader.copyBytesAsFloats(extra), ComponentType.FLOAT, ElementType.SCALAR);
                }
            }
        }
    }

    public static int packedWeightCount(int influence) {
        return influence >= 4 && influence % 2 == 0 ? 3 : 0;
    }

    public static int extraWeightCount(int influence) {
        var trailing = influence <= 2 ? 0 : (influence % 2 == 0 ? 3 : 1);
        return Math.max(0, influence - 1 - trailing);
    }

    private static final class LayoutCursor {
        private final List<GeometryVertexMask> masks;
        private final Map<GeometryVertexMask, Integer> texCoordSets;
        private final int[] vertexOffsets;
        private int indexOffset;

        private LayoutCursor(GeoMemoryLayout layout) {
            this.masks = IntStream.range(0, layout.numVertexStreams())
                .mapToObj(v -> GeometryVertexMask.from(layout.vertexMasks().get(v)))
                .toList();
            this.texCoordSets = GeometryVertexMask.texCoordSets(masks);
            this.vertexOffsets = layout.vertexOffsets().stream()
                .limit(layout.numVertexStreams())
                .toArray();
            this.indexOffset = layout.indexOffset();
        }
    }
}

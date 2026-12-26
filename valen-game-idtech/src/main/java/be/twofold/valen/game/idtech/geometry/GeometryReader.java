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
        var streams = new LinkedHashMap<GeometryVertexMask, VertexStream>();
        for (var mask : masks) {
            streams.put(mask, new VertexStream(offset, stride));
            offset += mask.size();
        }

        var indexOffset = stride * surface.numVertices();
        var length = indexOffset + surface.numIndices() * Short.BYTES;
        return readMesh(reader.readSlice(length), surface, SkinningMode.None, streams, indexOffset);
    }

    public static List<Mesh> readStreamedMeshes7(BinaryReader reader, List<LodInfo> surfaces, List<? extends GeoMemoryLayout> layouts, boolean animated) {
        var cursors = layouts.stream().collect(Collectors.toUnmodifiableMap(
            GeoMemoryLayout::combinedVertexMask, LayoutCursor::new));
        var skinningMode = animated ? SkinningMode.Fixed4 : SkinningMode.None;

        var meshes = new ArrayList<Mesh>();
        for (var surface : surfaces) {
            var cursor = cursors.get(surface.vertexMask());
            Check.state(cursor != null, () -> "No memory layout for vertex mask " + Integer.toHexString(surface.vertexMask()));

            var streams = new LinkedHashMap<GeometryVertexMask, VertexStream>();
            for (int v = 0; v < cursor.masks.size(); v++) {
                var mask = cursor.masks.get(v);
                streams.put(mask, new VertexStream(cursor.vertexOffsets[v], mask.size()));
                cursor.vertexOffsets[v] += surface.numVertices() * mask.size();
            }

            meshes.add(readMesh(reader, surface, skinningMode, streams, cursor.indexOffset));
            cursor.indexOffset += surface.numIndices() * Short.BYTES;
        }
        return meshes;
    }

    public static List<Mesh> readStreamedMeshes8(BinaryReader reader, List<LodInfo> surfaces, boolean animated) {
        var meshes = new ArrayList<Mesh>();
        var surfaceStart = 0;
        for (var surface : surfaces) {
            var masks = GeometryVertexMask.fromMultiple(surface.vertexMask());
            var skinningMode = mapSkinningMode(masks, animated);

            var offset = 0;
            var streams = new LinkedHashMap<GeometryVertexMask, VertexStream>();
            for (var mask : masks) {
                offset = alignUp(offset, mask.size());
                streams.put(mask, new VertexStream(surfaceStart + offset, mask.size()));
                offset += surface.numVertices() * mask.size();
            }

            offset = alignUp(offset, Short.BYTES);
            meshes.add(readMesh(reader, surface, skinningMode, streams, surfaceStart + offset));
            offset += surface.numIndices() * Short.BYTES;
            surfaceStart = alignUp(surfaceStart + offset, 8);
        }

        return meshes;
    }

    private static Mesh readMesh(
        BinaryReader reader, LodInfo surface, SkinningMode skinningMode,
        Map<GeometryVertexMask, VertexStream> streams, int indexOffset
    ) {
        var texCoordSets = GeometryVertexMask.texCoordSets(streams.keySet());
        var builder = MeshFormat.builder(surface.numIndices(), surface.numVertices());
        streams.forEach((mask, stream) ->
            buildAccessors(stream.offset(), stream.stride(), mask, surface, skinningMode, texCoordSets, builder));
        builder.indices(indexOffset, Short.BYTES, AttributeReader.readShortAsInts());

        var influence = surface.maxInfluence();
        var normalTangent = streams.get(GeometryVertexMask.NORMAL_TANGENT);
        switch (skinningMode) {
            case None -> {
            }
            case Fixed4 -> {
                // TODO: Great Circle deform models with 7 influences
                if (influence == 4) {
                    SkinReader.describe(builder, influence, normalTangent, streams.get(GeometryVertexMask.COLOR));
                }
            }
            case Skinning1 -> SkinReader.describeRigid(builder, normalTangent);
            case Skinning4 ->
                SkinReader.describe(builder, influence, normalTangent, streams.get(GeometryVertexMask.SKINNING_4));
            case Skinning6 ->
                SkinReader.describe(builder, influence, normalTangent, streams.get(GeometryVertexMask.SKINNING_6));
            case Skinning8 ->
                SkinReader.describe(builder, influence, normalTangent, streams.get(GeometryVertexMask.SKINNING_8));
        }

        var mesh = new MeshReader(true).readMesh(reader, builder.build());
        return SkinReader.combine(mesh);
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
            case NORMAL_TANGENT -> builder
                .normals(offset, stride, IdTechGeoReader.readPackedNormal())
                .tangents(offset, stride, IdTechGeoReader.readPackedTangent());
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
                if (skinningMode != SkinningMode.Fixed4) {
                    builder.colors(0, offset, stride, AttributeReader.copyBytes(4));
                }
            }
        }
    }

    private static final class LayoutCursor {
        private final List<GeometryVertexMask> masks;
        private final int[] vertexOffsets;
        private int indexOffset;

        private LayoutCursor(GeoMemoryLayout layout) {
            this.masks = IntStream.range(0, layout.numVertexStreams())
                .mapToObj(v -> GeometryVertexMask.from(layout.vertexMasks().get(v)))
                .toList();
            this.vertexOffsets = layout.vertexOffsets().stream()
                .limit(layout.numVertexStreams())
                .toArray();
            this.indexOffset = layout.indexOffset();
        }
    }
}

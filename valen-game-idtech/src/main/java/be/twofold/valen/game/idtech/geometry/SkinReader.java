package be.twofold.valen.game.idtech.geometry;

import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.geometry.read.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;

/**
 * Reads a skin as separate parts, because idTech spreads it over multiple vertex streams.
 * <p>
 * The parts are read as custom attributes, and {@link #combine(Mesh)} turns them into a {@link Skin}.
 */
public final class SkinReader {
    private static final String JOINTS = "joints";
    private static final String EXTRA_WEIGHTS = "extraWeights";
    private static final String PACKED_WEIGHTS = "packedWeights";

    private SkinReader() {
    }

    public static void describe(MeshFormat.Builder builder, int influence, VertexStream normalTangent, VertexStream skinning) {
        builder.custom(JOINTS, skinning.offset(), skinning.stride(), influence,
            AttributeReader.copyBytesAsShorts(influence), ComponentType.UNSIGNED_SHORT, ElementType.SCALAR);

        var extra = extraWeightCount(influence);
        if (extra != 0) {
            builder.custom(EXTRA_WEIGHTS, skinning.offset() + influence, skinning.stride(), extra,
                AttributeReader.copyBytesAsFloats(extra), ComponentType.FLOAT, ElementType.SCALAR);
        }

        var packed = packedWeightCount(influence);
        if (packed != 0) {
            builder.custom(PACKED_WEIGHTS, normalTangent.offset(), normalTangent.stride(), packed,
                IdTechGeoReader.readWeights(influence), ComponentType.FLOAT, ElementType.SCALAR);
        }
    }

    public static void describeRigid(MeshFormat.Builder builder, VertexStream normalTangent) {
        builder.custom(JOINTS, normalTangent.offset(), normalTangent.stride(), 1,
            IdTechGeoReader.readBone1(), ComponentType.UNSIGNED_SHORT, ElementType.SCALAR);
    }

    public static Mesh combine(Mesh mesh) {
        var parts = mesh.custom();
        var joints = parts.get(JOINTS);
        if (joints == null) {
            return mesh;
        }

        var influence = joints.count();
        var weights = Floats.allocate(mesh.vertexCount() * influence);
        for (int v = 0; v < mesh.vertexCount(); v++) {
            weights.set(v * influence, 1.0f);
        }

        // The first weight isn't stored, it's what the others leave over
        var builder = mesh.toBuilder().remove(new Semantic.Custom(JOINTS));
        var start = 1;
        for (var name : List.of(EXTRA_WEIGHTS, PACKED_WEIGHTS)) {
            var part = parts.get(name);
            if (part == null) {
                continue;
            }

            var stored = (Floats) part.array();
            for (int v = 0; v < mesh.vertexCount(); v++) {
                var first = v * influence;
                for (int i = 0; i < part.count(); i++) {
                    var weight = stored.get(v * part.count() + i);
                    weights.set(first + start + i, weight);
                    weights.set(first, weights.get(first) - weight);
                }
            }
            start += part.count();
            builder.remove(new Semantic.Custom(name));
        }
        return builder.skin(new Skin(influence, (Shorts) joints.array(), weights)).build();
    }

    // Odd influences keep their last weight in normal.w, but it's always 0
    private static int extraWeightCount(int influence) {
        var trailing = influence <= 2 ? 0 : (influence % 2 == 0 ? 3 : 1);
        return Math.max(0, influence - 1 - trailing);
    }

    private static int packedWeightCount(int influence) {
        return influence >= 4 && influence % 2 == 0 ? 3 : 0;
    }
}

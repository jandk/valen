package be.twofold.valen.export.gltf;

import be.twofold.valen.core.geometry.*;
import com.google.gson.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.*;
import wtf.reversed.toolbox.collect.*;

import java.nio.charset.*;
import java.nio.file.*;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class BlendShapeExportTest {

    @Test
    void accessorBoundsAreFinite(@TempDir Path dir) throws Exception {
        var gltf = exportTriangleWithBlendShape(dir);

        for (var accessor : gltf.getAsJsonArray("accessors")) {
            assertFinite(accessor.getAsJsonObject(), "min");
            assertFinite(accessor.getAsJsonObject(), "max");
        }
    }

    @Test
    void morphTargetAccessorSpansTheVertices(@TempDir Path dir) throws Exception {
        var gltf = exportTriangleWithBlendShape(dir);

        var targets = gltf.getAsJsonArray("meshes").get(0).getAsJsonObject()
            .getAsJsonArray("primitives").get(0).getAsJsonObject()
            .getAsJsonArray("targets");
        assertThat(targets).as("a morph target is written").hasSize(1);

        var index = targets.get(0).getAsJsonObject().get("POSITION").getAsInt();
        var accessor = gltf.getAsJsonArray("accessors").get(index).getAsJsonObject();

        assertThat(accessor.has("sparse")).as("morph targets are written sparsely").isTrue();
        assertThat(accessor.get("count").getAsInt())
            .as("morph target accessor spans the vertices, not the faces")
            .isEqualTo(3);
        assertThat(accessor.getAsJsonObject("sparse").get("count").getAsInt())
            .as("one displaced vertex")
            .isEqualTo(1);
    }

    @Test
    void morphTargetBoundsIncludeVerticesThatDoNotMove(@TempDir Path dir) throws Exception {
        var accessor = morphTargetAccessor(exportTriangle(dir,
            new float[]{0.5f, -0.25f, 0.125f},
            new short[]{2}));

        assertBounds(accessor, "min", 0.0f, -0.25f, 0.0f);
        assertBounds(accessor, "max", 0.5f, 0.0f, 0.125f);
    }

    @Test
    void morphTargetBoundsAreExactWhenEveryVertexMoves(@TempDir Path dir) throws Exception {
        var accessor = morphTargetAccessor(exportTriangle(dir,
            new float[]{1, -1, 5, 2, -2, 6, 3, -3, 7},
            new short[]{0, 1, 2}));

        assertBounds(accessor, "min", 1.0f, -3.0f, 5.0f);
        assertBounds(accessor, "max", 3.0f, -1.0f, 7.0f);
    }

    private static JsonObject morphTargetAccessor(JsonObject gltf) {
        var index = gltf.getAsJsonArray("meshes").get(0).getAsJsonObject()
            .getAsJsonArray("primitives").get(0).getAsJsonObject()
            .getAsJsonArray("targets").get(0).getAsJsonObject()
            .get("POSITION").getAsInt();
        return gltf.getAsJsonArray("accessors").get(index).getAsJsonObject();
    }

    private static void assertBounds(JsonObject accessor, String name, float x, float y, float z) {
        var bounds = accessor.getAsJsonArray(name);
        assertThat(new float[]{bounds.get(0).getAsFloat(), bounds.get(1).getAsFloat(), bounds.get(2).getAsFloat()})
            .as(name)
            .containsExactly(x, y, z);
    }

    /**
     * Gson parses leniently, so {@code Infinity} and {@code NaN} arrive as non finite doubles.
     */
    private static void assertFinite(JsonObject accessor, String name) {
        var bounds = accessor.getAsJsonArray(name);
        if (bounds == null) {
            return;
        }
        for (var bound : bounds) {
            assertThat(bound.getAsDouble())
                .as("accessor %s must be finite", name)
                .isFinite();
        }
    }

    private static JsonObject exportTriangleWithBlendShape(Path dir) throws Exception {
        return exportTriangle(dir, new float[]{0.5f, 0.25f, 0.125f}, new short[]{2});
    }

    private static JsonObject exportTriangle(Path dir, float[] shapeValues, short[] shapeIndices) throws Exception {
        var model = new Model(List.of(triangleWithBlendShape(shapeValues, shapeIndices)), Optional.empty(),
            Optional.of("test"), Optional.empty(), Axis.Z);

        var path = dir.resolve("test.gltf");
        var exporter = new GltfModelExporter.Split();
        exporter.export(model, path);

        return JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static Mesh triangleWithBlendShape(float[] shapeValues, short[] shapeIndices) {
        var indices = Ints.Mutable.allocate(3);
        indices.set(0, 0);
        indices.set(1, 1);
        indices.set(2, 2);

        var positions = Floats.Mutable.allocate(9);
        positions.copyFrom(new float[]{0, 0, 0, 1, 0, 0, 0, 1, 0});

        return Mesh.builder(indices, 3)
            .position(positions)
            .blendShapes(List.of(new BlendShape("shape", Floats.copyOf(shapeValues), Shorts.copyOf(shapeIndices))))
            .build();
    }
}

package be.twofold.valen.ui.component.modelviewer;

import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.geometry.Mesh;
import be.twofold.valen.ui.common.*;
import be.twofold.valen.ui.component.*;
import javafx.collections.*;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.paint.*;
import javafx.scene.shape.*;
import javafx.scene.shape.VertexFormat;
import javafx.scene.transform.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;
import java.util.stream.*;

public final class ModelViewImpl extends AbstractView<View.Listener> implements ModelView {
    private final VBox view = new VBox();
    private final Group root = new Group();
    private final Label statusLabel = new Label();
    private final CameraSystem cameraSystem;

    public ModelViewImpl() {
        var subScene = new SubScene(root, 400, 400, true, SceneAntialiasing.BALANCED);
        subScene.setFill(new Color(0.2, 0.2, 0.2, 1.0));
        this.cameraSystem = new CameraSystem(subScene);
        root.getChildren().add(cameraSystem.camera());

        var separatorPane = new Pane();
        HBox.setHgrow(separatorPane, Priority.ALWAYS);

        var toolBar = new ToolBar();
        toolBar.getItems().add(separatorPane);
        toolBar.getItems().add(statusLabel);

        var subScenePane = new SubScenePane(subScene);
        VBox.setVgrow(subScenePane, Priority.ALWAYS);
        view.getChildren().add(toolBar);
        view.getChildren().add(subScenePane);
    }

    @Override
    public Parent getFXNode() {
        return view;
    }

    @Override
    public void setMeshes(ModelPayload payload) {
        root.getChildren().subList(1, root.getChildren().size()).clear();
        if (payload.meshes().isEmpty()) {
            return;
        }

        var meshViews = payload.meshes().stream()
            .map(this::toMeshView)
            .toList();

        center(meshViews, payload.upAxis());
        cameraSystem.reset();

        var numVertices = meshViews.stream().mapToInt(mv -> ((TriangleMesh) mv.getMesh()).getPoints().size()).sum() / 3;
        var numFaces = meshViews.stream().mapToInt(mv -> ((TriangleMesh) mv.getMesh()).getFaces().size()).sum() / 9;
        statusLabel.setText("Meshes: " + meshViews.size() + ", Vertices: " + numVertices + ", Faces: " + numFaces);

        root.getChildren().addAll(meshViews);
    }

    private MeshView toMeshView(ModelPayload.MeshMaterial meshMaterial) {
        var meshView = new MeshView(buildMesh(meshMaterial.mesh()));
        meshMaterial.diffuse()
            .map(this::buildMaterial)
            .ifPresent(meshView::setMaterial);
        meshView.setCullFace(CullFace.NONE);
        return meshView;
    }

    private TriangleMesh buildMesh(Mesh mesh) {
        var result = new TriangleMesh(VertexFormat.POINT_NORMAL_TEXCOORD);
        copyIndices(mesh.indices(), result.getFaces());
        copyPoints(mesh.positions(), result.getPoints());
        copy(mesh.normals().orElseThrow(), result.getNormals());
        copy(mesh.texCoords().getFirst(), result.getTexCoords());
        return result;
    }

    private Material buildMaterial(DecodedImage diffuse) {
        var material = new PhongMaterial();
        material.setDiffuseMap(toWritableImage(diffuse));
        return material;
    }

    private WritableImage toWritableImage(DecodedImage image) {
        var result = new WritableImage(image.width(), image.height());
        result.getPixelWriter().setPixels(
            0, 0, image.width(), image.height(),
            PixelFormat.getByteBgraPreInstance(),
            image.pixels().asBuffer(), image.width() * 4
        );
        return result;
    }

    private void copy(Floats floats, ObservableFloatArray floatArray) {
        floatArray.setAll(floats.toArray());
    }

    private void copyPoints(Floats floats, ObservableFloatArray floatArray) {
        var array = floats.toArray();
        for (var i = 0; i < array.length; i++) {
            array[i] *= 100;
        }
        floatArray.setAll(array);
    }

    private void copyIndices(Ints buffer, ObservableFaceArray faces) {
        var capacity = buffer.length();
        var indices = new int[capacity * 3];
        for (int i = 0, o = 0; i < capacity; i++) {
            var index = buffer.get(i);
            indices[o++] = index;
            indices[o++] = index;
            indices[o++] = index;
        }
        faces.addAll(indices);
    }

    private void center(List<MeshView> meshViews, Axis upAxis) {
        var bounds = meshViews.stream()
            .map(MeshView::getBoundsInLocal)
            .reduce(this::combine)
            .orElseThrow();

        double max = DoubleStream
            .of(bounds.getWidth(), bounds.getHeight(), bounds.getDepth())
            .max().getAsDouble();

        // TODO: Figure out if we can make this a bit less arbitrary
        double scale = 100.0 / max;

        var rotation = switch (upAxis) {
            case X -> throw new UnsupportedOperationException();
            case Y -> new Rotate(180, Rotate.X_AXIS);
            case Z -> new Rotate(+90, Rotate.X_AXIS);
        };

        for (MeshView meshView : meshViews) {
            meshView.getTransforms().addAll(
                new Scale(scale, scale, scale),
                rotation,
                new Translate(
                    -((bounds.getWidth() / 2) + bounds.getMinX()),
                    -((bounds.getHeight() / 2) + bounds.getMinY()),
                    -((bounds.getDepth() / 2) + bounds.getMinZ())
                )
            );
        }
    }

    private Bounds combine(Bounds first, Bounds second) {
        var minX = Math.min(first.getMinX(), second.getMinX());
        var minY = Math.min(first.getMinY(), second.getMinY());
        var minZ = Math.min(first.getMinZ(), second.getMinZ());
        var maxX = Math.max(first.getMaxX(), second.getMaxX());
        var maxY = Math.max(first.getMaxY(), second.getMaxY());
        var maxZ = Math.max(first.getMaxZ(), second.getMaxZ());
        return new BoundingBox(minX, minY, minZ, maxX - minX, maxY - minY, maxZ - minZ);
    }

}

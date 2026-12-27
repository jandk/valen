package be.twofold.valen.game.greatcircle.reader.md6mesh;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.greatcircle.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.geometry.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.lang.invoke.*;
import java.util.*;

public final class Md6MeshReader implements AssetReader.Binary<Model, GreatCircleAsset> {
    private final boolean readMaterials;

    public Md6MeshReader(boolean readMaterials) {
        this.readMaterials = readMaterials;
    }

    @Override
    public boolean canRead(GreatCircleAsset asset) {
        return asset.id().type() == ResourceType.of("basemodel");
    }

    @Override
    public Model read(BinaryReader reader, GreatCircleAsset asset, LoadingContext context) throws IOException {
        var model = Md6Mesh.read(reader);
        var skeletonKey = GreatCircleAssetID.from(model.header().skeletonName(), ResourceType.of("skeleton"));
        var skeleton = context.load(skeletonKey, Skeleton.class);
        var meshes = readMeshes(model, asset.hash(), context);

        if (readMaterials) {
            meshes = Materials.apply(context, meshes, model.meshInfos(), GreatCircleAssetID::material, Md6MeshInfo::materialName, Md6MeshInfo::meshName);
        }
        return new Model(meshes, Optional.ofNullable(skeleton), Optional.of(asset.id().fullName()), Optional.empty(), Axis.Z);
    }

    @Override
    public Optional<Meta.Node> readMetadata(GreatCircleAsset asset, LoadingContext context) throws IOException {
        try (var reader = BinaryReader.wrap(context.open(asset.location()))) {
            var model = Md6Mesh.read(reader);
            return Optional.of(Meta.build(MethodHandles.lookup(), model));
        }
    }

    private List<Mesh> readMeshes(Md6Mesh md6, long hash, LoadingContext context) throws IOException {
        var meshes = readStreamedGeometry(md6, 0, hash, context);
        return fixJointIndices(md6, meshes);
    }

    private List<Mesh> readStreamedGeometry(Md6Mesh md6, int lod, long hash, LoadingContext context) throws IOException {
        var uncompressedSize = md6.layouts().get(lod).uncompressedSize();
        if (uncompressedSize == 0) {
            return List.of();
        }

        var lodInfos = md6.meshInfos().stream()
            .<LodInfo>map(mi -> mi.lodInfos().get(lod))
            .toList();
        var layouts = md6.layouts().get(lod).memoryLayouts();

        var identity = (hash << 4) | lod;
        var bytes = context.open(new GreatCircleStreamLocation(identity, uncompressedSize));
        try (var reader = BinaryReader.wrap(bytes)) {
            var meshes = GeometryReader.readStreamedMeshes7(reader, lodInfos, layouts, true);
            var allBlendShapes = BlendShapeReader.readBlendShapes(reader, lodInfos, layouts);

            var newMeshes = new ArrayList<Mesh>(meshes.size());
            for (int i = 0; i < meshes.size(); i++) {
                var mesh = meshes.get(i);
                var blendShapes = allBlendShapes.get(i);
                if (blendShapes != null && !blendShapes.isEmpty()) {
                    mesh = mesh.toBuilder().blendShapes(blendShapes).build();
                }
                newMeshes.add(mesh);
            }
            return List.copyOf(newMeshes);
        }
    }

    private List<Mesh> fixJointIndices(Md6Mesh md6, List<Mesh> meshes) {
        var jointRemap = md6.boneInfo().jointRemap();
        var lookup = JointRemap.invert(jointRemap.length(), jointRemap::getUnsigned);
        return JointRemap.apply(meshes, md6.meshInfos(), Md6MeshInfo::jointOffset, slot -> lookup[slot]);
    }
}

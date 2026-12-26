package be.twofold.valen.game.darkages.reader.basemodel;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.darkages.*;
import be.twofold.valen.game.darkages.reader.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.geometry.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.lang.invoke.*;
import java.util.*;

public final class Md6ModelReader implements AssetReader.Binary<Model, DarkAgesAsset> {
    private final boolean readMaterials;

    public Md6ModelReader(boolean readMaterials) {
        this.readMaterials = readMaterials;
    }

    @Override
    public boolean canRead(DarkAgesAsset asset) {
        return asset.id().type() == ResourceType.of("baseModel");
    }

    @Override
    public Model read(BinaryReader reader, DarkAgesAsset asset, LoadingContext context) throws IOException {
        var skeleton = readSkeleton(reader, context);
        var md6Model = readMd6Model(reader, skeleton);

        var meshes = readMeshes(md6Model, 0, asset.hash(), context);
        if (readMaterials) {
            meshes = Materials.apply(context, meshes, md6Model.meshInfos(), DarkAgesAssetID::material, Md6ModelMeshInfo::materialName, Md6ModelMeshInfo::meshName);
        }

        return new Model(meshes, Optional.of(skeleton), Optional.of(asset.id().fullName()), Optional.empty(), Axis.Z);
    }

    @Override
    public Optional<Meta.Node> readMetadata(DarkAgesAsset asset, LoadingContext context) throws IOException {
        try (var reader = BinaryReader.wrap(context.open(asset.location()))) {
            var skeleton = readSkeleton(reader, context);
            var md6Model = readMd6Model(reader, skeleton);
            return Optional.of(Meta.build(MethodHandles.lookup(), md6Model));
        }
    }

    private Skeleton readSkeleton(BinaryReader reader, LoadingContext context) throws IOException {
        var skelName = reader.readString(StringFormat.INT_LENGTH);
        var skeletonKey = DarkAgesAssetID.from(skelName, ResourceType.of("skeleton"));
        return context.load(skeletonKey, Skeleton.class);
    }

    private Md6Model readMd6Model(BinaryReader reader, Skeleton skeleton) throws IOException {
        var md6Model = Md6Model.read(reader, skeleton.bones().size() + 7 & ~7);
        reader.expectEnd();
        return md6Model;
    }

    private List<Mesh> readMeshes(Md6Model md6Model, int lod, long hash, LoadingContext context) throws IOException {
        if (md6Model.diskLayouts().isEmpty()) {
            return List.of();
        }

        var uncompressedSize = md6Model.diskLayouts().get(lod).uncompressedSize();
        if (uncompressedSize == 0) {
            return List.of();
        }

        var lodInfos = md6Model.meshInfos().stream()
            .<LodInfo>map(mi -> mi.lodInfos().get(lod))
            .toList();

        var identity = Hash.hash(hash, 4 - lod, 0);
        var bytes = context.open(new DarkAgesStreamLocation(identity, uncompressedSize));

        try (var reader = BinaryReader.wrap(bytes)) {
            var meshes = GeometryReader.readStreamedMeshes8(reader, lodInfos, true);
            meshes = meshes.stream()
                .map(mesh -> mesh.withSkin(mesh.skin().map(Skin::trimmed)))
                .toList();
            return fixJointIndices(md6Model, meshes);
        }
    }

    private List<Mesh> fixJointIndices(Md6Model md6, List<Mesh> meshes) {
        var joints = resolveJoints(md6.header());

        var result = new ArrayList<Mesh>(meshes.size());
        for (var i = 0; i < meshes.size(); i++) {
            var offset = md6.meshInfos().get(i).lodInfos().getFirst().unknown4();
            result.add(meshes.get(i).mapJoints(j -> joints[offset + j]));
        }
        return List.copyOf(result);
    }

    /**
     * Build a chain of joints from the skinned joints and extra joints.
     */
    private short[] resolveJoints(Md6ModelHeader header) {
        var skinnedJoints = header.skinnedJoints();
        var extraJoints = header.extraJoints();
        var skinnedJointsLen8 = skinnedJoints.length() + 7 & ~7;

        var resolved = new short[skinnedJointsLen8 + extraJoints.length()];
        for (var i = 0; i < skinnedJoints.length(); i++) {
            resolved[i] = skinnedJoints.get(i);
        }
        for (var i = 0; i < extraJoints.length(); i++) {
            resolved[skinnedJointsLen8 + i] = resolved[extraJoints.getUnsigned(i)];
        }
        return resolved;
    }
}

package be.twofold.valen.game.darkages.reader.model;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.geometry.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.game.darkages.*;
import be.twofold.valen.game.darkages.reader.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.geometry.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.lang.invoke.*;
import java.util.*;

public final class StaticModelReader implements AssetReader.Binary<Model, DarkAgesAsset> {
    private final boolean readMaterials;

    public StaticModelReader(boolean readMaterials) {
        this.readMaterials = readMaterials;
    }

    @Override
    public boolean canRead(DarkAgesAsset asset) {
        return asset.id().type() == ResourceType.of("model");
    }

    @Override
    public Model read(BinaryReader reader, DarkAgesAsset asset, LoadingContext context) throws IOException {
        var model = StaticModel.read(reader);
        var meshes = readMeshes(model, reader, asset.hash(), context);

        if (readMaterials) {
            meshes = Materials.apply(context, meshes, model.meshInfos(), DarkAgesAssetID::material, StaticModelMeshInfo::mtlDecl, _ -> null);
        }
        return new Model(meshes, Optional.empty(), Optional.of(asset.id().fullName()), Optional.empty(), Axis.Z);
    }

    @Override
    public Optional<Meta.Node> readMetadata(DarkAgesAsset asset, LoadingContext context) throws IOException {
        try (var reader = BinaryReader.wrap(context.open(asset.location()))) {
            var model = StaticModel.read(reader);
            return Optional.of(Meta.build(MethodHandles.lookup(), model));
        }
    }

    private List<Mesh> readMeshes(StaticModel model, BinaryReader reader, long hash, LoadingContext context) throws IOException {
        if (!model.header().streamable()) {
            return readEmbeddedGeometry(model, reader);
        }
        return readStreamedGeometry(model, 0, hash, context);
    }

    private List<Mesh> readEmbeddedGeometry(StaticModel model, BinaryReader reader) throws IOException {
        List<Mesh> meshes = new ArrayList<>();
        for (var meshInfo : model.meshInfos()) {
            Check.state(meshInfo.lodInfos().size() == 1, "Expected single LOD");
            meshes.add(GeometryReader.readEmbeddedMesh(reader, meshInfo.lodInfos().getFirst()));
        }
        return meshes;
    }

    private List<Mesh> readStreamedGeometry(StaticModel model, int lod, long hash, LoadingContext context) throws IOException {
        var streamHash = Hash.hash(hash, 4 - lod, 0);
        var diskLayout = model.streamDiskLayouts().get(lod);
        var uncompressedSize = diskLayout.uncompressedSize();

        var lods = model.meshInfos().stream()
            .<LodInfo>map(mi -> mi.lodInfos().get(lod))
            .toList();

        var bytes = context.open(new DarkAgesStreamLocation(streamHash, uncompressedSize));
        var reader = BinaryReader.wrap(bytes);
        return GeometryReader.readStreamedMeshes8(reader, lods, false);
    }
}

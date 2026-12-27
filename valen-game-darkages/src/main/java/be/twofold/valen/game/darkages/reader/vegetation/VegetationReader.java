package be.twofold.valen.game.darkages.reader.vegetation;

import be.twofold.valen.core.game.*;
import be.twofold.valen.core.geometry.*;
import be.twofold.valen.game.darkages.*;
import be.twofold.valen.game.darkages.reader.*;
import be.twofold.valen.game.idtech.game.*;
import be.twofold.valen.game.idtech.geometry.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public final class VegetationReader implements AssetReader.Binary<Model, DarkAgesAsset> {
    private final boolean readMaterials;

    public VegetationReader(boolean readMaterials) {
        this.readMaterials = readMaterials;
    }

    @Override
    public boolean canRead(DarkAgesAsset asset) {
        return asset.id().type() == ResourceType.of("vegetation");
    }

    @Override
    public Model read(BinaryReader reader, DarkAgesAsset asset, LoadingContext context) throws IOException {
        Vegetation vegetation = Vegetation.read(reader);
        reader.expectEnd();

        var meshes = readMeshes(vegetation, 0, asset.hash(), context);
        if (readMaterials) {
            meshes = Materials.apply(context, meshes, vegetation.surfaces(), DarkAgesAssetID::material, VegetationSurface::materialName, _ -> null);
        }

        return new Model(meshes, Optional.empty(), Optional.of(asset.id().fullName()), Optional.empty(), Axis.Z);
    }


    private List<Mesh> readMeshes(Vegetation vegetation, int lod, long hash, LoadingContext context) throws IOException {
        var uncompressedSize = vegetation.layouts().get(lod).uncompressedSize();
        var lodInfos = vegetation.surfaces().stream()
            .<LodInfo>map(mi -> mi.lods().get(lod))
            .toList();

        var identity = Hash.hash(hash, 4 - lod, 0);
        var bytes = context.open(new DarkAgesStreamLocation(identity, uncompressedSize));

        try (var reader = BinaryReader.wrap(bytes)) {
            // The color stream holds wind data, not colors
            return GeometryReader.readStreamedMeshes8(reader, lodInfos, false).stream()
                .map(mesh -> mesh.toBuilder().remove(new Semantic.Color(0)).build())
                .toList();
        }
    }
}

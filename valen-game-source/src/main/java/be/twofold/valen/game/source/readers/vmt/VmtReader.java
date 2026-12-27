package be.twofold.valen.game.source.readers.vmt;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.source.*;
import be.twofold.valen.game.source.readers.keyvalue.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public final class VmtReader implements AssetReader.Binary<ValveMaterial, SourceAsset> {
    @Override
    public boolean canRead(SourceAsset asset) {
        return asset.id().extension().equals("vmt");
    }

    @Override
    public ValveMaterial read(BinaryReader reader, SourceAsset asset, LoadingContext context) throws IOException {
        var string = reader.readString(Math.toIntExact(reader.size()));
        var keyValue = KeyValue.parse(string);
        return ValveMaterial.read(keyValue);
    }
}

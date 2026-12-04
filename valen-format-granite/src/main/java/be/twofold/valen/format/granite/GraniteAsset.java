package be.twofold.valen.format.granite;

import be.twofold.valen.core.game.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;

public record GraniteAsset(
    GraniteAssetID id,
    String container,
    GraniteTexture texture,
    int layer
) implements Asset {
    @Override
    public AssetType type() {
        return AssetType.TEXTURE;
    }

    @Override
    public Location location() {
        return new Location.InMemory(Bytes.empty());
    }

    @Override
    public Map<String, Object> properties() {
        return Map.of();
    }
}

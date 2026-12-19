package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.core.game.*;

import java.util.*;

public record StudioAsset(
    StudioAssetID id,
    Location location,
    long checksum
) implements Asset {
    @Override
    public AssetType type() {
        return switch (id.path().extension().toLowerCase(Locale.ROOT)) {
            case "exr", "png", "tga" -> AssetType.TEXTURE;
            default -> AssetType.RAW;
        };
    }

    @Override
    public Map<String, Object> properties() {
        return Map.of("Checksum", HexFormat.of().toHexDigits(checksum));
    }
}

package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.core.game.*;
import wtf.reversed.toolbox.util.*;

public record StudioAssetID(
    String fullName
) implements AssetID {
    public StudioAssetID {
        Check.nonNull(fullName, "fullName");
    }
}

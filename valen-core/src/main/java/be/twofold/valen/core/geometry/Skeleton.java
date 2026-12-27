package be.twofold.valen.core.geometry;

import wtf.reversed.toolbox.math.*;
import wtf.reversed.toolbox.util.*;

import java.util.*;

public record Skeleton(
    List<Bone> bones,
    Axis upAxis
) {
    public Skeleton {
        for (int i = 0; i < bones.size(); i++) {
            Check.between(bones.get(i).parent(), -1, i - 1, "parent");
        }

        bones = List.copyOf(bones);
        Check.nonNull(upAxis, "upAxis");
    }

    public List<Matrix4> inverseBasePoses() {
        var result = new ArrayList<Matrix4>(bones.size());
        for (Bone bone : bones) {
            var inverse = bone.inverseLocal();
            result.add(bone.parent() < 0 ? inverse : inverse.multiply(result.get(bone.parent())));
        }
        return List.copyOf(result);
    }
}

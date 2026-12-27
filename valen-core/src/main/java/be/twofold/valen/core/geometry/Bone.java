package be.twofold.valen.core.geometry;

import wtf.reversed.toolbox.math.*;
import wtf.reversed.toolbox.util.*;

public record Bone(
    String name,
    int parent,
    Vector3 translation,
    Quaternion rotation,
    Vector3 scale
) {
    public Bone {
        Check.nonNull(name, "name");
        Check.nonNull(translation, "translation");
        Check.nonNull(rotation, "rotation");
        Check.nonNull(scale, "scale");
    }

    public Matrix4 inverseLocal() {
        return Matrix4.fromScale(1.0f / scale.x(), 1.0f / scale.y(), 1.0f / scale.z())
            .multiply(Matrix4.fromRotation(rotation.conjugate()))
            .multiply(Matrix4.fromTranslation(translation.negate()));
    }
}

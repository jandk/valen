package be.twofold.valen.core.geometry;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

import java.util.function.*;

public record Skin(
    int influence,
    Shorts joints,
    Floats weights
) {
    public Skin {
        Check.positive(influence, "influence");
        Check.multipleOf(joints.length(), influence, "joints");
        Check.argument(joints.length() == weights.length(), "joints and weights differ in length");

        // validate weights
        for (int i = 0; i < weights.length(); i += influence) {
            float sum = 0.0f;
            for (int j = i; j < i + influence; j++) {
                Check.between(weights.get(j), 0.0f, 1.0f, "weights");
                sum += weights.get(j);
            }
            Check.argument(Math.abs(sum - 1.0f) < 1e-4f, "weights");
        }
    }

    public static Skin rigid(Shorts joints) {
        var weights = Floats.allocate(joints.length());
        weights.fill(1.0f);
        return new Skin(1, joints, weights);
    }

    public int vertexCount() {
        return joints.length() / influence;
    }

    public Skin mapJoints(IntUnaryOperator mapper) {
        if (joints.isEmpty()) {
            return this;
        }

        var newJoints = Shorts.allocate(joints.length());
        for (int i = 0; i < joints.length(); i++) {
            newJoints.set(i, (short) mapper.applyAsInt(joints.getUnsigned(i)));
        }
        return new Skin(influence, newJoints.asReadOnly(), weights);
    }

    public Skin trimmed() {
        var used = 1;
        for (int i = 0; i < weights.length(); i++) {
            if (weights.get(i) != 0.0f) {
                used = Math.max(used, i % influence + 1);
            }
        }
        if (used == influence) {
            return this;
        }

        var newJoints = Shorts.allocate(vertexCount() * used);
        var newWeights = Floats.allocate(vertexCount() * used);
        for (int v = 0; v < vertexCount(); v++) {
            joints.slice(v * influence, used).copyTo(newJoints, v * used);
            weights.slice(v * influence, used).copyTo(newWeights, v * used);
        }
        return new Skin(used, newJoints.asReadOnly(), newWeights.asReadOnly());
    }
}

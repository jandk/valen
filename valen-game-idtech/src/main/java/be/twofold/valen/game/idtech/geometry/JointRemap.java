package be.twofold.valen.game.idtech.geometry;

import be.twofold.valen.core.geometry.*;

import java.util.*;
import java.util.function.*;

public final class JointRemap {
    private JointRemap() {
    }

    public static short[] invert(int length, IntUnaryOperator remap) {
        var joints = new short[length];
        for (int joint = 0; joint < length; joint++) {
            joints[remap.applyAsInt(joint)] = (short) joint;
        }
        return joints;
    }

    public static <T> List<Mesh> apply(
        List<Mesh> meshes,
        List<T> meshInfos,
        ToIntFunction<T> jointOffset,
        IntUnaryOperator slotToJoint
    ) {
        var result = new ArrayList<Mesh>(meshes.size());
        for (int i = 0; i < meshes.size(); i++) {
            var offset = jointOffset.applyAsInt(meshInfos.get(i));
            result.add(meshes.get(i).mapJoints(joint -> slotToJoint.applyAsInt(offset + joint)));
        }
        return List.copyOf(result);
    }
}

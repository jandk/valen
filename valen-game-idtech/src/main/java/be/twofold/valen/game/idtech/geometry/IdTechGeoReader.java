package be.twofold.valen.game.idtech.geometry;

import be.twofold.valen.core.geometry.read.*;
import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.math.*;

import java.io.*;

/**
 * id-tech vertex-attribute readers: fixed byte layouts, bit-packing and magic scale constants
 * specific to the id-tech Geo format. The format-agnostic primitives live in {@link AttributeReader}.
 */
public final class IdTechGeoReader {
    private IdTechGeoReader() {
    }

    public static AttributeReader<Floats.Mutable> readPackedPosition(float scale, Vector3 bias) {
        return (reader, target, offset) -> {
            float x = FloatMath.unpackUNorm16(reader.readShort());
            float y = FloatMath.unpackUNorm16(reader.readShort());
            float z = FloatMath.unpackUNorm16(reader.readShort());
            reader.skip(2);

            new Vector3(x, y, z).multiply(scale).add(bias).toSlice(target, offset);
        };
    }

    public static AttributeReader<Floats.Mutable> readPackedNormal() {
        return (reader, target, offset) -> readVector3UNorm8Normal(reader).normalize().toSlice(target, offset);
    }

    public static AttributeReader<Floats.Mutable> readPackedTangent() {
        return (reader, target, offset) -> {
            reader.skip(4); // skip normal

            Vector3 xyz = readVector3UNorm8Normal(reader).normalize();
            // "Bitangent sign encoded in the MSB of tangent.w"
            float w = (reader.readByte() & 0x80) != 0 ? 1.0f : -1.0f;
            new Vector4(xyz, w).toSlice(target, offset);
        };
    }

    public static AttributeReader<Floats.Mutable> readPackedUV(float scale, Vector2 bias) {
        return (reader, target, offset) -> {
            float x = FloatMath.unpackUNorm16(reader.readShort());
            float y = FloatMath.unpackUNorm16(reader.readShort());
            new Vector2(x, y).multiply(scale).add(bias).toSlice(target, offset);
        };
    }

    public static AttributeReader<Floats.Mutable> readWeights(int influence) {
        return switch (influence) {
            case 4 -> readNormalTangentWeights(45.0f, 60.0f);
            case 6 -> readNormalTangentWeights(75.0f, 89.0f);
            case 8 -> readNormalTangentWeights(104.0f, 120.0f);
            default -> throw new IllegalArgumentException("No packed weights for influence " + influence);
        };
    }

    private static AttributeReader<Floats.Mutable> readNormalTangentWeights(float scale1, float scale2) {
        float factor1 = 1.0f / scale1;
        float factor2 = 1.0f / scale2;
        return (reader, target, offset) -> {
            reader.skip(3); // skip normal
            byte wn = reader.readByte();
            reader.skip(3); // skip tangent
            byte wt = reader.readByte();

            float y = (wt & 0x7f) * (1.0f / 254.0f);
            float z = ((wn & 0xf0) >>> 4) * factor1;
            float w = ((wn & 0x0f)) * factor2;

            target.set(offset/**/, 1.0f - y - z - w);
            target.set(offset + 1, y);
            target.set(offset + 2, z);
            target.set(offset + 3, w);
        };
    }

    public static AttributeReader<Shorts.Mutable> readBone1() {
        return (reader, target, offset) -> {
            reader.skip(3);
            target.set(offset, (short) reader.readUnsignedByte());
        };
    }

    private static Vector3 readVector3UNorm8Normal(BinaryReader reader) throws IOException {
        float x = MathF.unpackUNorm8Normal(reader.readByte());
        float y = MathF.unpackUNorm8Normal(reader.readByte());
        float z = MathF.unpackUNorm8Normal(reader.readByte());
        return new Vector3(x, y, z);
    }
}

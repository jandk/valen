package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Event(
    int id,
    String name,
    String path,
    boolean looping,
    boolean attenuated, // if true, maxAttenuation is filled in
    int bankIndex,      // index into banks sorted by bank id
    int durationMinMs,
    int durationMaxMs,
    float maxAttenuation
) {
    public static Event read(BinaryReader reader) throws IOException {
        var id = reader.readInt();
        var name = reader.readString(StringFormat.INT_LENGTH);
        var path = reader.readString(StringFormat.INT_LENGTH);
        reader.expectZeros(8); // two empty PStr32
        var looping = reader.readBool(BoolFormat.BYTE);
        reader.expectInt(1); // 4 fixed fields
        var attenuated = reader.readBool(BoolFormat.BYTE);
        var bankIndex = reader.readInt();
        var durationMinMs = reader.readInt();
        var durationMaxMs = reader.readInt();
        var maxAttenuation = reader.readFloat();
        reader.expectZeros(8); // two ints

        return new Event(
            id,
            name,
            path,
            looping,
            attenuated,
            bankIndex,
            durationMinMs,
            durationMaxMs,
            maxAttenuation
        );
    }
}

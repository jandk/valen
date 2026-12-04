package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record SwitchAttenuation(
    String group,
    String value,
    int maxAttenuation
) {
    public static SwitchAttenuation read(BinaryReader reader) throws IOException {
        var group = reader.readString(StringFormat.INT_LENGTH);
        var value = reader.readString(StringFormat.INT_LENGTH);
        var maxAttenuation = reader.readInt();

        return new SwitchAttenuation(
            group,
            value,
            maxAttenuation
        );
    }
}

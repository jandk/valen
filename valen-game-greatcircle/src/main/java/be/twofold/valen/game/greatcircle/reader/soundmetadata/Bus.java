package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public record Bus(
    String name,
    String path,
    boolean aux
) {
    public static Bus read(BinaryReader reader) throws IOException {
        var name = reader.readString(StringFormat.INT_LENGTH);
        var path = reader.readString(StringFormat.INT_LENGTH);
        var aux = reader.readBool(BoolFormat.BYTE);

        return new Bus(
            name,
            path,
            aux
        );
    }
}

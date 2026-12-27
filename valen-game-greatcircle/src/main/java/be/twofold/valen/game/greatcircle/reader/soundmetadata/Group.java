package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public record Group(
    String name,
    List<String> values
) {
    public static Group read(BinaryReader reader) throws IOException {
        var name = reader.readString(StringFormat.INT_LENGTH);
        var values = reader.readStrings(reader.readInt(), StringFormat.INT_LENGTH);

        return new Group(
            name,
            values
        );
    }
}

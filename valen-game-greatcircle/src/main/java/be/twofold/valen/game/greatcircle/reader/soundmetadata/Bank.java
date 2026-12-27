package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import be.twofold.valen.game.idtech.reader.soundmetadata.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public record Bank(
    String file,
    String name,
    int id,
    List<NameId> media
) {
    public static Bank read(BinaryReader reader) throws IOException {
        var file = reader.readString(StringFormat.INT_LENGTH);
        var name = reader.readString(StringFormat.INT_LENGTH);
        var id = reader.readInt();
        var media = reader.readObjects(reader.readInt(), NameId::readReversed);

        return new Bank(
            file,
            name,
            id,
            media
        );
    }
}

package be.twofold.valen.game.source.readers.vtf;

import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public record Vtf(
    VtfHeader header,
    List<VtfResourceEntry> resources
) {
    public static Vtf read(BinaryReader reader) throws IOException {
        var header = VtfHeader.read(reader);
        var resources = reader.readObjects(header.numResources(), VtfResourceEntry::read);

        return new Vtf(
            header,
            resources
        );
    }
}

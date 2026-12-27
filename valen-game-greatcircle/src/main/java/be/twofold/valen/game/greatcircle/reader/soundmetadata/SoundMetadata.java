package be.twofold.valen.game.greatcircle.reader.soundmetadata;

import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public record SoundMetadata(
    List<Bank> banks,
    List<Event> events,
    List<Bus> buses,
    List<Group> stateGroups,
    List<Group> switchGroups,
    List<String> rtpcs,
    List<SwitchAttenuation> switchAttenuations,
    List<String> acousticTextures
) {
    public static SoundMetadata load(Path path) throws IOException {
        try (var reader = BinaryReader.open(path)) {
            return read(reader);
        }
    }

    public static SoundMetadata read(BinaryReader reader) throws IOException {
        reader.expectInt(0x4350_5757); // "WWPC"
        reader.expectInt(4); // version
        var banks = reader.readObjects(reader.readInt(), Bank::read);
        var events = reader.readObjects(reader.readInt(), Event::read);
        var buses = reader.readObjects(reader.readInt(), Bus::read);
        var stateGroups = reader.readObjects(reader.readInt(), Group::read);
        var switchGroups = reader.readObjects(reader.readInt(), Group::read);
        var rtpcs = reader.readStrings(reader.readInt(), StringFormat.INT_LENGTH);
        var switchAttenuations = reader.readObjects(reader.readInt(), SwitchAttenuation::read);
        var acousticTextures = reader.readStrings(reader.readInt(), StringFormat.INT_LENGTH);

        return new SoundMetadata(
            banks,
            events,
            buses,
            stateGroups,
            switchGroups,
            rtpcs,
            switchAttenuations,
            acousticTextures
        );
    }
}

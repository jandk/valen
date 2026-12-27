package be.twofold.valen.middleware.wwise.bnk;

import be.twofold.valen.middleware.wwise.shared.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

/**
 * Nope, I'm not parsing the entire HIRC format. Just grabbing what I need and getting out.
 */
public final class HircLinks {
    private final Map<Integer, Ints> eventActions = new HashMap<>();
    private final Map<Integer, Integer> playTargets = new HashMap<>();
    private final Map<Integer, Integer> otherTargets = new HashMap<>();
    private final Map<Integer, Integer> parents = new HashMap<>();
    private final Map<MediaId, Integer> mediaOwners = new HashMap<>();

    // region Phase 1

    public void read(BinaryReader reader) throws IOException {
        var count = reader.readInt();
        for (var i = 0; i < count; i++) {
            var type = reader.readByte();
            var size = reader.readInt();
            var end = reader.position() + size;
            var id = reader.readInt();
            switch (type) {
                case 2 -> readSound(reader, id);                    // HIRCType_Sound
                case 3 -> readAction(reader, id);                   // HIRCType_Action
                case 4 -> readEvent(reader, id);                    // HIRCType_Event
                case 5, 6, 7, 9 -> readNodeBaseParams(reader, id);  // RanSeqCntr, SwitchCntr, ActorMixer, LayerCntr
                case 10, 12, 13 -> readMusicNodeParams(reader, id); // Segment, MusicSwitch, MusicRanSeq
                case 11 -> readMusicTrack(reader, id);              // HIRCType_Track
                default -> {
                    // not interested
                }
            }
            reader.position(end);
        }
    }

    private void readSound(BinaryReader reader, int id) throws IOException {
        var source = readBankSource(reader); // oSourceInfo
        readNodeBaseParams(reader, id);
        source.ifPresent(mediaId -> mediaOwners.putIfAbsent(mediaId, id));
    }

    private void readAction(BinaryReader reader, int id) throws IOException {
        var type = reader.readShort(); // eActionType
        var target = reader.readInt(); // idExt.id
        if (type == 0x0403) { // AkActionType_Play
            playTargets.put(id, target);
        } else {
            otherTargets.put(id, target);
        }
    }

    private void readEvent(BinaryReader reader, int id) throws IOException {
        eventActions.put(id, reader.readInts(readVarInt(reader)));
    }

    private void readNodeBaseParams(BinaryReader reader, int id) throws IOException {
        parents.put(id, readNodeBaseParams(reader));
    }

    private void readMusicNodeParams(BinaryReader reader, int id) throws IOException {
        reader.skip(1); // uFlags
        readNodeBaseParams(reader, id);
    }

    private void readMusicTrack(BinaryReader reader, int id) throws IOException {
        reader.skip(1); // uFlags
        var numSources = reader.readInt();
        var sources = new ArrayList<MediaId>();
        for (int i = 0; i < numSources; i++) {
            readBankSource(reader).ifPresent(sources::add);
        }

        var numPlaylistItem = reader.readInt();
        reader.skip(44L * numPlaylistItem); // pPlaylist
        if (numPlaylistItem > 0) {
            reader.skip(4); // numSubTrack
        }
        var numClipAutomationItem = reader.readInt();
        for (var i = 0; i < numClipAutomationItem; i++) {
            reader.skip(8); // uClipIndex, eAutoType
            reader.skip(12L * reader.readInt()); // points
        }
        readNodeBaseParams(reader, id);
        for (var source : sources) {
            mediaOwners.putIfAbsent(source, id);
        }
    }

    /**
     * Extract sourceId from AkBankSourceData
     */
    private Optional<MediaId> readBankSource(BinaryReader reader) throws IOException {
        var pluginId = reader.readInt();
        reader.skip(1); // streamType
        var sourceId = MediaId.of(reader.readInt());
        reader.skip(4 + 1); // uInMemoryMediaSize, byBitVector
        if ((pluginId & 0xF) == 2) {
            reader.skip(reader.readInt()); // pParam
            return Optional.empty();
        }
        return Optional.of(sourceId);
    }

    /**
     * Extract directParentId from AkNodeBaseParams
     */
    private int readNodeBaseParams(BinaryReader reader) throws IOException {
        // Skip over AkInitialFxParams
        reader.skip(1); // bIsOverrideParentFX
        var numFx = reader.readUnsignedByte();
        if (numFx > 0) {
            reader.skip(1 + 6L * numFx); // bBypassAll, fx
        }

        // Skip over AkInitialMetadataParams
        reader.skip(1); // bIsOverrideParentMetadata
        reader.skip(6L * reader.readUnsignedByte()); // metadata

        // AkNodeBaseParams
        reader.skip(4); // overrideBusId
        return reader.readInt(); // directParentId
    }

    private int readVarInt(BinaryReader reader) throws IOException {
        var value = 0;
        while (true) {
            var b = reader.readByte();
            value = (value << 7) | (b & 0x7F);
            if ((b & 0x80) == 0) {
                return value;
            }
        }
    }

    // endregion

    // region Phase 2

    public Map<MediaId, String> mediaNames(Map<Integer, String> eventNames) {
        var nodeNames = new HashMap<Integer, String>();
        nodeNames.putAll(buildTargets(eventNames, otherTargets));
        nodeNames.putAll(buildTargets(eventNames, playTargets));

        var result = new HashMap<MediaId, String>();
        for (var entry : mediaOwners.entrySet()) {
            var node = entry.getValue();
            for (var depth = 0; node != null && node != 0 && depth < 64; depth++) {
                var name = nodeNames.get(node);
                if (name != null) {
                    result.put(entry.getKey(), name);
                    break;
                }
                node = parents.get(node);
            }
        }
        return result;
    }

    /**
     * Sorted by name so the result doesn't depend on map order
     */
    private Map<Integer, String> buildTargets(Map<Integer, String> eventNames, Map<Integer, Integer> targets) {
        var events = new ArrayList<>(eventNames.entrySet());
        events.sort(Map.Entry.comparingByValue());

        var result = new HashMap<Integer, String>();
        for (var event : events) {
            var actions = eventActions.get(event.getKey());
            if (actions == null) {
                continue;
            }
            for (var i = 0; i < actions.length(); i++) {
                var target = targets.get(actions.get(i));
                if (target != null) {
                    result.putIfAbsent(target, event.getValue());
                }
            }
        }
        return result;
    }

    // endregion

    public void addAll(HircLinks other) {
        other.eventActions.forEach(eventActions::putIfAbsent);
        other.playTargets.forEach(playTargets::putIfAbsent);
        other.otherTargets.forEach(otherTargets::putIfAbsent);
        other.parents.forEach(parents::putIfAbsent);
        other.mediaOwners.forEach(mediaOwners::putIfAbsent);
    }
}

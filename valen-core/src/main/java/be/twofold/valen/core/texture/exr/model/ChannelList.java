package be.twofold.valen.core.texture.exr.model;

import be.twofold.valen.core.util.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public record ChannelList(
    List<Channel> channels
) implements Writable {
    public ChannelList {
        channels = List.copyOf(channels);
    }

    public static ChannelList read(BinaryReader reader) throws IOException {
        var channels = new ArrayList<Channel>();
        while (reader.readByte() != 0) {
            reader.position(reader.position() - 1);
            channels.add(Channel.read(reader));
        }
        return new ChannelList(channels);
    }

    public int bytesPerPixel() {
        return channels.stream()
            .mapToInt(channel -> channel.pixelType().size())
            .sum();
    }

    @Override
    public void write(BinaryWriter writer) throws IOException {
        for (Channel channel : channels) {
            channel.write(writer);
        }
        writer.writeByte((byte) 0);
    }
}

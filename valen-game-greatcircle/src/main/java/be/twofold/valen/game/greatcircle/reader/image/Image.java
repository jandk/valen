package be.twofold.valen.game.greatcircle.reader.image;

import be.twofold.valen.game.idtech.reader.image.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;
import java.util.*;

public record Image(
    ImageHeader header,
    List<ImageSlice> mipInfos,
    Bytes[] mipData
) {
    public static Image read(BinaryReader reader) throws IOException {
        var header = ImageHeader.read(reader);

        var mipInfos = reader.readObjects(header.totalMipCount(), ImageSlice::read);
        var mipData = new Bytes[mipInfos.size()];
        for (var i = header.startMip(); i < mipInfos.size(); i++) {
            mipData[i] = reader.readBytes(mipInfos.get(i).size());
        }

        reader.expectEnd();
        return new Image(header, mipInfos, mipData);
    }
}

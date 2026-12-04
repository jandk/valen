package be.twofold.valen.format.granite.gtp;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

record GtpHeader(
    Bytes md5Sum
) {
    static final int BYTES = 24;

    static GtpHeader read(BinaryReader reader) throws IOException {
        reader.expectInt(0x50415247); // magic
        reader.expectInt(4); // version
        var md5Sum = reader.readBytes(16);
        return new GtpHeader(md5Sum);
    }
}

package be.twofold.valen.format.granite;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public interface GtpSupplier {
    BinaryReader open(String name) throws IOException;
}

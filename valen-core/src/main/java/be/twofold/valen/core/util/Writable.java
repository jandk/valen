package be.twofold.valen.core.util;

import wtf.reversed.toolbox.io.*;

import java.io.*;

public interface Writable {
    void write(BinaryWriter writer) throws IOException;
}

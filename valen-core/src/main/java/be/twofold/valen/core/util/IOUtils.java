package be.twofold.valen.core.util;

import java.io.*;

public final class IOUtils {
    private IOUtils() {
    }

    public static void closeAll(Iterable<? extends Closeable> closeables) throws IOException {
        IOException failure = null;
        for (var closeable : closeables) {
            try {
                closeable.close();
            } catch (IOException e) {
                if (failure == null) {
                    failure = e;
                } else {
                    failure.addSuppressed(e);
                }
            }
        }
        if (failure != null) {
            throw failure;
        }
    }
}

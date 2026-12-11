package be.twofold.valen.core.util;

import java.io.*;
import java.nio.file.*;
import java.util.*;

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

    public static List<Path> listDirectories(Path path) throws IOException {
        try (var paths = Files.list(path)) {
            return paths
                .filter(Files::isDirectory)
                .toList();
        }
    }

    public static List<Path> listFiles(Path path) throws IOException {
        try (var paths = Files.list(path)) {
            return paths
                .filter(Files::isRegularFile)
                .toList();
        }
    }
}

package be.twofold.valen.game.eternal.studio;

import wtf.reversed.toolbox.util.*;

import java.nio.file.*;
import java.util.*;

record Depot(
    String name,
    List<Path> files
) {
    Depot {
        Check.nonNull(name, "name");
        files = sortByFileName(files);
    }

    private List<Path> sortByFileName(List<Path> files) {
        return files.stream()
            .sorted(Comparator.comparing(path -> path.getFileName().toString()))
            .toList();
    }
}

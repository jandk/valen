package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.game.idtech.util.*;
import com.google.gson.*;
import wtf.reversed.toolbox.util.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

record AssetPack(
    UUID contentId,
    String title,
    List<String> categories,
    List<Path> files
) {
    AssetPack {
        Check.nonNull(contentId, "contentId");
        Check.nonNull(title, "title");
        categories = List.copyOf(categories);
        files = List.copyOf(files);
    }

    static Optional<AssetPack> read(Path directory) throws IOException {
        var modInfoPath = directory.resolve("modinfo.json");
        if (!Files.isRegularFile(modInfoPath)) {
            return Optional.empty();
        }

        // Old format packs have a numeric content_id and release.binaries instead of release.files
        var root = Json.read(modInfoPath);
        var release = root.getAsJsonObject("release");
        if (release == null || !release.has("files")) {
            return Optional.empty();
        }

        return readFiles(directory, release.getAsJsonArray("files"))
            .map(paths -> new AssetPack(
                UUID.fromString(root.get("content_id").getAsString()),
                unescapeHtml(root.get("title").getAsString()),
                readCategories(root),
                paths
            ));
    }

    private static List<String> readCategories(JsonObject root) {
        return root.getAsJsonArray("categories").asList().stream()
            .map(JsonElement::getAsString)
            .toList();
    }

    private static Optional<List<Path>> readFiles(Path directory, JsonArray releaseFiles) throws IOException {
        var files = new ArrayList<Path>();
        for (var element : releaseFiles) {
            var releaseFile = element.getAsJsonObject();
            var path = directory.resolve(releaseFile.get("filename").getAsString());
            var size = releaseFile.get("size").getAsLong();
            if (!Files.exists(path) || Files.size(path) != size) {
                return Optional.empty();
            }
            files.add(path);
        }
        return Optional.of(files);
    }

    private static String unescapeHtml(String s) {
        // I'll add them when I see them
        return s
            .replace("&#34;", "\"")
            .replace("&#39;", "'");
    }
}

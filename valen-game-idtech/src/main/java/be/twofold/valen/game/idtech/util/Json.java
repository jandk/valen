package be.twofold.valen.game.idtech.util;

import com.google.gson.*;

import java.io.*;
import java.nio.file.*;

public final class Json {
    private Json() {
    }

    public static JsonObject read(Path path) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    public static JsonObject read(InputStream in) {
        return JsonParser.parseReader(new InputStreamReader(in)).getAsJsonObject();
    }

    public static <T> T read(Path path, Class<T> type) throws IOException {
        try (var reader = Files.newBufferedReader(path)) {
            return new Gson().fromJson(reader, type);
        }
    }
}

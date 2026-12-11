package be.twofold.valen.game.eternal.studio;

import be.twofold.valen.core.game.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class StudioGameFactory implements GameFactory<StudioGame> {
    @Override
    public String displayName() {
        return "DOOM Eternal: idStudio";
    }

    @Override
    public int steamAppId() {
        return 2545650;
    }

    @Override
    public Set<String> executableNames() {
        return Set.of("idStudio/idStudiox64vk.exe");
    }

    @Override
    public StudioGame load(Path path) throws IOException {
        return new StudioGame(path.getParent().getParent());
    }
}

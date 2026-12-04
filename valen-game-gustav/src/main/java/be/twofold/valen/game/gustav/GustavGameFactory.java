package be.twofold.valen.game.gustav;

import be.twofold.valen.core.game.*;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class GustavGameFactory implements GameFactory<GustavGame> {
    @Override
    public String displayName() {
        return "Baldur's Gate 3";
    }

    @Override
    public int steamAppId() {
        return 1086940;
    }

    @Override
    public Set<String> executableNames() {
        return Set.of("bin/bg3.exe", "bin/bg3_dx11.exe");
    }

    @Override
    public GustavGame load(Path path) throws IOException {
        return new GustavGame(path.getParent().getParent());
    }
}

package be.twofold.valen.game.source.readers.vpk;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import java.io.*;

public record VpkSignature(
    Bytes publicKey,
    Bytes signature
) {
    public static VpkSignature read(BinaryReader reader) throws IOException {
        Bytes publicKey, signature;
        int publicKeySize = reader.readInt();
        if (publicKeySize == VpkHeader.MAGIC) {
            reader.expectInt(1);
            publicKeySize = reader.readInt();
            int signatureSize = reader.readInt();
            reader.expectInt(0);

            publicKey = reader.readBytes(publicKeySize);
            signature = reader.readBytes(signatureSize);
        } else {
            publicKey = reader.readBytes(publicKeySize);
            signature = reader.readBytes(reader.readInt());
        }

        return new VpkSignature(
            publicKey,
            signature
        );
    }
}

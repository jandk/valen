package be.twofold.valen.game.darkages.reader.binaryfile;

import be.twofold.valen.core.game.*;
import be.twofold.valen.game.darkages.*;
import be.twofold.valen.game.idtech.game.*;
import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.io.*;

import javax.crypto.*;
import javax.crypto.spec.*;
import java.io.*;
import java.security.*;
import java.util.*;

public final class BinaryFileReader implements AssetReader.Binary<Bytes, DarkAgesAsset> {
    @Override
    public boolean canRead(DarkAgesAsset asset) {
        return asset.id().type() == ResourceType.of("binaryFile");
    }

    @Override
    public Bytes read(BinaryReader reader, DarkAgesAsset asset, LoadingContext context) throws IOException {
        try {
            var salt = reader.readBytes(12);
            var iVec = reader.readBytes(16);
            var text = reader.readBytes(Math.toIntExact(reader.size() - (12 + 16 + 32)));
            var hmac = reader.readBytes(32);

            var digest = MessageDigest.getInstance("SHA-256");
            digest.update(salt.asBuffer());
            digest.update("swapTeam\n\0".getBytes());
            digest.update(asset.id().fullName().getBytes());
            var key = digest.digest();

            var mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            mac.update(salt.asBuffer());
            mac.update(iVec.asBuffer());
            mac.update(text.asBuffer());
            var actualHmac = Bytes.wrap(mac.doFinal());

            if (!hmac.equals(actualHmac)) {
                throw new IOException("HMAC mismatch");
            }

            var cipher = Cipher.getInstance("AES/CBC/PKCS5Padding");
            var keySpec = new SecretKeySpec(Arrays.copyOfRange(key, 0, 16), "AES");
            var parameterSpec = new IvParameterSpec(iVec.toArray());
            cipher.init(Cipher.DECRYPT_MODE, keySpec, parameterSpec);

            var result = Bytes.allocate(cipher.getOutputSize(text.length()));
            cipher.doFinal(text.asBuffer(), result.asMutableBuffer());
            return result.asReadOnly();
        } catch (GeneralSecurityException e) {
            throw new IOException(e);
        }
    }
}

package be.twofold.valen.game.source.readers.vtf;

import wtf.reversed.toolbox.io.*;
import wtf.reversed.toolbox.math.*;

import java.io.*;
import java.util.*;

public record VtfHeader(
    int majorVersion,
    int minorVersion,
    int headerSize,
    short width,
    short height,
    Set<VtfFlags> flags,
    short frames,
    short firstFrame,
    Vector3 reflectivity,
    float bumpmapScale,
    VtfImageFormat highResImageFormat,
    byte mipmapCount,
    VtfImageFormat lowResImageFormat,
    byte lowResImageWidth,
    byte lowResImageHeight,
    short depth,
    int numResources
) {
    public static VtfHeader read(BinaryReader reader) throws IOException {
        reader.expectInt(0x00465456);
        var majorVersion = reader.readInt();
        var minorVersion = reader.readInt();
        var headerSize = reader.readInt();
        var width = reader.readShort();
        var height = reader.readShort();
        var flags = VtfFlags.read(reader);
        var frames = reader.readShort();
        var firstFrame = reader.readShort();
        reader.skip(4);
        var reflectivity = Vector3.read(reader);
        reader.skip(4);
        var bumpmapScale = reader.readFloat();
        var highResImageFormat = VtfImageFormat.read(reader);
        var mipmapCount = reader.readByte();
        var lowResImageFormat = VtfImageFormat.read(reader);
        var lowResImageWidth = reader.readByte();
        var lowResImageHeight = reader.readByte();

        short depth = 1;
        if (minorVersion >= 2) {
            depth = reader.readShort();
        }

        var numResources = 0;
        if (minorVersion >= 3) {
            reader.expectZeros(3);
            numResources = reader.readInt();
            reader.expectZeros(8);
        }

        return new VtfHeader(
            majorVersion,
            minorVersion,
            headerSize,
            width,
            height,
            flags,
            frames,
            firstFrame,
            reflectivity,
            bumpmapScale,
            highResImageFormat,
            mipmapCount,
            lowResImageFormat,
            lowResImageWidth,
            lowResImageHeight,
            depth,
            numResources
        );
    }
}

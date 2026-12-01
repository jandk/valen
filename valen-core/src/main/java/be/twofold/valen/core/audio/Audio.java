package be.twofold.valen.core.audio;

import wtf.reversed.toolbox.collect.*;
import wtf.reversed.toolbox.util.*;

/**
 * Represents a piece of audio
 *
 * @param codec      The codec specifying the audio decoding method.
 * @param sampleRate The number of samples of audio carried per second, expressed in Hz. Must be positive.
 * @param layout     The layout of the audio, what every channel is for.
 * @param frameCount The total number of audio frames in the data. Must be non-negative.
 * @param data       The raw binary data of the audio stream. Cannot be null.
 */
public record Audio(
    AudioCodec codec,
    int sampleRate,
    AudioChannelLayout layout,
    int frameCount,
    Bytes data,
    AudioCodecInfo info
) {
    public Audio {
        Check.nonNull(codec, "codec");
        Check.positive(sampleRate, "sampleRate");
        Check.nonNull(layout, "layout");
        Check.nonNegative(frameCount, "frameCount");
        Check.nonNull(data, "data");
    }

    public Audio(AudioCodec codec, int sampleRate, AudioChannelLayout layout, int frameCount, Bytes data) {
        this(codec, sampleRate, layout, frameCount, data, new AudioCodecInfo.None());
    }

    public int channelCount() {
        return layout.count();
    }

    public float duration() {
        return (float) frameCount / (float) sampleRate;
    }
}

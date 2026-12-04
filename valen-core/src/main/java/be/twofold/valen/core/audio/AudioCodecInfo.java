package be.twofold.valen.core.audio;

import wtf.reversed.toolbox.collect.*;

public sealed interface AudioCodecInfo {
    record None() implements AudioCodecInfo {
    }

    record MsAdpcm(
        int blockAlign,
        int samplesPerBlock,
        Shorts coefficients
    ) implements AudioCodecInfo {
    }

    /**
     * Wwise likes to use the standard wav order, and go against the spec.
     * So we mark it as such, then invert it in the OggDecoder when this flag is set.
     */
    record WaveOrderVorbis() implements AudioCodecInfo {
    }
}

package be.twofold.valen.ui.component.audioviewer;

import be.twofold.valen.core.audio.*;
import wtf.reversed.toolbox.collect.*;

import java.util.*;

final class Downmix {
    private static final float UNIT = 1.0f;

    // -3dB ladder
    private static final float M3DB = 0.7071067811865476f; // Math.pow(2, -0.5)
    private static final float M6DB = 0.5f;                // Math.pow(2, -1.0)
    private static final float M9DB = 0.3535533905932738f; // Math.pow(2, -1.5)

    // equal spread
    private static final float S1_2 = 0.7071067811865476f; // Math.sqrt(1.0 / 2.0)

    private static final float[][] TO_MONO = {
        {M3DB}, // FRONT_LEFT
        {M3DB}, // FRONT_RIGHT
        {UNIT}, // FRONT_CENTER
        {0.0f}, // LOW_FREQUENCY, not mixed
        {M6DB}, // BACK_LEFT
        {M6DB}, // BACK_RIGHT
        {0.0f}, // FRONT_LEFT_OF_CENTER, unused
        {0.0f}, // FRONT_RIGHT_OF_CENTER, unused
        {M6DB}, // BACK_CENTER
        {M6DB}, // SIDE_LEFT
        {M6DB}, // SIDE_RIGHT
        {UNIT}, // TOP_CENTER
        {M6DB}, // TOP_FRONT_LEFT
        {M3DB}, // TOP_FRONT_CENTER
        {M6DB}, // TOP_FRONT_RIGHT
        {M9DB}, // TOP_BACK_LEFT
        {0.0f}, // TOP_BACK_CENTER
        {M9DB}, // TOP_BACK_RIGHT
    };

    private static final float[][] TO_STEREO = {
        {UNIT, 0.0f}, // FRONT_LEFT
        {0.0f, UNIT}, // FRONT_RIGHT
        {M3DB, M3DB}, // FRONT_CENTER
        {0.0f, 0.0f}, // LOW_FREQUENCY, not mixed
        {M3DB, 0.0f}, // BACK_LEFT
        {0.0f, M3DB}, // BACK_RIGHT
        {0.0f, 0.0f}, // FRONT_LEFT_OF_CENTER, unused
        {0.0f, 0.0f}, // FRONT_RIGHT_OF_CENTER, unused
        {M3DB, M3DB}, // BACK_CENTER
        {M3DB, 0.0f}, // SIDE_LEFT
        {0.0f, M3DB}, // SIDE_RIGHT
        {S1_2, S1_2}, // TOP_CENTER
        {M3DB, 0.0f}, // TOP_FRONT_LEFT
        {M6DB, M6DB}, // TOP_FRONT_CENTER
        {0.0f, M3DB}, // TOP_FRONT_RIGHT
        {M6DB, 0.0f}, // TOP_BACK_LEFT
        {0.0f, 0.0f}, // TOP_BACK_CENTER
        {0.0f, M6DB}, // TOP_BACK_RIGHT
    };

    static Audio downmix(Audio source, int outputs) {
        if (source.codec() != AudioCodec.PCM_S16_LE) {
            throw new UnsupportedOperationException("Unsupported codec: " + source.codec());
        }

        var gains = switch (source.layout()) {
            case AudioChannelLayout.Speakers speakers -> speakerGains(speakers, outputs);
            case AudioChannelLayout.Ambisonic ambisonic -> ambisonicGains(ambisonic.count(), outputs);
            case AudioChannelLayout.Anonymous anonymous -> anonymousGains(anonymous.count(), outputs);
        };

        return new Audio(
            source.codec(),
            source.sampleRate(),
            outputs == 1 ? AudioChannelLayout.Speakers.MONO : AudioChannelLayout.Speakers.STEREO,
            source.frameCount(),
            mix(source, gains)
        );
    }

    private static float[][] speakerGains(AudioChannelLayout.Speakers speakers, int outputs) {
        var table = outputs == 1 ? TO_MONO : TO_STEREO;
        var gains = new float[speakers.count()][];
        for (int c = 0; c < speakers.count(); c++) {
            gains[c] = table[speakers.channels().get(c).ordinal()];
        }
        return gains;
    }

    private static float[][] ambisonicGains(int count, int outputs) {
        var gains = new float[count][outputs];
        if (outputs == 1) {
            gains[0][0] = UNIT;
        } else {
            gains[0] = new float[]{M6DB, +M6DB}; // L = 0.5 * (W + Y)
            gains[1] = new float[]{M6DB, -M6DB}; // R = 0.5 * (W - Y)
        }
        return gains;
    }

    private static float[][] anonymousGains(int count, int outputs) {
        var gains = new float[count][outputs];
        gains[0][0] = UNIT;
        if (outputs == 2 && count > 1) {
            gains[1][1] = UNIT;
        }
        return gains;
    }

    private static Bytes mix(Audio source, float[][] gains) {
        var inputs = gains.length;
        var outputs = gains[0].length;
        var src = source.data().asShorts();
        var dst = Shorts.allocate(source.frameCount() * outputs);

        var sums = new float[outputs];
        for (int f = 0, lim = source.frameCount(); f < lim; f++) {
            Arrays.fill(sums, 0.0f);
            for (int i = 0; i < inputs; i++) {
                int sample = src.get(f * inputs + i);
                for (int o = 0; o < outputs; o++) {
                    sums[o] += sample * gains[i][o];
                }
            }
            for (int o = 0; o < outputs; o++) {
                dst.set(f * outputs + o, (short) packSample(sums[o]));
            }
        }

        return dst.asBytes();
    }

    private static int packSample(float sample) {
        int s = (int) (sample + Math.copySign(0.5f, sample));
        return Math.clamp(s, Short.MIN_VALUE, Short.MAX_VALUE);
    }
}

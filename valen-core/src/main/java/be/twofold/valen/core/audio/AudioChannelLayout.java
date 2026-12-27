package be.twofold.valen.core.audio;

import wtf.reversed.toolbox.util.*;

import java.util.*;
import java.util.stream.*;

public sealed interface AudioChannelLayout {

    int count();

    List<String> labels();

    record Speakers(
        List<AudioChannel> channels
    ) implements AudioChannelLayout {
        private static final List<AudioChannel> VALUES = List.of(AudioChannel.values());
        private static final int MAX = VALUES.size();

        public static final Speakers MONO = new Speakers(List.of(AudioChannel.FRONT_CENTER));
        public static final Speakers STEREO = new Speakers(List.of(AudioChannel.FRONT_LEFT, AudioChannel.FRONT_RIGHT));

        public Speakers {
            Check.argument(channels.size() <= MAX,
                () -> "AudioChannelLayout.Speakers must have at most " + MAX + " channels");
            Check.argument(Set.copyOf(channels).size() == channels.size(),
                "AudioChannelLayout.Speakers must have unique channels");
            channels = List.copyOf(channels);
        }

        @Override
        public int count() {
            return channels.size();
        }

        @Override
        public List<String> labels() {
            return channels.stream()
                .map(AudioChannel::shortName)
                .toList();
        }

        public static Speakers fromMask(int mask, int count) {
            if (Integer.bitCount(mask) == count && mask >>> VALUES.size() == 0) {
                return new Speakers(IntStream.range(0, VALUES.size())
                    .filter(i -> (mask & (1 << i)) != 0)
                    .mapToObj(VALUES::get)
                    .toList());
            }
            if (count == 1) {
                return MONO;
            }
            if (count > VALUES.size()) {
                throw new UnsupportedOperationException("Unsupported channel count: " + count);
            }
            return new Speakers(VALUES.subList(0, count));
        }
    }

    record Ambisonic(
        int order
    ) implements AudioChannelLayout {
        private static final List<String> LABELS = List.of("W", "Y", "Z", "X", "V", "T", "R", "S", "U");

        public Ambisonic {
            Check.argument(order >= 1 && order <= 5,
                "AudioChannelLayout.Ambisonic order must be between 1 and 5");
        }

        @Override
        public int count() {
            return (order + 1) * (order + 1);
        }

        @Override
        public List<String> labels() {
            var labels = new ArrayList<String>(count());
            for (int i = 0; i < count(); i++) {
                labels.add(i < LABELS.size() ? LABELS.get(i) : "ACN " + i);
            }
            return labels;
        }
    }

    record Anonymous(
        int count
    ) implements AudioChannelLayout {
        public Anonymous {
            Check.positive(count, "count");
        }

        @Override
        public List<String> labels() {
            var labels = new ArrayList<String>(count());
            for (int i = 0; i < count; i++) {
                labels.add("Ch " + (i + 1));
            }
            return labels;
        }
    }
}

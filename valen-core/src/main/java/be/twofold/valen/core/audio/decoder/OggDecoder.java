package be.twofold.valen.core.audio.decoder;

import be.twofold.tinyaudio.ogg.*;
import be.twofold.valen.core.audio.*;
import wtf.reversed.toolbox.collect.*;

import java.io.*;
import java.util.stream.*;

public abstract class OggDecoder implements AudioDecoder {
    private static final int BLOCK_SIZE = 4096;

    // Standard vorbis order from Vorbis I spec, section 4.3.9
    private static final int[][] VORBIS_ORDER = {
        null,
        {0},
        {0, 1},
        {0, 2, 1},
        {0, 1, 2, 3},
        {0, 2, 1, 3, 4},
        {0, 2, 1, 5, 3, 4},
        {0, 2, 1, 6, 5, 3, 4},
        {0, 2, 1, 7, 5, 6, 3, 4},
    };

    @Override
    public final Audio decode(Audio audio) throws IOException {
        var head = audio.data().slice(0, 64).toArray();
        try (var decoder = new OggAudioDecoderProvider()
            .open(head, audio.data().asInputStream())
            .orElseThrow(() -> new IOException("No decoder found for " + audio.codec()))) {

            var channelCount = decoder.info().channels();
            if (audio.channelCount() != channelCount) {
                throw new IOException("Channel count mismatch: stream has " + channelCount + ", labels have " + audio.channelCount());
            }

            // As tinyaudio now returns wav order, we only have to undo the vorbis order in the case of wwise.
            // We use these slots as the destination offset for the interleaved data, which undoes the vorbis order.
            var slots = audio.info() instanceof AudioCodecInfo.WaveOrderVorbis
                ? undoVorbisOrder(channelCount)
                : IntStream.range(0, channelCount).toArray();
            var data = decodeInterleaved(decoder, slots, audio.frameCount());

            return new Audio(
                AudioCodec.PCM_S16_LE,
                audio.sampleRate(),
                audio.layout(),
                audio.frameCount(),
                data
            );
        }
    }

    private int[] undoVorbisOrder(int count) {
        return count < VORBIS_ORDER.length
            ? VORBIS_ORDER[count]
            : IntStream.range(0, count).toArray();
    }

    private Bytes decodeInterleaved(
        be.twofold.tinyaudio.core.AudioDecoder decoder,
        int[] slots,
        int frameCount
    ) throws IOException {
        var channelCount = slots.length;
        var stride = channelCount * Short.BYTES;
        var data = Bytes.allocate(frameCount * stride);
        var pcm = new short[channelCount][BLOCK_SIZE];

        var frames = 0;
        while (frames < frameCount) {
            var read = decoder.read(pcm, 0, Math.min(BLOCK_SIZE, frameCount - frames));
            if (read <= 0) {
                break;
            }

            var offset = frames * stride;
            for (var c = 0; c < channelCount; c++) {
                var channel = pcm[c];
                for (int i = 0, o = offset + slots[c] * Short.BYTES; i < read; i++, o += stride) {
                    data.setShort(o, channel[i]);
                }
            }
            frames += read;
        }
        return data;
    }
}

package be.twofold.valen.ui.component.audioviewer;

import be.twofold.valen.core.audio.*;
import be.twofold.valen.core.game.*;
import be.twofold.valen.core.util.*;
import be.twofold.valen.ui.common.*;
import be.twofold.valen.ui.component.*;

import javax.sound.sampled.*;
import java.io.*;
import java.util.*;

public final class AudioPresenter extends AbstractPresenter<AudioView> implements AudioView.Listener, Viewer {
    private Clip clip;
    private boolean playing;

    public AudioPresenter(AudioView view) {
        super(view);
        view.setListener(this);
    }

    @Override
    public boolean canPreview(AssetType type) {
        return type == AssetType.AUDIO;
    }

    @Override
    public Object decode(Object data) {
        if (!(data instanceof Audio audio)) {
            return null;
        }

        var status = describe(audio);
        try {
            return AudioDecoder.toPcm(audio)
                .map(value -> AudioPayload.decoded(value, status))
                .orElseGet(() -> AudioPayload.undecoded(audio, status));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public void display(Object payload) {
        resetClip();

        if (!(payload instanceof AudioPayload audioPayload)) {
            clear(null);
            return;
        }

        if (audioPayload.pcmAudio() != null) {
            int playbackChannels = channelsFor(audioPayload.pcmAudio().layout());
            var audio = Downmix.downmix(audioPayload.pcmAudio(), playbackChannels);
            var format = new AudioFormat(audio.sampleRate(), 16, playbackChannels, true, false);
            try {
                var newClip = (Clip) AudioSystem.getLine(new DataLine.Info(Clip.class, format));
                newClip.open(new AudioInputStream(audio.data().asInputStream(), format, audio.frameCount()));
                clip = newClip; // if it fails on open, it's still null
            } catch (LineUnavailableException | IOException e) {
                clear("Error: " + Throwables.getMessage(e));
                return;
            }
        }

        show(audioPayload.waveform(), audioPayload.status(), audioPayload.message(), audioPayload.duration());
    }

    private int channelsFor(AudioChannelLayout layout) {
        return switch (layout) {
            case AudioChannelLayout.Speakers speakers -> {
                var channels = new ArrayList<>(speakers.channels());
                channels.remove(AudioChannel.LOW_FREQUENCY);
                yield channels.equals(AudioChannelLayout.Speakers.MONO.channels()) ? 1 : 2;
            }
            case AudioChannelLayout.Ambisonic _ -> 2;
            case AudioChannelLayout.Anonymous anonymous -> anonymous.count() == 1 ? 1 : 2;
        };
    }

    private void clear(String message) {
        show(null, null, message, 0);
    }

    private void show(Waveform waveform, String status, String message, double duration) {
        getView().setWaveform(waveform);
        getView().setStatus(status);
        getView().setMessage(message);
        getView().setDuration(duration);
        getView().setPosition(0);
        getView().setPlayable(clip != null);
    }

    @Override
    public void onPlayPause() {
        if (clip == null) {
            return;
        }
        if (playing) {
            clip.stop();
            setPlaying(false);
        } else {
            if (atEnd()) {
                clip.setFramePosition(0);
                updatePosition();
            }
            clip.start();
            setPlaying(true);
        }
    }

    @Override
    public void onSeek(double position) {
        if (clip == null) {
            return;
        }
        clip.setFramePosition((int) (clip.getFrameLength() * position + 0.5));
        updatePosition();
    }

    @Override
    public void onTick() {
        if (clip == null) {
            return;
        }
        if (atEnd()) {
            clip.stop();
            clip.setFramePosition(0);
            getView().setPosition(0);
            setPlaying(false);
        } else {
            updatePosition();
        }
    }

    private void updatePosition() {
        int pos = clip.getFramePosition();
        int len = clip.getFrameLength();
        getView().setPosition(len == 0 ? 0 : (double) pos / len);
    }

    private boolean atEnd() {
        return clip.getFramePosition() >= clip.getFrameLength();
    }

    private String describe(Audio audio) {
        var channels = channelNames(audio.layout());

        return audio.sampleRate() + " Hz" + Constants.TS_DASH +
            channels + Constants.TS_DASH +
            audio.codec();
    }

    private String channelNames(AudioChannelLayout layout) {
        return switch (layout) {
            case AudioChannelLayout.Speakers s when s.equals(AudioChannelLayout.Speakers.MONO) -> "mono";
            case AudioChannelLayout.Speakers s when s.equals(AudioChannelLayout.Speakers.STEREO) -> "stereo";
            case AudioChannelLayout.Speakers s -> String.join(Constants.TS + "+" + Constants.TS, s.labels());
            case AudioChannelLayout.Ambisonic a -> "ambisonic (order " + a.order() + ")";
            case AudioChannelLayout.Anonymous a -> a.count() + " channels";
        };
    }

    private void resetClip() {
        if (clip != null) {
            clip.stop();
            clip.close();
            clip = null;
        }
        setPlaying(false);
    }

    private void setPlaying(boolean playing) {
        this.playing = playing;
        getView().setPlaying(playing);
    }
}

package cbsp.lab10;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;

final class WavIO {
    private static final AudioFormat FORMAT = new AudioFormat(48_000, 16, 1, true, false);

    private WavIO() { }

    static short[] read(Path path) throws IOException, UnsupportedAudioFileException {
        if (!AudioSystem.getAudioFileFormat(path.toFile()).getType().equals(AudioFileFormat.Type.WAVE)) {
            throw new UnsupportedAudioFileException("Expected a WAV file: " + path);
        }

        try (AudioInputStream input = AudioSystem.getAudioInputStream(path.toFile())) {
            AudioFormat format = input.getFormat();
            if (!FORMAT.matches(format) || format.getFrameRate() != FORMAT.getFrameRate()) {
                throw new UnsupportedAudioFileException("Expected 48 kHz mono signed 16-bit PCM WAV: " + path);
            }

            byte[] pcm = input.readAllBytes();
            if (pcm.length % Short.BYTES != 0 || pcm.length / Short.BYTES != input.getFrameLength()) {
                throw new IOException("Incomplete PCM data: " + path);
            }
            short[] samples = new short[pcm.length / Short.BYTES];
            ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
            return samples;
        }
    }

    static void write(Path path, short[] samples) throws IOException {
        byte[] pcm = new byte[Math.multiplyExact(samples.length, Short.BYTES)];
        ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().put(samples);
        Files.createDirectories(path.toAbsolutePath().getParent());
        try (AudioInputStream output = new AudioInputStream(new ByteArrayInputStream(pcm), FORMAT, samples.length)) {
            AudioSystem.write(output, AudioFileFormat.Type.WAVE, path.toFile());
        }
    }
}

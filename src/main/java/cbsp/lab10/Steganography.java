package cbsp.lab10;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

final class Steganography {
    private static final byte[] MARKER = {'C', 'B', '1', '0'};
    static final int HEADER_BYTES = 8;
    static final int HEADER_SAMPLES = HEADER_BYTES * Byte.SIZE;

    private Steganography() { }

    static int readLsb(short sample) {
        // TODO (Task 1): read bit 0 from a signed sample.
        throw new UnsupportedOperationException("TODO (Task 1): read bit 0 from a signed sample.");
    }

    static short writeLsb(short sample, int bit) {
        // TODO (Task 1): replace bit 0 with the supplied bit (0 or 1).
        throw new UnsupportedOperationException("TODO (Task 1): replace bit 0 with the supplied bit (0 or 1).");
    }

    static int payloadCapacity(int sampleCount) {
        // TODO (Task 2): return available payload bytes, or -1 if the header cannot fit.
        throw new UnsupportedOperationException("TODO (Task 2): return available payload bytes, or -1 if the header cannot fit.");
    }

    static long requiredSamples(int payloadBytes) {
        // TODO (Task 2): count the samples needed for the header and payload.
        throw new UnsupportedOperationException("TODO (Task 2): count the samples needed for the header and payload.");
    }

    static byte[] header(int payloadBytes) {
        // TODO (Task 2): assemble the CB10 marker and big-endian byte count.
        throw new UnsupportedOperationException("TODO (Task 2): assemble the CB10 marker and big-endian byte count.");
    }

    static short[] embedText(short[] cover, String text) {
        return embed(cover, text.getBytes(StandardCharsets.UTF_8));
    }

    static short[] embed(short[] cover, byte[] payload) {
        // TODO (Task 3): check capacity, then embed the header and payload in a copy.
        throw new UnsupportedOperationException("TODO (Task 3): check capacity, then embed the header and payload in a copy.");
    }

    private static void writeBytes(short[] samples, int fromSample, byte[] bytes) {
        // TODO (Task 3): write one bit per sample, starting at bit 7 of each byte.
        throw new UnsupportedOperationException("TODO (Task 3): write one bit per sample, starting at bit 7 of each byte.");
    }

    static String extractText(short[] stego) throws CharacterCodingException {
        return decodeUtf8(extract(stego));
    }

    static byte[] extract(short[] stego) {
        // TODO (Task 4): validate the header and declared length, then read the payload.
        throw new UnsupportedOperationException("TODO (Task 4): validate the header and declared length, then read the payload.");
    }

    private static byte[] readBytes(short[] samples, int fromSample, int byteCount) {
        // TODO (Task 4): rebuild each byte from eight consecutive sample LSBs.
        throw new UnsupportedOperationException("TODO (Task 4): rebuild each byte from eight consecutive sample LSBs.");
    }

    static String decodeUtf8(byte[] payload) throws CharacterCodingException {
        // TODO (Task 4): decode UTF-8 and report malformed input.
        throw new UnsupportedOperationException("TODO (Task 4): decode UTF-8 and report malformed input.");
    }
}

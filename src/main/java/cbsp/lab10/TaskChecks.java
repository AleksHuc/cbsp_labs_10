package cbsp.lab10;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HexFormat;
import javax.crypto.AEADBadTagException;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

final class TaskChecks {
    private TaskChecks() { }

    static void run(int task) throws Exception {
        switch (task) {
            case 1 -> checkBits();
            case 2 -> checkCapacity();
            case 3 -> checkEmbedding();
            case 4 -> checkExtraction();
            case 5 -> checkComparison();
            case 6 -> checkTrimming();
            case 7 -> checkPairs();
            case 8 -> checkProtection();
            default -> throw new IllegalArgumentException("Unknown task " + task);
        }
        System.out.printf("Task %d passed.%n", task);
    }

    private static void checkBits() {
        short[] input = {1000, 1001, -1000, -1001, Short.MIN_VALUE, Short.MAX_VALUE};
        int[] bits = {1, 1, 0, 0, 1, 0};
        short[] expected = {1001, 1001, -1000, -1002, -32767, 32766};
        expect(Steganography.readLsb((short) -1001) == 1, "The LSB of -1001 is 1");
        for (int i = 0; i < input.length; i++) {
            short written = Steganography.writeLsb(input[i], bits[i]);
            expect(written == expected[i], "Unexpected PCM value for sample " + input[i]);
            expect(Steganography.readLsb(written) == bits[i], "Unexpected bit at index " + i);
        }
    }

    private static void checkCapacity() {
        expect(Steganography.payloadCapacity(63) == -1, "A header needs 64 samples");
        expect(Steganography.payloadCapacity(64) == 0, "64 samples fit an empty message only");
        expect(Steganography.payloadCapacity(79) == 1, "The final partial byte is unavailable");
        expect(Steganography.payloadCapacity(80) == 2, "80 samples fit the header and two bytes");
        expect(Steganography.payloadCapacity(48_000) == 5_992, "Unexpected capacity for 1 second");
        expect(Steganography.payloadCapacity(240_000) == 29_992, "Unexpected capacity for 5 seconds");
        expect(Steganography.requiredSamples(0) == 64, "Unexpected size for an empty message");
        expect(Steganography.requiredSamples(2) == 80, "Unexpected size for č");
        expect(Steganography.requiredSamples(Integer.MAX_VALUE) == 17_179_869_240L,
                "Sample counts should use long arithmetic");
        expect(Arrays.equals(Steganography.header(0x0102_0304), HexFormat.of().parseHex("4342313001020304")),
                "Expected CB10 and a big-endian byte count");
    }

    private static void checkEmbedding() throws Exception {
        short[] cover = new short[83];
        Arrays.fill(cover, (short) -1001);
        short[] stego = Steganography.embedText(cover, "č");
        String expectedBits = "01000011010000100011000100110000"
                + "00000000000000000000000000000010"
                + "1100010010001101";
        expect(stego.length == cover.length, "Embedding should preserve the sample count");
        for (int i = 0; i < expectedBits.length(); i++) {
            short value = expectedBits.charAt(i) == '0' ? (short) -1002 : (short) -1001;
            expect(stego[i] == value, "Incorrect signed PCM value at sample " + (i + 1));
        }
        for (int i = expectedBits.length(); i < stego.length; i++) {
            expect(stego[i] == -1001, "Samples after the payload should stay unchanged");
        }
        for (short sample : cover) {
            expect(sample == -1001, "Embedding should preserve the input array");
        }
        expect(Steganography.embedText(new short[64], "").length == 64, "An empty message fits exactly");
        expect(Steganography.embedText(new short[80], "č").length == 80, "Two bytes fit exactly");
        expectThrows(IllegalArgumentException.class, () -> Steganography.embedText(new short[72], "č"));
        expectThrows(IllegalArgumentException.class, () -> Steganography.embedText(new short[63], ""));
    }

    private static void checkExtraction() throws Exception {
        expect(Main.DEMO_TEXT.equals(Steganography.extractText(WavIO.read(Main.STEGO))),
                "Unexpected text in the recording from the slides");
        expect("č".equals(Steganography.extractText(fixture("4342313000000002c48d"))), "Expected č");
        expect("".equals(Steganography.extractText(fixture("4342313000000000"))), "Expected empty UTF-8");

        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(new short[63]));
        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(fixture("0042313000000000")));
        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(fixture("4342313000000002c4")));
        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(fixture("43423130ffffffff")));
        expectThrows(CharacterCodingException.class, () -> Steganography.extractText(fixture("4342313000000001c4")));
    }

    private static void checkComparison() throws Exception {
        short[] cover = WavIO.read(Main.COVER);
        short[] stego = WavIO.read(Main.STEGO);
        expect(cover.length == 240_000 && stego.length == 240_000, "Expected 240,000 samples in both files");
        SampleAnalysis.Comparison observed = SampleAnalysis.compare(cover, stego);
        expect(observed.changedSamples() == 133, "Expected 133 changed samples");
        expect(observed.maxAbsoluteDifference() == 1, "Expected a maximum change of one PCM step");
        expect(Arrays.equals(cover, 264, cover.length, stego, 264, stego.length),
                "Samples after the message should be identical");

        SampleAnalysis.Comparison extremes =
                SampleAnalysis.compare(new short[]{Short.MIN_VALUE}, new short[]{Short.MAX_VALUE});
        expect(extremes.maxAbsoluteDifference() == 65_535, "Subtraction must keep the full range of differences");
        expectThrows(IllegalArgumentException.class, () -> SampleAnalysis.compare(new short[1], new short[2]));
    }

    private static void checkTrimming() throws Exception {
        short[] stego = WavIO.read(Main.STEGO);
        short[] cutAfter = SampleAnalysis.trim(stego, 0, 264);
        expect(cutAfter.length == 264, "Trimming should keep exactly the requested samples");
        expect(Main.DEMO_TEXT.equals(Steganography.extractText(stego.clone())), "A copy should preserve the text");
        expect(Main.DEMO_TEXT.equals(Steganography.extractText(cutAfter)), "A cut after the payload should preserve it");
        short[] cutFromStart = SampleAnalysis.trim(stego, 1, stego.length);
        expect(cutFromStart.length == stego.length - 1 && cutFromStart[0] == stego[1],
                "Trimming from the beginning should move the second sample to index zero");
        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(cutFromStart));
        expectThrows(IllegalArgumentException.class, () -> Steganography.extractText(SampleAnalysis.trim(stego, 0, 263)));
        expectThrows(IllegalArgumentException.class, () -> SampleAnalysis.trim(stego, 0, stego.length + 1));
    }

    private static void checkPairs() throws Exception {
        short[] samples = {1000, 1001, 1000, -1001, -1002, -1001, Short.MIN_VALUE, Short.MAX_VALUE, 1001};
        int[][] pairs = SampleAnalysis.pairCounts(samples, 8);
        expect(pairs.length == 32_768, "Signed 16-bit PCM has 32,768 adjacent LSB pairs");
        expect(Arrays.equals(pairs[16_884], new int[]{2, 1}), "Incorrect counts for (1000, 1001)");
        expect(Arrays.equals(pairs[15_883], new int[]{1, 2}), "Incorrect counts for (-1002, -1001)");
        expect(Arrays.equals(pairs[0], new int[]{1, 0}), "Incorrect counts at the lower PCM limit");
        expect(Arrays.equals(pairs[pairs.length - 1], new int[]{0, 1}), "Incorrect counts at the upper PCM limit");
        expect(Arrays.stream(pairs).mapToInt(pair -> pair[0] + pair[1]).sum() == 8,
                "Each sample in the prefix should appear exactly once");
        expect(SampleAnalysis.pairCounts(samples, samples.length)[16_884][1] == 2,
                "The full-recording count should include the last sample");
        expectThrows(IllegalArgumentException.class, () -> SampleAnalysis.pairCounts(samples, samples.length + 1));
    }

    private static void checkProtection() throws Exception {
        SecretKey key = new SecretKeySpec(new byte[16], "AES");
        byte[] otherKey = new byte[16];
        otherKey[0] = 1;
        SecretKey wrongKey = new SecretKeySpec(otherKey, "AES");
        byte[] knownPayload = HexFormat.of().parseHex("00000000000000000000000058e2fccefa7e3061367f1d57a4e7455a");
        expect("".equals(PayloadProtection.recover(knownPayload, key)),
                "The known AES-GCM example should decode as an empty message");

        byte[] payload = PayloadProtection.protect(Main.DEMO_TEXT, key);
        int textBytes = Main.DEMO_TEXT.getBytes(StandardCharsets.UTF_8).length;
        expect(payload.length == 12 + textBytes + 16, "Expected the nonce, ciphertext and authentication tag");
        byte[] second = PayloadProtection.protect(Main.DEMO_TEXT, key);
        expect(!Arrays.equals(payload, 0, 12, second, 0, 12), "Each encryption should generate a fresh nonce");

        short[] stego = Steganography.embed(new short[8 * (8 + payload.length)], payload);
        byte[] extracted = Steganography.extract(stego);
        expect(Arrays.equals(payload, extracted), "LSB embedding should preserve the binary payload");
        expect(Main.DEMO_TEXT.equals(PayloadProtection.recover(extracted, key)),
                "The extracted payload should recover the original Unicode text");
        expectThrows(AEADBadTagException.class, () -> PayloadProtection.recover(extracted, wrongKey));
        int firstCiphertextSample = Steganography.HEADER_SAMPLES + 12 * Byte.SIZE;
        stego[firstCiphertextSample] ^= 1;
        expectThrows(AEADBadTagException.class, () -> PayloadProtection.recover(Steganography.extract(stego), key));
        expectThrows(IllegalArgumentException.class, () -> PayloadProtection.recover(new byte[27], key));

        short[] smallCover = new short[8 * (8 + textBytes)];
        Steganography.embedText(smallCover, Main.DEMO_TEXT);
        expectThrows(IllegalArgumentException.class, () -> Steganography.embed(smallCover, payload));
    }

    private static short[] fixture(String hex) {
        byte[] bytes = HexFormat.of().parseHex(hex);
        short[] samples = new short[bytes.length * Byte.SIZE];
        for (int i = 0; i < samples.length; i++) {
            samples[i] = (short) ((bytes[i / Byte.SIZE] >>> (7 - i % Byte.SIZE)) & 1);
        }
        return samples;
    }

    private static void expect(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Class<? extends Exception> type, CheckedAction action) throws Exception {
        try {
            action.run();
        } catch (Exception ex) {
            if (type.isInstance(ex)) {
                return;
            }
            throw ex;
        }
        throw new AssertionError("Expected " + type.getSimpleName());
    }

    @FunctionalInterface
    private interface CheckedAction {
        void run() throws Exception;
    }
}

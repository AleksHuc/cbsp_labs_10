package cbsp.lab10;

import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Comparator;
import java.util.stream.IntStream;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;

public final class Main {
    static final Path COVER = Path.of("media", "cover.wav");
    static final Path STEGO = Path.of("media", "stego.wav");
    static final String DEMO_TEXT = "Čas za zvok: č, š, ž.";
    private static final Path OUTPUT = Path.of("output");

    private static final String USAGE = """
            Usage
              --task1 through --task8  Run a demonstration.
              --check1 through --check8 Run an individual check.
              --task3 <cover.wav> <output.wav> "<text>"
                                       Embed your own message in a recording.
              --task4 <stego.wav>       Read the message from a recording.
              --help                   Show this list.""";

    private Main() { }

    public static void main(String[] args) throws Exception {
        if (args.length == 0 || (args.length == 1 && args[0].equals("--help"))) {
            System.out.println(USAGE);
            return;
        }
        if (args.length == 4 && args[0].equals("--task3")) {
            embedToFile(Path.of(args[1]), Path.of(args[2]), args[3]);
            return;
        }
        if (args.length == 2 && args[0].equals("--task4")) {
            System.out.println(Steganography.extractText(WavIO.read(Path.of(args[1]))));
            return;
        }
        if (args.length != 1 || !args[0].matches("--(task|check)[1-8]")) {
            throw new IllegalArgumentException(USAGE);
        }

        String command = args[0];
        int task = Character.digit(command.charAt(command.length() - 1), 10);
        if (command.startsWith("--check")) {
            TaskChecks.run(task);
            return;
        }
        switch (task) {
            case 1 -> demoBits();
            case 2 -> demoCapacity();
            case 3 -> embedToFile(COVER, OUTPUT.resolve("stego.wav"), DEMO_TEXT);
            case 4 -> System.out.println(Steganography.extractText(WavIO.read(STEGO)));
            case 5 -> demoComparison();
            case 6 -> demoTrimming();
            case 7 -> demoPairs();
            case 8 -> demoProtection();
            default -> throw new IllegalArgumentException(USAGE);
        }
    }

    private static void demoBits() {
        short[] cover = {1000, 1001, -1000, -1001};
        int[] bits = {1, 1, 0, 0};
        System.out.println("Cover  Bit  Stego  Recovered  Difference");
        for (int i = 0; i < cover.length; i++) {
            short stego = Steganography.writeLsb(cover[i], bits[i]);
            System.out.printf("%5d  %3d  %5d  %9d  %+10d%n",
                    cover[i], bits[i], stego, Steganography.readLsb(stego), stego - cover[i]);
        }
    }

    private static void demoCapacity() throws Exception {
        int samples = WavIO.read(COVER).length;
        int bytes = "č".getBytes(StandardCharsets.UTF_8).length;
        System.out.printf("The cover has %d samples and room for %d payload bytes.%n",
                samples, Steganography.payloadCapacity(samples));
        System.out.printf("The text č needs %d payload bytes and %d samples including the header.%n",
                bytes, Steganography.requiredSamples(bytes));
    }

    private static void embedToFile(Path input, Path output, String text) throws Exception {
        if (input.toAbsolutePath().normalize().equals(output.toAbsolutePath().normalize())
                || (Files.exists(output) && Files.isSameFile(input, output))) {
            throw new IllegalArgumentException("Choose a different output path to preserve the input WAV.");
        }
        WavIO.write(output, Steganography.embedText(WavIO.read(input), text));
        System.out.println("Wrote " + output);
    }

    private static void demoComparison() throws Exception {
        short[] cover = WavIO.read(COVER);
        short[] stego = WavIO.read(STEGO);
        SampleAnalysis.Comparison comparison = SampleAnalysis.compare(cover, stego);
        int used = messageSamples(stego);
        System.out.printf("%d of %d samples carry the header and payload.%n", used, stego.length);
        System.out.printf("Changed samples: %d; largest absolute change: %d PCM step(s).%n",
                comparison.changedSamples(), comparison.maxAbsoluteDifference());
        System.out.println("Sample   Cover   Stego   Difference");
        for (int i = 0; i < 24; i++) {
            System.out.printf("%6d   %5d   %5d   %+10d%n", i + 1, cover[i], stego[i], stego[i] - cover[i]);
        }
    }

    private static void demoTrimming() throws Exception {
        short[] stego = WavIO.read(STEGO);
        int used = messageSamples(stego);
        Files.createDirectories(OUTPUT);
        Path copy = Files.copy(STEGO, OUTPUT.resolve("copy.wav"), StandardCopyOption.REPLACE_EXISTING);
        Path trimStart = OUTPUT.resolve("trim-start.wav");
        Path trimEnd = OUTPUT.resolve("trim-end.wav");
        WavIO.write(trimStart, SampleAnalysis.trim(stego, 1, stego.length));
        WavIO.write(trimEnd, SampleAnalysis.trim(stego, 0, used));

        reportRecovery(copy);
        reportRecovery(trimStart);
        reportRecovery(trimEnd);
    }

    private static void reportRecovery(Path path) throws Exception {
        try {
            System.out.printf("%s → %s%n", path, Steganography.extractText(WavIO.read(path)));
        } catch (IllegalArgumentException | CharacterCodingException ex) {
            System.out.printf("%s → rejected (%s)%n", path, ex.getMessage());
        }
    }

    private static void demoPairs() throws Exception {
        short[] cover = WavIO.read(COVER);
        short[] stego = WavIO.read(STEGO);
        int used = messageSamples(stego);
        int[][] coverAll = SampleAnalysis.pairCounts(cover, cover.length);
        int[][] stegoAll = SampleAnalysis.pairCounts(stego, stego.length);
        int[][] coverPrefix = SampleAnalysis.pairCounts(cover, used);
        int[][] stegoPrefix = SampleAnalysis.pairCounts(stego, used);

        System.out.printf("Five most frequent cover pairs in the first %d samples.%n", used);
        System.out.println("PCM pair         Cover prefix  Stego prefix  Cover full   Stego full");
        IntStream.range(0, coverPrefix.length)
                .filter(pair -> coverPrefix[pair][0] + coverPrefix[pair][1] > 0)
                .boxed()
                .sorted(Comparator.comparingInt((Integer pair) -> coverPrefix[pair][0] + coverPrefix[pair][1])
                        .reversed())
                .limit(5)
                .forEach(pair -> {
                    int even = SampleAnalysis.evenValue(pair);
                    System.out.printf("(%5d,%5d)  %12s  %12s  %11s  %11s%n",
                            even, even + 1, Arrays.toString(coverPrefix[pair]), Arrays.toString(stegoPrefix[pair]),
                            Arrays.toString(coverAll[pair]), Arrays.toString(stegoAll[pair]));
                });
    }

    private static void demoProtection() throws Exception {
        KeyGenerator generator = KeyGenerator.getInstance("AES");
        generator.init(128);
        SecretKey key = generator.generateKey();
        byte[] payload = PayloadProtection.protect(DEMO_TEXT, key);
        Path output = OUTPUT.resolve("protected.wav");
        WavIO.write(output, Steganography.embed(WavIO.read(COVER), payload));
        byte[] extracted = Steganography.extract(WavIO.read(output));
        System.out.printf("Wrote %s with %d payload bytes (nonce, ciphertext and tag).%n", output, payload.length);
        System.out.println("Verified and decrypted: " + PayloadProtection.recover(extracted, key));
    }

    private static int messageSamples(short[] stego) {
        return Math.toIntExact(Steganography.requiredSamples(Steganography.extract(stego).length));
    }
}

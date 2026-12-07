# Lab 10 – Steganography in PCM Audio

Hide a UTF-8 message in the least significant bits of a PCM WAV recording and recover it from the resulting WAV. Then measure what changed, test whether the message survives audio edits, look for statistical traces, and protect the message with authenticated encryption. All eight tasks are required.

Complete the `TODO (Task N)` sections in order. Replace each `throw new UnsupportedOperationException(...)` at a TODO with your implementation. Keep the existing method signatures and use the supplied checks to verify your work.

## Setup and commands

Use **JDK 21 or later** and **Maven 3.9 or later**. Open the directory containing `pom.xml` as a Maven project. Run the commands from that directory.

```bash
mvn clean compile
mvn -q compile exec:java -Dexec.args=--help
```

The starter compiles and shows the help immediately. Each task's commands recompile your changes. `--checkN` runs the check for Task N and prints `Task N passed.` on success. A `TODO (Task N)` error identifies the first unfinished method reached by the command. Later tasks reuse methods from earlier tasks.

All commands work without an audio device. You can listen to the WAV files in any audio player. In IntelliJ, run `cbsp.lab10.Main` with the same program argument and set the working directory to the project root.

### TODO locations

| Task | File and methods |
| --- | --- |
| [1. Sample LSBs](#task-1--read-and-write-the-least-significant-bit) | [Steganography.java](src/main/java/cbsp/lab10/Steganography.java) · `readLsb`, `writeLsb` |
| [2. Header and capacity](#task-2--build-the-header-and-calculate-capacity) | `Steganography.java` · `payloadCapacity`, `requiredSamples`, `header` |
| [3. Embedding](#task-3--embed-text-in-a-wav-recording) | `Steganography.java` · `embed`, `writeBytes` |
| [4. Extraction and validation](#task-4--extract-and-validate-text) | `Steganography.java` · `readBytes`, `extract`, `decodeUtf8` |
| [5. Sample comparison](#task-5--compare-the-cover-and-stego-samples) | [SampleAnalysis.java](src/main/java/cbsp/lab10/SampleAnalysis.java) · `compare` |
| [6. Recovery after editing](#task-6--check-what-survives-audio-editing) | `SampleAnalysis.java` · `trim` |
| [7. LSB pair frequencies](#task-7--count-pairs-of-sample-values-that-differ-only-in-the-lsb) | `SampleAnalysis.java` · `pairCounts` |
| [8. AES-GCM](#task-8--protect-the-payload-with-aes-gcm) | [PayloadProtection.java](src/main/java/cbsp/lab10/PayloadProtection.java) · `protect`, `recover` |

### Recordings

| File | Contents |
| --- | --- |
| `media/cover.wav` | The original five-second recording from the Lab 10 slides. |
| `media/stego.wav` | The same recording carrying a 25-byte UTF-8 payload. |

Both files contain 240,000 samples of **48 kHz mono signed 16-bit little-endian PCM**, the format used throughout this lab. Each frame contains one sample. The supplied `WavIO` uses Java Sound to read samples from the WAV `data` chunk and write new WAV files. Optional chunks can appear before `data`, so its starting offset can vary. The supplied `Main` runs demonstrations and writes their generated WAV files to `output/` by default.

## Task 1 – Read and write the least significant bit

**Goal.** Change each signed PCM value by at most one step while writing one bit.

**Your work in `Steganography.java`.** Implement `readLsb` and `writeLsb`. Read bit 0 of the sample. To write a bit, replace bit 0 with the supplied 0 or 1 and preserve the other bits. In this WAV format, the low byte of each PCM sample appears first. Once the samples are loaded as signed 16-bit values, you can work directly with their bit 0.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check1
mvn -q compile exec:java -Dexec.args=--task1
```

Writing the bits `1 1 0 0` into `1000, 1001, −1000, −1001` should yield `1001, 1001, −1000, −1002`. Reading the four resulting LSBs recovers the original bits.

## Task 2 – Build the header and calculate capacity

**Goal.** Determine whether a recording has enough samples for a complete message and describe its length in the header.

**Your work in `Steganography.java`.** Implement `payloadCapacity`, `requiredSamples`, and `header`.

1. At one bit per sample, a recording with `N` samples holds `floor(N / 8)` complete bytes. Subtract eight bytes for the header. Return `-1` when fewer than 64 samples are available. With exactly 64 samples a valid empty message fits.
2. For a payload of `B` bytes, the header and payload need `8 × (8 + B)` samples. Use `long` arithmetic for the result.
3. Build the eight-byte header. The first four bytes are the ASCII marker `CB10` (`43 42 31 30` in hexadecimal). The next four hold the unsigned payload byte count, stored in big-endian order. The length excludes the header. `ByteBuffer` writes integers in big-endian order by default.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check2
mvn -q compile exec:java -Dexec.args=--task2
```

The five-second WAV has room for 29,992 payload bytes. The UTF-8 character `č` needs two payload bytes (`C4 8D`) and therefore 80 samples including the header.

## Task 3 – Embed text in a WAV recording

**Goal.** Write the complete message into sample LSBs, starting at sample 1.

**Your work in `Steganography.java`.** Implement `embed` and `writeBytes`. The supplied `embedText` converts the text to a UTF-8 byte array before calling `embed`.

1. Check that the header and payload fit. Throw `IllegalArgumentException` if either cannot fit.
2. Make a copy of the input sample array. Write the header from sample 1 (array index 0) and the payload from sample 65 (array index 64). Preserve the array length and all samples after the payload.
3. Write each message byte from bit 7 through bit 0, using one consecutive sample per bit. Use `writeLsb` from Task 1.

| Field for the message `č` | Bytes in hexadecimal | Sample numbers |
| --- | --- | --- |
| Marker | `43 42 31 30` | 1–32 |
| Payload length | `00 00 00 02` | 33–64 |
| Payload | `C4 8D` | 65–80 |

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check3
mvn -q compile exec:java -Dexec.args=--task3
```

The check verifies the expected sample values, preservation of the input, and the capacity limits. The demonstration writes `output/stego.wav`. Once Task 4 works, use it to recover the text from that file. To try your own message, run the following command.

```bash
mvn -q compile exec:java -Dexec.args='--task3 media/cover.wav output/custom.wav "Čas za zvok."'
```

## Task 4 – Extract and validate text

**Goal.** Recover well-formed UTF-8 using the stego WAV and the agreed message format.

**Your work in `Steganography.java`.** Implement `readBytes`, `extract`, and `decodeUtf8`.

1. In `readBytes`, read eight successive LSBs for each byte. Rebuild the byte in the same bit order used for embedding.
2. In `extract`, first check that the sample array contains at least 64 samples. Read the header and check for the exact `CB10` marker. Interpret the length field as unsigned, using `Integer.toUnsignedLong` after reading the four bytes. Compare the length against the available payload capacity before allocating or reading the payload. Reject a missing or invalid header or truncated payload with `IllegalArgumentException`.
3. In `decodeUtf8`, use a UTF-8 decoder that reports malformed UTF-8. Propagate its `CharacterCodingException` to the caller. A zero-byte payload is valid and decodes to an empty string.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check4
mvn -q compile exec:java -Dexec.args=--task4
```

The demonstration reads the supplied WAV and should recover `Čas za zvok: č, š, ž.`. To read the file created in Task 3, run the following command.

```bash
mvn -q compile exec:java -Dexec.args='--task4 output/stego.wav'
```

Changing a payload bit can turn one valid UTF-8 string into another. For example, `C4 8D` represents `č` and `C4 8C` represents `Č`. Both can pass the checks in this task.

## Task 5 – Compare the cover and stego samples

**Goal.** Measure how many samples changed and by how much.

**Your work in `SampleAnalysis.java`.** Implement `compare`. Check that the aligned recordings have equal lengths. Compute stego minus cover for each sample. Count nonzero differences and return the largest absolute difference. Use `int` for sample differences.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check5
mvn -q compile exec:java -Dexec.args=--task5
```

The header and payload use 264 of the 240,000 samples. Of those, 133 change by one step and 131 already carry the desired LSB. Every sample after the payload stays unchanged. The demonstration displays the first 24 samples so you can compare them with the plot on the slides. Listen to both WAVs in `media/` and compare your listening impression with the measurements.

## Task 6 – Check what survives audio editing

**Goal.** Determine how sample positions affect message recovery.

**Your work in `SampleAnalysis.java`.** Implement `trim`. Return a copy of the sample interval from `from` inclusive to `to` exclusive. Check that the interval is within the recording and that its endpoints are in order. The supplied demonstration uses this method to write two edited WAV files and tries to extract the message from each file it writes.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check6
mvn -q compile exec:java -Dexec.args=--task6
```

Record the outcome for `output/copy.wav`, `output/trim-start.wav`, and `output/trim-end.wav`. Explain why removing the first sample affects the header and why removing everything after sample 264 preserves the message.

Compare your results with the measurements on the slides. A FLAC round trip preserved all PCM samples and the text. An MP3 round trip at 128 kbit/s changed 143 of the 264 LSBs carrying the message and the marker check failed.

## Task 7 – Count pairs of sample values that differ only in the LSB

**Goal.** Compare a simple statistical trace in the cover and stego WAVs.

**Your work in `SampleAnalysis.java`.** Implement `pairCounts` for the first `sampleCount` samples of a recording. Validate the range of `sampleCount`. Return one row for each of the 32,768 pairs of signed 16-bit PCM values. Within each row, use column 0 for the even member and column 1 for the odd member. Begin with `(−32768, −32767)` and end with `(32766, 32767)`. Before computing the row and column, shift the signed sample range so it starts at zero.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check7
mvn -q compile exec:java -Dexec.args=--task7
```

The check verifies exact counts in a short constructed example. The demonstration prints counts for the five pairs that occur most often in the cover's first 264 samples, both in that prefix and across each full recording. Compare the two ranges. Explain why a short payload may have little effect on full-recording counts and how balanced pairs can arise in ordinary audio.

## Task 8 – Protect the payload with AES-GCM

**Goal.** Recover the text only after authenticating the encrypted payload.

**Your work in `PayloadProtection.java`.** Implement `protect` and `recover`. Both methods receive the shared AES key. Use the supplied `AES/GCM/NoPadding` transformation. The JDK provider defaults used in this lab produce a 12-byte nonce and a 128-bit authentication tag.

1. Initialize the cipher with `cipher.init(Cipher.ENCRYPT_MODE, key)`. Read the generated nonce with `cipher.getIV()` and encrypt the UTF-8 bytes. The GCM cipher appends the tag to the ciphertext returned by `doFinal`.
2. Return one byte array with the nonce first, followed by the ciphertext and tag. The supplied demonstration passes those bytes directly to `Steganography.embed`. The `CB10` length field counts all three parts of the binary payload.
3. Use the bytes returned by `Steganography.extract`. Reject a payload shorter than the nonce and tag combined. Set up a `GCMParameterSpec` with the stored nonce and tag length for decryption. Pass the ciphertext and tag to the cipher and propagate authentication failures. On success, decode the plaintext as UTF-8 using Task 4.

### Run and verify

```bash
mvn -q compile exec:java -Dexec.args=--check8
mvn -q compile exec:java -Dexec.args=--task8
```

The check verifies a known AES-GCM example, a round trip with Slovenian characters, a fresh nonce on repeat encryption, and rejection of a wrong key or a changed ciphertext bit. It also checks that embedding accounts for the bytes occupied by the nonce and tag. The demonstration writes `output/protected.wav`, reads it back, and recovers the text. It uses a freshly generated shared key for both sides of the same run.

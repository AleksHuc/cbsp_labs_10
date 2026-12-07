package cbsp.lab10;

import java.util.Arrays;

final class SampleAnalysis {
    private static final int PAIR_COUNT = (Short.MAX_VALUE - Short.MIN_VALUE + 1) / 2;

    record Comparison(int changedSamples, int maxAbsoluteDifference) { }

    private SampleAnalysis() { }

    static Comparison compare(short[] cover, short[] stego) {
        // TODO (Task 5): compare aligned samples and report the change count and maximum absolute difference.
        throw new UnsupportedOperationException("TODO (Task 5): compare aligned samples and report the change count and maximum absolute difference.");
    }

    static short[] trim(short[] samples, int from, int to) {
        // TODO (Task 6): copy the interval [from, to), rejecting out-of-range indices.
        throw new UnsupportedOperationException("TODO (Task 6): copy the interval [from, to), rejecting out-of-range indices.");
    }

    static int[][] pairCounts(short[] samples, int sampleCount) {
        // TODO (Task 7): count even and odd members of each LSB pair in the requested prefix.
        throw new UnsupportedOperationException("TODO (Task 7): count even and odd members of each LSB pair in the requested prefix.");
    }

    static int evenValue(int pairIndex) {
        return Short.MIN_VALUE + 2 * pairIndex;
    }
}

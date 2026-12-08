/**
 * The resources a test case allows. A limit of -1 means "unbounded".
 *
 *   cpuNanos          CPU time of the searching thread.
 *   preprocessBytes   bytes allocated inside preprocessing calls only. 
 *   totalBytes        bytes allocated over the whole search, results included.
 *   heapBytes         a hard JVM heap cap, enforced by re-running the case in a
 *                     child JVM with -Xmx. Measures peak RETAINED heap, which is
 *                     not the same as the churn measured by the two byte limits:
 *                     one of the algorithms churns about 10 MB yet retains far less.
 */
public record Budget(long cpuNanos, long preprocessBytes, long totalBytes, long heapBytes) {

    public static Budget of(long cpuMillis, long preprocessKiB, long totalKiB) {
        return new Budget(scale(cpuMillis, 1_000_000L),
                          scale(preprocessKiB, 1024L),
                          scale(totalKiB, 1024L),
                          -1);
    }

    /** A budget enforced by a child JVM with -Xmx, rather than by counting bytes. */
    public static Budget heap(long heapMiB) {
        return new Budget(-1, -1, -1, heapMiB * 1024L * 1024L);
    }

    private static long scale(long value, long factor) {
        return value < 0 ? -1 : value * factor;
    }

    public boolean isForked() { return heapBytes >= 0; }

    /** True when {@code measured} breaks {@code limit}; an unbounded limit never breaks. */
    public static boolean exceeds(long measured, long limit) {
        return limit >= 0 && measured > limit;
    }
}

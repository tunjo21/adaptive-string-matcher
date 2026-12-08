import com.sun.management.ThreadMXBean;
import java.lang.management.ManagementFactory;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * The only way a Router is allowed to reach the five algorithms A, B, C, D and E.
 *
 * Every call is delegated unchanged to {@link StringMatching}; the facade adds two
 * things the harness needs:
 *
 *   1. it records which algorithms were used, so a failure message can say
 *      "you chose C, but this budget admits only B";
 *   2. it measures, separately from everything else, the bytes allocated inside
 *      preprocessing calls, which is what {@code Budget.preprocessBytes} limits.
 *
 * Some of the algorithms expose a preprocessing method whose result you can reuse across
 * several searches; others do not. Which is which -- and what each preprocessing step is
 * built from -- is for you to work out. Preprocessing is the decision this assignment is
 * about, so it always has to be written out, and is always measured.
 */
public final class Matchers {

    private static final ThreadMXBean BEAN = (ThreadMXBean) ManagementFactory.getThreadMXBean();

    private final Set<Algorithm> used = EnumSet.noneOf(Algorithm.class);
    private long preprocessBytes;

    /* -- measurement helpers, shared with the harness ---------------------- */

    /** Bytes allocated by the current thread since it started. */
    public static long allocatedBytes() {
        return BEAN.getThreadAllocatedBytes(Thread.currentThread().threadId());
    }

    /** CPU time of the current thread, in nanoseconds. */
    public static long cpuNanos() {
        return BEAN.getCurrentThreadCpuTime();
    }

    /* -- algorithm A ------------------------------------------------------- */

    /** A: no preprocessing. */
    public List<Integer> matchA(String text, String pattern) {
        used.add(Algorithm.A);
        return StringMatching.matchA(text, pattern);
    }

    /* -- algorithm B ------------------------------------------------------- */

    public StringMatching.ArtifactB preprocessB(String pattern) {
        used.add(Algorithm.B);
        long before = allocatedBytes();
        StringMatching.ArtifactB art = StringMatching.preprocessB(pattern);
        preprocessBytes += allocatedBytes() - before;
        return art;
    }

    public List<Integer> matchB(String text, String pattern, StringMatching.ArtifactB art) {
        used.add(Algorithm.B);
        return StringMatching.matchB(text, pattern, art);
    }

    /* -- algorithm C ------------------------------------------------------- */

    public int[] preprocessC(String pattern) {
        used.add(Algorithm.C);
        long before = allocatedBytes();
        int[] art = StringMatching.preprocessC(pattern);
        preprocessBytes += allocatedBytes() - before;
        return art;
    }

    public List<Integer> matchC(String text, String pattern, int[] art) {
        used.add(Algorithm.C);
        return StringMatching.matchC(text, pattern, art);
    }

    /* -- algorithm D ------------------------------------------------------- */

    public StringMatching.ArtifactD preprocessD(String pattern) {
        used.add(Algorithm.D);
        long before = allocatedBytes();
        StringMatching.ArtifactD art = StringMatching.preprocessD(pattern);
        preprocessBytes += allocatedBytes() - before;
        return art;
    }

    public List<Integer> matchD(String text, StringMatching.ArtifactD art) {
        used.add(Algorithm.D);
        return StringMatching.matchD(text, art);
    }

    /* -- algorithm E ------------------------------------------------------- */

    public int[] preprocessE(String text) {
        used.add(Algorithm.E);
        long before = allocatedBytes();
        int[] art = StringMatching.preprocessE(text);
        preprocessBytes += allocatedBytes() - before;
        return art;
    }

    public List<Integer> matchE(String text, int[] art, String pattern) {
        used.add(Algorithm.E);
        return StringMatching.matchE(text, art, pattern);
    }

    /* -- harness view ------------------------------------------------------ */

    /** Which algorithms the router touched. Empty means it never used the given code. */
    public Set<Algorithm> used() { return EnumSet.copyOf(used); }

    /** Bytes allocated inside preprocessing calls. */
    public long preprocessBytes() { return preprocessBytes; }
}

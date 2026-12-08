import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Run inside the marking container:
 *   docker run --rm --cpus=1 --memory=2g -v "$PWD":/work comp3010-ass2
 */
public class TestAss2 {


    @BeforeAll
    static void prepare() {
        warmUp();
    }


    private static void warmUp() {
        Random r = new Random(1);
        String[] texts = {
                randomString(r, 200_000, 2),
                randomString(r, 200_000, 26),
                repeat("a", 200_000)
        };
        String[] patterns = {
                randomString(r, 16, 2),
                randomString(r, 64, 26),
                repeat("a", 64) + "b",
                repeat("a", 2000) + distinct(200)
        };
        for (int round = 0; round < 3; round++) {
            for (String t : texts) {
                int[] artE = StringMatching.preprocessE(t);
                for (String p : patterns) {
                    StringMatching.matchA(t, p);
                    StringMatching.matchB(t, p, StringMatching.preprocessB(p));
                    StringMatching.matchD(t, StringMatching.preprocessD(p));
                    StringMatching.matchC(t, p, StringMatching.preprocessC(p));
                    StringMatching.matchE(t, artE, p);
                }
                Workload w = new Workload(t, patterns);
                w.textAlphabetSize();
                for (int i = 0; i < patterns.length; i++) w.patternAlphabetSize(i);
            }
        }
    }

    /** One test case. {@code intended} is documentation for failure messages only. */
    public record Case(String id, String note, Workload workload, Budget budget, String intended) {
        @Override public String toString() {
            return String.format("%s  %s  (n=%d, k=%d, m=%d)",
                    id, note, workload.n(), workload.k(), workload.patterns()[0].length());
        }
    }

    /** First character of the CJK Unified Ideographs block, the base alphabet of C9. */
    static final char CJK = '\u4E00';

    // Budgets of the new cases, calibrated inside the marking container (--cpus=1 --memory=2g).
    //   C8 : D 6.9, C 8.2 ms pass;  B 50.9, E 108.6, A 326.5 ms do not.
    //   C9 : C 231 ms passes;  B 1279, A 1920 ms do not, and D (~17 MB of column arrays) and
    //        E (~5.4 MB) break the 1 MiB preprocessing limit.
    //   C10: A-D finish under -Xmx6m; E needs about -Xmx14m (the catalogue itself retains ~4.3 MiB).
    static final long CPU_C8 = 25;
    static final long CPU_C9 = 600;
    static final long HEAP_C10 = 8;

    /**
     * The cases the suite runs. a case
     * passes when the answer is correct and every limit is respected. 
     */
    public static List<Case> catalogue() {
        Random r = new Random(2026L);
        List<Case> cases = new ArrayList<>();

        //                                                     cpu/ms  pre/KiB  total/KiB
        cases.add(new Case("C1", "smoke test, everything fits",
                new Workload(randomString(r, 200, 4), new String[]{"abc"}),
                Budget.of(     -1,      -1,        -1), "any"));

        cases.add(new Case("C2", "adversarial to a brute-force scan, near-zero preprocessing memory",
                new Workload(repeat(repeat("a", 999) + "b", 500),
                             new String[]{repeat("a", 999) + "c"}),
                Budget.of(    100,       1,        -1), "B"));

        cases.add(new Case("C3", "benign large alphabet, long pattern",
                new Workload(randomString(r, 500_000, 26), new String[]{randomString(r, 5000, 26)}),
                Budget.of(     20,       4,        -1), "A"));

        Workload c4 = new Workload(repeat("a", 500_000),
                                   new String[]{repeat("a", 2500) + distinct(2500)});

        cases.add(new Case("C4", "unary text, pattern with 2500 distinct characters",
                c4, Budget.of(     18,      64,        -1), "C"));

        cases.add(new Case("C4f", "same workload, hard 32 MiB heap cap",
                c4, Budget.heap(32), "C, B or E"));

        Workload c5 = new Workload(randomString(r, 500_000, 4), randomPatterns(r, 500, 8, 4));

        cases.add(new Case("C5", "500 patterns on one text, memory available",
                c5, Budget.of(    500,      -1,   32 * 1024), "E"));

        cases.add(new Case("C6", "500 patterns, binary text, the text-derived artifact unaffordable",
                new Workload(randomString(r, 200_000, 2), randomPatterns(r, 500, 16, 2)),
                Budget.of(    850,    1024,        -1), "D"));

        cases.add(new Case("C7", "500 patterns but a tiny memory budget",
                new Workload(randomString(r, 500_000, 4), randomPatterns(r, 500, 8, 4)),
                Budget.of(   5000,      64,        -1), "C or A"));

        // New cases: appended after C1-C7 so the random workloads above are unchanged.

        // A text of long runs: every shift of A walks deep into a run before it mismatches.
        String runsText = repeat(repeat("a", 499) + "b", 1000);
        cases.add(new Case("C8", "3 patterns over long runs, too few to amortise a text-derived artifact",
                new Workload(runsText, new String[]{
                        repeat("a", 300) + "b" + repeat("a", 100),
                        repeat("a", 400) + "c",
                        repeat("a", 200) + "b" + repeat("a", 200) + "b"}),
                Budget.of(  CPU_C8,      -1,        -1), "C or D"));

        cases.add(new Case("C9", "200 patterns in a CJK script, long runs of one character",
                new Workload(runString(r, 200_000, CJK, 256), runPatterns(r, 200, 128, CJK)),
                Budget.of(  CPU_C9,    1024,        -1), "C"));

        cases.add(new Case("C10", "same workload as C5, hard " + HEAP_C10 + " MiB heap cap",
                c5, Budget.heap(HEAP_C10), "D, C, A or B"));

        return cases;
    }


    public static Case caseById(String id) {
        for (Case c : catalogue()) if (c.id().equals(id)) return c;
        throw new IllegalArgumentException("no such case: " + id);
    }

    static Stream<Case> inProcessCases() {
        return catalogue().stream().filter(c -> !c.budget().isForked());
    }


    @ParameterizedTest(name = "{0}")
    @MethodSource("inProcessCases")
    void routerStaysWithinBudget(Case c) {
        Router router = newRouter();


        long cpuUsed = Long.MAX_VALUE, totalUsed = 0, preUsed = 0;
        List<List<Integer>> actual = null;
        Set<Algorithm> used = Set.of();

        long stopAfter = System.nanoTime() + 1_000_000_000L;
        int samples = 0;
        do {
            Matchers matchers = new Matchers();
            long allocBefore = Matchers.allocatedBytes();
            long cpuBefore = Matchers.cpuNanos();
            List<List<Integer>> result = router.search(c.workload(), c.budget(), matchers);
            long cpu = Matchers.cpuNanos() - cpuBefore;
            long total = Matchers.allocatedBytes() - allocBefore;

            if (cpu < cpuUsed) {
                cpuUsed = cpu;
                totalUsed = total;
                preUsed = matchers.preprocessBytes();
                actual = result;
                used = matchers.used();
            }
            samples++;
        } while (samples < 5 && System.nanoTime() < stopAfter);

        long cpuLimitNanos = c.budget().cpuNanos();
        System.out.printf("%-4s %-14s cpu %8.1f ms (best of %d) / %-9s  pre %,12d B / %-12s  total %,12d B / %s%n",
                c.id(), used.toString(),
                cpuUsed / 1e6, samples, limitMs(cpuLimitNanos),
                preUsed, limitBytes(c.budget().preprocessBytes()),
                totalUsed, limitBytes(c.budget().totalBytes()));

        String context = String.format("%n  case      : %s%n  algorithms: %s%n  intended  : %s%n",
                c, used.isEmpty() ? "NONE" : used, c.intended());

        assertFalse(used.isEmpty(),
                "Router.search must reach the algorithms through the Matchers facade; "
              + "it made no call at all." + context);

        checkAnswer(c, actual, context);

        long cpuLimit = cpuLimitNanos;
        if (Budget.exceeds(cpuUsed, cpuLimit)) {
            fail(String.format("CPU budget exceeded: used %.1f ms, allowed %.1f ms (%.2fx over).%s",
                    cpuUsed / 1e6, cpuLimit / 1e6, (double) cpuUsed / cpuLimit, context));
        }
        if (Budget.exceeds(preUsed, c.budget().preprocessBytes())) {
            fail(String.format("Preprocessing memory budget exceeded: allocated %,d bytes, "
                            + "allowed %,d (%.1fx over).%s",
                    preUsed, c.budget().preprocessBytes(),
                    (double) preUsed / c.budget().preprocessBytes(), context));
        }
        if (Budget.exceeds(totalUsed, c.budget().totalBytes())) {
            fail(String.format("Total memory budget exceeded: allocated %,d bytes, "
                            + "allowed %,d (%.1fx over).%s",
                    totalUsed, c.budget().totalBytes(),
                    (double) totalUsed / c.budget().totalBytes(), context));
        }
    }

    static Stream<Case> forkedCases() {
        return catalogue().stream().filter(c -> c.budget().isForked());
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("forkedCases")
    @DisplayName("hard heap cap enforced in a forked JVM")
    void routerSurvivesHeapCap(Case c) throws Exception {
        long heapMiB = c.budget().heapBytes() / (1024 * 1024);

        List<String> command = List.of(
                System.getProperty("java.home") + File.separator + "bin" + File.separator + "java",
                "-Xmx" + heapMiB + "m",
                "-XX:+UseSerialGC",
                "-cp", buildDir(),
                "ForkRunner", c.id());

        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes()).trim();
        if (!process.waitFor(300, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            fail(c.id() + " did not finish within 300 s.\n  output: " + output);
        }
        int status = process.exitValue();
        if (status != 0) {
            fail(String.format("%s failed in the child JVM (exit %d, -Xmx%dm).%n"
                            + "  case    : %s%n  intended: %s%n  output  : %s%n"
                            + "  A -Xmx%dm cap admits only algorithms whose PEAK RETAINED heap fits; "
                            + "the usual casualties are the algorithm whose table is sized (m+1) x |Sigma| "
                            + "and the one that keeps an artifact of the whole text alive, "
                            + "while the others retain far less than they churn.",
                    c.id(), status, heapMiB, c, c.intended(),
                    output.replace("\n", "\n  "), heapMiB));
        }
    }



    
    public static List<List<Integer>> expectedAnswer(Workload w) {
        return expectedAnswerLowMemory(w);
    }


    public static List<List<Integer>> expectedAnswerLowMemory(Workload w) {
        List<List<Integer>> expected = new ArrayList<>(w.k());
        for (String p : w.patterns()) {
            expected.add(StringMatching.matchC(w.text(), p, StringMatching.preprocessC(p)));
        }
        return expected;
    }

    /** Compares the router's answer with the reference, reporting the first difference. */
    public static void checkAnswer(Case c, List<List<Integer>> actual, String context) {
        List<List<Integer>> expected = expectedAnswer(c.workload());
        if (actual == null) fail("Router.search returned null." + context);
        assertEquals(expected.size(), actual.size(),
                "Router.search must return one list of shifts per pattern." + context);
        for (int i = 0; i < expected.size(); i++) {
            if (!expected.get(i).equals(actual.get(i))) {
                fail(String.format("Wrong shifts for pattern %d of %d.%n  expected: %s%n  actual  : %s%s",
                        i, expected.size(), preview(expected.get(i)), preview(actual.get(i)), context));
            }
        }
    }

    private static String preview(List<Integer> shifts) {
        if (shifts == null) return "null";
        if (shifts.size() <= 12) return shifts.toString();
        return shifts.subList(0, 12) + " ... (" + shifts.size() + " shifts)";
    }


    private static String limitMs(long nanos) {
        return nanos < 0 ? "unbounded" : String.format("%.1f ms", nanos / 1e6);
    }

    private static String limitBytes(long bytes) {
        return bytes < 0 ? "unbounded" : String.format("%,d B", bytes);
    }

    public static Router newRouter() {
        return new Router();
    }

    static String buildDir() throws Exception {
        String configured = System.getProperty("ass2.buildDir");
        if (configured != null) return configured;
        return new File(TestAss2.class.getProtectionDomain()
                .getCodeSource().getLocation().toURI()).getPath();
    }


    static String repeat(String unit, int times) {
        StringBuilder sb = new StringBuilder(unit.length() * times);
        for (int i = 0; i < times; i++) sb.append(unit);
        return sb.toString();
    }

    static String randomString(Random r, int length, int alphabetSize) {
        char[] c = new char[length];
        for (int i = 0; i < length; i++) c[i] = (char) ('a' + r.nextInt(alphabetSize));
        return new String(c);
    }

    /**
     * A string over the two characters x and x+1 made of long runs of x: each character is
     * x+1 with probability 1/meanRun, so the runs of x are meanRun long on average.
     */
    static String runString(Random r, int length, char x, int meanRun) {
        char[] c = new char[length];
        for (int i = 0; i < length; i++) c[i] = (char) (r.nextInt(meanRun) == 0 ? x + 1 : x);
        return new String(c);
    }

    /**
     * k patterns of length m over x and x+1, each a long run of x followed by two x+1 at
     * random gaps: x^a (x+1) x^g (x+1) x^c with a between m/2 and 3m/4. The long leading
     * run makes almost every shift of a brute-force scan compare many characters, while
     * the two fixed gaps make actual occurrences rare.
     */
    static String[] runPatterns(Random r, int k, int m, char x) {
        String[] patterns = new String[k];
        for (int i = 0; i < k; i++) {
            char[] c = new char[m];
            java.util.Arrays.fill(c, x);
            int first = m / 2 + r.nextInt(m / 4);
            c[first] = (char) (x + 1);
            c[first + 1 + r.nextInt(m - first - 1)] = (char) (x + 1);
            patterns[i] = new String(c);
        }
        return patterns;
    }

    static String distinct(int count) {
        char[] c = new char[count];
        for (int i = 0; i < count; i++) c[i] = (char) (0x0100 + i);
        return new String(c);
    }

    static String[] randomPatterns(Random r, int k, int m, int alphabetSize) {
        String[] patterns = new String[k];
        for (int i = 0; i < k; i++) patterns[i] = randomString(r, m, alphabetSize);
        return patterns;
    }
}

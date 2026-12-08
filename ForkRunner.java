import java.util.List;

/**
 * Runs one case inside a child JVM whose heap is capped with -Xmx, which is how the
 * heap budgets are enforced.
 *
 * This measures something the allocated-byte budgets cannot: peak RETAINED heap. One
 * algorithm allocates about 10 MB building intermediate arrays but keeps almost none of
 * it, so it runs happily under -Xmx16m; another builds, for a pattern with 2500 distinct
 * characters, a table of about 50 MB of live data that cannot fit however much it is
 * allowed to churn.
 *
 * Launched by TestAss2; not meant to be run by hand.
 *
 *   exit 0   the router finished within the heap cap and returned the right shifts
 *   exit 3   the heap cap was exhausted
 *   exit 4   wrong answer
 *   exit 1   anything else
 */
public final class ForkRunner {

    private ForkRunner() { }

    public static void main(String[] args) {
        if (args.length != 1) {
            System.err.println("usage: ForkRunner <caseId>");
            System.exit(1);
        }
        TestAss2.Case c = TestAss2.caseById(args[0]);
        try {
            Matchers matchers = new Matchers();
            List<List<Integer>> actual = TestAss2.newRouter().search(c.workload(), c.budget(), matchers);

            List<List<Integer>> expected = TestAss2.expectedAnswer(c.workload());
            if (actual == null || actual.size() != expected.size()) {
                System.out.println("WRONG_ANSWER: expected " + expected.size()
                        + " lists of shifts, got " + (actual == null ? "null" : actual.size()));
                System.exit(4);
            }
            for (int i = 0; i < expected.size(); i++) {
                if (!expected.get(i).equals(actual.get(i))) {
                    System.out.println("WRONG_ANSWER: pattern " + i + " gave " + actual.get(i)
                            + ", expected " + expected.get(i));
                    System.exit(4);
                }
            }
            System.out.println("OK: " + matchers.used() + " within -Xmx"
                    + Runtime.getRuntime().maxMemory() / (1024 * 1024) + "m");
        } catch (OutOfMemoryError e) {
            // Reported, not rethrown: exhausting the cap is a budget failure, not a crash.
            System.out.println("BUDGET_EXCEEDED: heap exhausted (" + e.getMessage() + ")");
            System.exit(3);
        } catch (Throwable t) {
            System.out.println("ERROR: " + t);
            System.exit(1);
        }
    }
}

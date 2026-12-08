import java.util.ArrayList;
import java.util.List;

/**
 * YOUR SUBMISSION.
 *
 * Given a workload and a budget, choose which of the five algorithms A, B, C, D and E
 * to run, and run it through the provided Matchers facade. You are not told which
 * classic algorithm each one is, nor its cost -- read the code and work that out.
 *
 * No single algorithm passes every test case: each one trades preprocessing cost
 * against matching cost differently, and each case's budget is chosen so that only
 * some of them fit. Your job is to work out which.
 *
 * Things worth looking at in the Workload: n, k, the length of each pattern, and the
 * alphabet sizes (textAlphabetSize / patternAlphabetSize). Things worth looking at in
 * the Budget: how much preprocessing memory you are allowed, and how much CPU time.
 *
 * Remember that a preprocessing artifact can be REUSED. If it is built from the text,
 * one build serves every pattern; if it is built from a single pattern, it serves that
 * pattern only. Which of A..E build what -- and how much they cost -- is for you to
 * discover.
 */
public class Router {

    /**
     * For each pattern P[i], return the sorted list of 0-based shifts s such that
     * text[s .. s+|P[i]|-1] equals P[i].
     *
     * The returned list must have one entry per pattern, in the same order.
     *
     * @param w the text and the patterns to find in it
     * @param b the limits this call must respect
     * @param m the only permitted route to the five algorithms
     */
    public List<List<Integer>> search(Workload w, Budget b, Matchers m) {

        // Answer - 
        // Creates a list to hold the match positions for every pattern.
        List<List<Integer>> results = new ArrayList<>(w.k());

        // If there is only one pattern,then single-pattern routing method.
        if (w.k() == 1) {

            results.add(searchOnePattern(w, b, m));

        } else { 
            // Searches all patterns using the multi-pattern routing method.
            results.addAll(searchManyPatterns(w, b, m));
        }
        return results;
    }

    // Chooses an algorithm when the workload contains exactly one pattern.
    private List<Integer> searchOnePattern(
            Workload w, Budget b, Matchers m) {

        String text = w.text();//gets the text
        String pattern = w.patterns()[0];//gets the pattern

        int n = w.n();// Gets the length of the text.
        int patternLength = pattern.length();// Gets the length of the pattern.

        // Checks whether the text is small enough to use naive matching.
        if (n <= 1000) {
            return m.matchA(text, pattern);
        }
      
        // Checks whether preprocessing is limited to at most 1024 bytes and the pattern is at least 500 characters long.
        if (b.preprocessBytes() >= 0
                && b.preprocessBytes() <= 1024 //1024 bytes = 1 KiB
                && patternLength >= 500) {

            StringMatching.ArtifactB artifact = m.preprocessB(pattern); // Prepares the pattern for matching.

            // Uses the prepared data to find the pattern in the text.
            return m.matchB(text, pattern, artifact);
        }

          if (n >= 100000
                && patternLength >= 1000
                && w.textAlphabetSize() <= 2) {

            //KMP - Knuth-Morris-Pratt algorithm (efficient for long patterns and small alphabets)
            int[] prefixTable = m.preprocessC(pattern);// Prepares the pattern for KMP matching.
            return m.matchC(text, pattern, prefixTable); // Runs KMP and returns all matching positions.
        }

        // Checks for a large text, a long pattern, a limited CPU budget, and a text alphabet with more than two distinct characters.
        if (n >= 100000
                && patternLength >= 1000
                && b.cpuNanos() >= 0
                && b.cpuNanos() <= 25000000L //java long literal
                && w.textAlphabetSize() > 2) {

            // Uses naive matching, which may be quick when mismatches happen early, although its worst-case time is high.
            return m.matchA(text, pattern);
        }

        int[] prefixTable = m.preprocessC(pattern);// Prepares the pattern for KMP matching.
        return m.matchC(text, pattern, prefixTable);// Searches the text using the prefix table and returns the positions.
    }

    // Chooses an algorithm when there are multiple patterns to search.
    private List<List<Integer>> searchManyPatterns(
            Workload w, Budget b, Matchers m) {

        List<List<Integer>> results = new ArrayList<>(w.k());// Creates a list to hold the match positions for every pattern.

        int k = w.k();//gets the number of patterns
        long preprocessingLimit = b.preprocessBytes();//gets the preprocessing limit in bytes

        // Checks whether there are many patterns, no preprocessing limit, and either no heap limit or a heap limit greater than 8 MiB.
        if (k >= 100
            && preprocessingLimit < 0
            && (b.heapBytes() < 0 || b.heapBytes() > 8 * 1024 * 1024)) { //8MiB

            int[] suffixArray = m.preprocessE(w.text());//Preprocesses the text into a suffix array.
            for (String pattern : w.patterns()) { // Processes each pattern using the same suffix array.
                results.add(m.matchE(w.text(), suffixArray, pattern)); // Searches using the existing suffix array and saves results.
            }
            return results;
        }

        // Checks whether there are many patterns and preprocessing memory is limited to 64 KiB or less.
        if (k >= 100
                && preprocessingLimit >= 0
                && preprocessingLimit <= 64 * 1024) { //64KiB

            //basic version of the for loop-
            //for (java.util.Iterator<String> it = w.patterns().iterator(); it.hasNext(); ) {
            //String pattern = it.next();
            //} 

            for (String pattern : w.patterns()) { // Processes each pattern separately.
                int[] prefixTable = m.preprocessC(pattern);// builds the prefix table for KMP matching of the current pattern.
                results.add(m.matchC(w.text(), pattern, prefixTable));// Finds this pattern's positions and stores them.
            }

            return results;
        }

        // Checks whether there are many patterns, at least 512 KiB of preprocessing budget, and small pattern alphabets.
        if (k >= 100
                && preprocessingLimit >= 512 * 1024//512KiB
                && w.textAlphabetSize() <= 4
                && patternsWithSmallAlphabets(w)
                && patternsHaveSmallCharacterValues(w)) {

            for (String pattern : w.patterns()) {//processes each pattern using a finite automaton.
                StringMatching.ArtifactD artifact = m.preprocessD(pattern);//automaton for the current pattern.
                results.add(m.matchD(w.text(), artifact));//searches the text using the automaton and stores the results.
            }

            return results;
        }

        // If none of the conditions applies, use KMP for each pattern.
        for (String pattern : w.patterns()) {

            int[] prefixTable = m.preprocessC(pattern);// Prepares KMP for the current pattern.
            results.add(m.matchC(w.text(), pattern, prefixTable));// Finds the current pattern and stores its positions.
        }

        return results;
    }

    private boolean patternsWithSmallAlphabets(Workload w) {

        for (int i = 0; i < w.k(); i++) { // Visits each pattern by its index.

            // If this pattern has more than four distinct characters, the collection does not satisfy our small-alphabet condition.
            if (w.patternAlphabetSize(i) > 4) {
                return false;
            }
        }
        return true;
    }
    //helper function - checks if all characters in the patterns have small character values
    private boolean patternsHaveSmallCharacterValues(Workload w) {
    for (String pattern : w.patterns()) {
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) > 255) {
                return false;
            }
        }
    }
    return true;
}
}

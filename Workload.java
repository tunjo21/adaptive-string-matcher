/**
 * One text and the patterns to be found in it.
 *
 * {@code patterns.length == 1} is the ordinary single-search case. A large
 * {@code patterns.length} is what can make an expensive one-off preprocessing
 * worthwhile: an artifact built from the text can be built once and then reused for
 * every pattern.
 */
public record Workload(String text, String[] patterns) {

    public int n() { return text.length(); }

    public int k() { return patterns.length; }

    /**
     * The number of distinct characters in the text: |Sigma|.
     *
     * Uses a 8 KiB bitmap rather than a 64 KiB flag array, because these helpers are
     * called from inside the region the memory budget measures. Cost: Theta(n) time,
     * one 8 KiB allocation.
     */
    public int textAlphabetSize() {
        long[] seen = new long[1024];                    // one bit per char value
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int word = c >>> 6;
            long bit = 1L << (c & 63);
            if ((seen[word] & bit) == 0) { seen[word] |= bit; count++; }
        }
        return count;
    }

    /**
     * The number of distinct characters in pattern i: |Sigma|. One of the algorithms
     * builds a table whose size grows with m x |Sigma|, so this is the number to look
     * at before deciding to build it.
     *
     * Sorting a copy costs O(m lg m) time and 2m bytes, which stays negligible even
     * when called once per pattern of a large workload.
     */
    public int patternAlphabetSize(int i) {
        char[] c = patterns[i].toCharArray();
        java.util.Arrays.sort(c);
        int count = 0;
        for (int j = 0; j < c.length; j++) {
            if (j == 0 || c[j] != c[j - 1]) count++;
        }
        return count;
    }
}

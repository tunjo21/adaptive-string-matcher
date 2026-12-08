import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.TreeSet;

/**
 * Five string-matching algorithms, given to you only as code and named A, B, C, D and
 * E. You are NOT told which classic algorithm each one is, nor its time or space
 * complexity: working that out by reading the code is the first half of the assignment.
 *
 * Three of the five have a preprocessing phase, exposed as a separate public method
 * whose result can be reused across several searches; the others do not. What each
 * preprocessing step is built from -- the text, or a single pattern -- and how large the
 * result is, are exactly the things you must determine.
 *
 * Every matcher returns the list of valid shifts s (0-based), i.e. the positions such
 * that T[s .. s+m-1] == P, in increasing order.
 *
 * You do not modify this file; you reach these algorithms through {@link Matchers}.
 */
public final class StringMatching {

    private StringMatching() { }

    /* ===================================================================== */
    /* Algorithm A                                                           */
    /* ===================================================================== */

    /** A: no preprocessing. Tries every one of the n - m + 1 shifts. */
    public static List<Integer> matchA(String T, String P) {
        List<Integer> shifts = new ArrayList<>();
        int n = T.length();
        int m = P.length();
        if (m == 0 || m > n) return shifts;

        for (int s = 0; s <= n - m; s++) {
            int i = 0;
            while (i < m && T.charAt(s + i) == P.charAt(i)) {
                i++;
            }
            if (i == m) {                 // P[0..m-1] == T[s..s+m-1]
                shifts.add(s);
            }
        }
        return shifts;
    }

    /* ===================================================================== */
    /* Algorithm B                                                           */
    /* ===================================================================== */

    /** The artifact B builds from a pattern before matching. */
    public static final class ArtifactB {
        /** p = P interpreted as a radix-d number, modulo q. */
        public final long patternHash;
        /** h = d^(m-1) mod q, the weight of the high-order digit. */
        public final long highOrderWeight;
        /** d = radix. */
        public final int radix;
        /** q = prime modulus. */
        public final long prime;
        /** m = length of the pattern. */
        public final int patternLength;

        ArtifactB(long patternHash, long highOrderWeight,
                  int radix, long prime, int patternLength) {
            this.patternHash = patternHash;
            this.highOrderWeight = highOrderWeight;
            this.radix = radix;
            this.prime = prime;
            this.patternLength = patternLength;
        }
    }

    /** B preprocessing: computes h = d^(m-1) mod q and the fingerprint p of the pattern. */
    public static ArtifactB preprocessB(String P) {
        int d = 256;
        long q = 1_000_000_007L;
        int m = P.length();
        long h = 1;                                   // h = d^(m-1) mod q
        for (int i = 0; i < m - 1; i++) {
            h = (h * d) % q;
        }
        long p = 0;                                   // p = P as a radix-d number mod q
        for (int i = 0; i < m; i++) {
            p = (d * p + P.charAt(i)) % q;
        }
        return new ArtifactB(p, h, d, q, m);
    }

    /** B matching, using a precomputed artifact. */
    public static List<Integer> matchB(String T, String P, ArtifactB art) {
        List<Integer> shifts = new ArrayList<>();
        int n = T.length();
        int m = P.length();
        if (m == 0 || m > n) return shifts;
        if (art.patternLength != m) {
            throw new IllegalArgumentException("artifact was built for a pattern of length "
                    + art.patternLength + ", not " + m);
        }
        int d = art.radix;
        long q = art.prime;

        long t = 0;                                   // fingerprint of T[0..m-1]
        for (int i = 0; i < m; i++) {
            t = (d * t + T.charAt(i)) % q;
        }

        for (int s = 0; s <= n - m; s++) {
            // equal fingerprints only mean a *hit*; verify character by character
            if (t == art.patternHash && equalAt(T, P, s)) {
                shifts.add(s);
            }
            if (s < n - m) {                          // roll the window
                long shifted = ((t - (T.charAt(s) % q) * art.highOrderWeight) % q + q) % q;
                t = (shifted * d + T.charAt(s + m)) % q;
            }
        }
        return shifts;
    }

    /** True iff T[s..s+|P|-1] equals P. Used to discard spurious hits. */
    private static boolean equalAt(String T, String P, int s) {
        for (int i = 0; i < P.length(); i++) {
            if (T.charAt(s + i) != P.charAt(i)) return false;
        }
        return true;
    }

    /* ===================================================================== */
    /* Algorithm C                                                           */
    /* ===================================================================== */

    /**
     * C preprocessing over a pattern.
     * result[q] = length of the longest proper prefix of P[0..q] that is also a
     * suffix of P[0..q].
     */
    public static int[] preprocessC(String P) {
        return failureTable(P);
    }

    /** C matching, using a precomputed artifact. */
    public static List<Integer> matchC(String T, String P, int[] art) {
        List<Integer> shifts = new ArrayList<>();
        int n = T.length();
        int m = P.length();
        if (m == 0 || m > n) return shifts;

        int q = 0;                                    // number of characters matched
        for (int i = 0; i < n; i++) {
            while (q > 0 && P.charAt(q) != T.charAt(i)) {
                q = art[q - 1];                       // next character does not match
            }
            if (P.charAt(q) == T.charAt(i)) {
                q++;                                  // next character matches
            }
            if (q == m) {                             // all of P matched
                shifts.add(i - m + 1);
                q = art[q - 1];                       // look for the next match
            }
        }
        return shifts;
    }

    /** Shared helper: the failure table of P, in Theta(m). */
    private static int[] failureTable(String P) {
        int m = P.length();
        int[] pi = new int[m];
        if (m == 0) return pi;

        pi[0] = 0;
        int k = 0;
        for (int q = 1; q < m; q++) {
            while (k > 0 && P.charAt(k) != P.charAt(q)) {
                k = pi[k - 1];
            }
            if (P.charAt(k) == P.charAt(q)) {
                k++;
            }
            pi[q] = k;
        }
        return pi;
    }

    /* ===================================================================== */
    /* Algorithm D                                                           */
    /* ===================================================================== */

    /**
     * The artifact D builds from a pattern before matching.
     *
     * The states are 0, 1, ..., m, where state q means "the q characters of P[0..q-1]
     * have just been matched"; m is the only accepting state. The columns are the
     * characters that actually occur in P: a text character outside that set cannot end
     * any non-empty prefix of P, so it always sends the machine back to state 0 (see
     * {@link #next}). That keeps the table at (m + 1) x |Sigma| entries instead of
     * (m + 1) x 65536.
     */
    public static final class ArtifactD {
        private final int[][] delta;      // delta[q][c] for the c-th column character
        private final int[] column;       // character -> column, -1 if not present
        private final char[] sigma;       // the column characters, in increasing order
        /** m = length of the pattern = the accepting state. */
        public final int patternLength;

        ArtifactD(int[][] delta, int[] column, char[] sigma, int patternLength) {
            this.delta = delta;
            this.column = column;
            this.sigma = sigma;
            this.patternLength = patternLength;
        }

        /** The next state on reading a in state q. */
        public int next(int q, char a) {
            int c = a < column.length ? column[a] : -1;
            return c < 0 ? 0 : delta[q][c];
        }
    }

    /**
     * D preprocessing: instead of testing which prefix of P is a suffix of P_q a, reuse
     * the failure table. Reading character a in state q either extends the match (when
     * a == P[q]) or behaves exactly as it would in the fallback state pi[q], whose row is
     * already filled in because pi[q] < q.
     */
    public static ArtifactD preprocessD(String P) {
        int m = P.length();
        char[] sigma = distinctCharacters(P);
        int[] column = columnIndex(sigma);
        int[][] delta = new int[m + 1][sigma.length];
        if (m == 0) return new ArtifactD(delta, column, sigma, 0);

        int[] pi = failureTable(P);
        for (int c = 0; c < sigma.length; c++) {             // state 0
            delta[0][c] = P.charAt(0) == sigma[c] ? 1 : 0;
        }
        for (int q = 1; q <= m; q++) {
            int fallback = pi[q - 1];                        // fallback < q
            for (int c = 0; c < sigma.length; c++) {
                delta[q][c] = (q < m && P.charAt(q) == sigma[c])
                        ? q + 1
                        : delta[fallback][c];
            }
        }
        return new ArtifactD(delta, column, sigma, m);
    }

    /** D matching: one pass over T. */
    public static List<Integer> matchD(String T, ArtifactD art) {
        List<Integer> shifts = new ArrayList<>();
        int n = T.length();
        int m = art.patternLength;
        if (m == 0 || m > n) return shifts;

        int q = 0;                                           // current state
        for (int i = 0; i < n; i++) {
            q = art.next(q, T.charAt(i));
            if (q == m) {                                    // accepting state reached
                shifts.add(i - m + 1);
            }
        }
        return shifts;
    }

    /** The characters occurring in P, in increasing order. */
    private static char[] distinctCharacters(String P) {
        TreeSet<Character> set = new TreeSet<>();
        for (int i = 0; i < P.length(); i++) set.add(P.charAt(i));
        char[] sigma = new char[set.size()];
        int i = 0;
        for (char a : set) sigma[i++] = a;
        return sigma;
    }

    /** Reverse lookup character -> column (-1 if absent). */
    private static int[] columnIndex(char[] sigma) {
        int max = 0;
        for (char a : sigma) max = Math.max(max, a);
        int[] column = new int[max + 1];
        Arrays.fill(column, -1);
        for (int c = 0; c < sigma.length; c++) column[sigma[c]] = c;
        return column;
    }

    /* ===================================================================== */
    /* Algorithm E                                                           */
    /* ===================================================================== */

    /**
     * E preprocessing over the text, by prefix doubling. After lg n rounds the suffixes
     * are sorted; each round sorts the pairs (rank[i], rank[i+k]) with counting sort.
     *
     * art[r] is the starting position of the r-th smallest suffix of T.
     */
    public static int[] preprocessE(String T) {
        int n = T.length();
        int[] sa = new int[n];
        if (n == 0) return sa;

        int[] rank = new int[n];
        int[] tmp = new int[n];

        // Round 0: counting sort of the suffixes by their first character.
        int alphabet = 1;
        for (int i = 0; i < n; i++) {
            alphabet = Math.max(alphabet, T.charAt(i) + 1);
        }
        int[] count = new int[alphabet + 1];
        for (int i = 0; i < n; i++) count[T.charAt(i)]++;
        for (int c = 1; c < alphabet; c++) count[c] += count[c - 1];
        for (int i = n - 1; i >= 0; i--) sa[--count[T.charAt(i)]] = i;

        rank[sa[0]] = 0;
        for (int i = 1; i < n; i++) {
            rank[sa[i]] = rank[sa[i - 1]]
                        + (T.charAt(sa[i]) != T.charAt(sa[i - 1]) ? 1 : 0);
        }

        int[] sa2 = new int[n];
        for (int k = 1; k < n; k <<= 1) {
            // Sort by the second key (rank[i + k]) first: a suffix whose second half is
            // empty is the smallest, so those come first.
            int p = 0;
            for (int i = n - k; i < n; i++) sa2[p++] = i;
            for (int i = 0; i < n; i++) if (sa[i] >= k) sa2[p++] = sa[i] - k;

            // Stable counting sort by the first key (rank[i]).
            int classes = rank[sa[n - 1]] + 1;
            int[] cnt = new int[classes + 1];
            for (int i = 0; i < n; i++) cnt[rank[i]]++;
            for (int c = 1; c < classes; c++) cnt[c] += cnt[c - 1];
            for (int i = n - 1; i >= 0; i--) sa[--cnt[rank[sa2[i]]]] = sa2[i];

            // Recompute the ranks for the doubled length.
            tmp[sa[0]] = 0;
            for (int i = 1; i < n; i++) {
                int cur = sa[i], prev = sa[i - 1];
                boolean same = rank[cur] == rank[prev]
                        && second(rank, cur, k, n) == second(rank, prev, k, n);
                tmp[cur] = tmp[prev] + (same ? 0 : 1);
            }
            System.arraycopy(tmp, 0, rank, 0, n);

            if (rank[sa[n - 1]] == n - 1) break;       // all suffixes distinct
        }
        return sa;
    }

    private static int second(int[] rank, int i, int k, int n) {
        return i + k < n ? rank[i + k] : -1;
    }

    /**
     * E matching: two binary searches over the artifact delimit the block of suffixes
     * that start with P, and the occurrences are read off from it.
     */
    public static List<Integer> matchE(String T, int[] art, String P) {
        List<Integer> shifts = new ArrayList<>();
        int n = T.length();
        int m = P.length();
        if (m == 0 || m > n) return shifts;

        // lower bound: first suffix that is >= P as a prefix comparison
        int lo = 0, hi = n;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (comparePrefix(T, art[mid], P) < 0) lo = mid + 1; else hi = mid;
        }
        int first = lo;

        // upper bound: first suffix that is strictly greater than P
        hi = n;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (comparePrefix(T, art[mid], P) <= 0) lo = mid + 1; else hi = mid;
        }
        int last = lo;                                // occurrences are art[first..last-1]

        for (int r = first; r < last; r++) shifts.add(art[r]);
        shifts.sort(null);                            // report the shifts in text order
        return shifts;
    }

    /**
     * Compares the suffix T[start..] with P, looking at the first |P| characters only:
     * returns 0 when P is a prefix of that suffix.
     */
    private static int comparePrefix(String T, int start, String P) {
        int n = T.length(), m = P.length();
        int i = 0;
        while (i < m && start + i < n) {
            char a = T.charAt(start + i), b = P.charAt(i);
            if (a != b) return a < b ? -1 : 1;
            i++;
        }
        if (i == m) return 0;                         // P is a prefix of the suffix
        return -1;                                    // suffix ran out: it is shorter
    }
}

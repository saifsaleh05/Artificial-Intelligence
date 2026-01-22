import java.util.*;

public class SudokuCSP {
    private final int N;
    private final int boxSize;
    private final boolean useLCV;

    private long calls = 0;
    private long maxSteps = 2_000_000;

    private long deadlineNanos = Long.MAX_VALUE;

    public SudokuCSP(int N, boolean useLCV) {
        int b = (int) Math.round(Math.sqrt(N));
        if (b * b != N) throw new IllegalArgumentException("N must be a perfect square");
        this.N = N;
        this.boxSize = b;
        this.useLCV = useLCV;
    }

    public long getCalls() {
        return calls;
    }

    public boolean solveCSP(int[][] grid) {
        this.maxSteps = 2_000_000;      // default guard
        this.deadlineNanos = Long.MAX_VALUE;
        boolean[][] fixed = buildFixed(grid);
        calls = 0;
        return backtrack(grid, fixed);
    }

    public boolean solveCSP(int[][] grid, long maxCalls, long timeLimitMs) {
        this.maxSteps = Math.max(1, maxCalls);
        this.deadlineNanos = System.nanoTime() + Math.max(1, timeLimitMs) * 1_000_000L;
        boolean[][] fixed = buildFixed(grid);
        calls = 0;
        return backtrack(grid, fixed);
    }

    private boolean[][] buildFixed(int[][] grid) {
        boolean[][] fixed = new boolean[N][N];
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                fixed[r][c] = (grid[r][c] != 0);
        return fixed;
    }

    private boolean backtrack(int[][] grid, boolean[][] fixed) {
        calls++;
        if (calls > maxSteps) return false;
        if (System.nanoTime() > deadlineNanos) return false;

        int[] cell = selectUnassignedMRV(grid, fixed);
        if (cell == null) return isComplete(grid);

        int r = cell[0], c = cell[1];
        List<Integer> values = useLCV ? orderValuesLCV(grid, r, c) : getDomain(grid, r, c);

        for (int val : values) {
            if (isValid(grid, r, c, val)) {
                grid[r][c] = val;
                if (backtrack(grid, fixed)) return true;
                grid[r][c] = 0;
            }
        }
        return false;
    }

    private boolean isComplete(int[][] grid) {
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                if (grid[r][c] == 0) return false;
        return true;
    }

    private int[] selectUnassignedMRV(int[][] grid, boolean[][] fixed) {
        int bestR = -1, bestC = -1, bestSize = Integer.MAX_VALUE;

        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                if (grid[r][c] == 0 && !fixed[r][c]) {
                    List<Integer> dom = getDomain(grid, r, c);
                    if (dom.isEmpty()) return new int[]{r, c};
                    if (dom.size() < bestSize) {
                        bestSize = dom.size();
                        bestR = r;
                        bestC = c;
                        if (bestSize == 1) return new int[]{bestR, bestC};
                    }
                }

        return bestR == -1 ? null : new int[]{bestR, bestC};
    }

    private List<Integer> getDomain(int[][] grid, int r, int c) {
        boolean[] allowed = new boolean[N + 1];
        Arrays.fill(allowed, true);
        allowed[0] = false;

        for (int x = 1; x <= N; x++) {
            for (int cc = 0; cc < N; cc++)
                if (grid[r][cc] == x) allowed[x] = false;

            for (int rr = 0; rr < N; rr++)
                if (grid[rr][c] == x) allowed[x] = false;

            int br = (r / boxSize) * boxSize, bc = (c / boxSize) * boxSize;
            for (int rr = br; rr < br + boxSize; rr++)
                for (int cc = bc; cc < bc + boxSize; cc++)
                    if (grid[rr][cc] == x) allowed[x] = false;
        }

        List<Integer> dom = new ArrayList<>();
        for (int x = 1; x <= N; x++)
            if (allowed[x]) dom.add(x);
        return dom;
    }

    private List<Integer> orderValuesLCV(int[][] grid, int r, int c) {
        List<Integer> domain = getDomain(grid, r, c);
        if (domain.size() <= 1) return domain;

        Map<Integer, Integer> impact = new HashMap<>();
        for (int val : domain) {
            grid[r][c] = val;
            int count = 0;
            for (int rr = 0; rr < N; rr++)
                for (int cc = 0; cc < N; cc++)
                    if (grid[rr][cc] == 0)
                        count += getDomain(grid, rr, cc).size();
            impact.put(val, count);
            grid[r][c] = 0;
        }

        domain.sort((a, b) -> impact.get(b) - impact.get(a));
        return domain;
    }

    private boolean isValid(int[][] grid, int row, int col, int val) {
        for (int c = 0; c < N; c++)
            if (grid[row][c] == val) return false;

        for (int r = 0; r < N; r++)
            if (grid[r][col] == val) return false;

        int br = (row / boxSize) * boxSize, bc = (col / boxSize) * boxSize;
        for (int r = br; r < br + boxSize; r++)
            for (int c = bc; c < bc + boxSize; c++)
                if (grid[r][c] == val) return false;

        return true;
    }
}
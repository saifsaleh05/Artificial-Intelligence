import java.util.*;

public class SudokuGenerator {
    private final int N;
    private final int boxSize;
    private final Random rnd;

    public SudokuGenerator(int N, Random rnd) {
        int b = (int) Math.round(Math.sqrt(N));
        if (b * b != N) throw new IllegalArgumentException("N must be a perfect square");
        this.N = N;
        this.boxSize = b;
        this.rnd = rnd;
    }
    public int[][] generateFullSolution() {
        int[][] grid = new int[N][N];
        for (int r = 0; r < N; r++) {
            int rowBase = (r * boxSize + (r / boxSize)) % N;
            for (int c = 0; c < N; c++) {
                grid[r][c] = (rowBase + c) % N + 1;
            }
        }

        int[] symPerm = new int[N + 1];
        List<Integer> symbols = new ArrayList<>();
        for (int v = 1; v <= N; v++) symbols.add(v);
        Collections.shuffle(symbols, rnd);
        for (int v = 1; v <= N; v++) symPerm[v] = symbols.get(v - 1);
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                grid[r][c] = symPerm[grid[r][c]];

        for (int band = 0; band < N; band += boxSize) {
            List<Integer> rows = new ArrayList<>();
            for (int i = 0; i < boxSize; i++) rows.add(band + i);
            Collections.shuffle(rows, rnd);
            grid = permuteRows(grid, rows, band);
        }

        for (int stack = 0; stack < N; stack += boxSize) {
            List<Integer> cols = new ArrayList<>();
            for (int i = 0; i < boxSize; i++) cols.add(stack + i);
            Collections.shuffle(cols, rnd);
            grid = permuteCols(grid, cols, stack);
        }

        {
            List<Integer> bands = new ArrayList<>();
            for (int b = 0; b < N; b += boxSize) bands.add(b);
            Collections.shuffle(bands, rnd);
            grid = permuteRowBands(grid, bands);
        }

        {
            List<Integer> stacks = new ArrayList<>();
            for (int s = 0; s < N; s += boxSize) stacks.add(s);
            Collections.shuffle(stacks, rnd);
            grid = permuteColStacks(grid, stacks);
        }

        return grid;
    }

    private int[][] permuteRows(int[][] grid, List<Integer> order, int bandStart) {
        int[][] out = new int[N][N];
        for (int r = 0; r < N; r++) out[r] = grid[r].clone();
        for (int i = 0; i < boxSize; i++) {
            out[bandStart + i] = grid[order.get(i)].clone();
        }
        return out;
    }

    private int[][] permuteCols(int[][] grid, List<Integer> order, int stackStart) {
        int[][] out = new int[N][N];
        for (int r = 0; r < N; r++) out[r] = grid[r].clone();
        for (int r = 0; r < N; r++) {
            for (int i = 0; i < boxSize; i++) {
                out[r][stackStart + i] = grid[r][order.get(i)];
            }
        }
        return out;
    }

    private int[][] permuteRowBands(int[][] grid, List<Integer> bandStarts) {
        int[][] out = new int[N][N];
        int idx = 0;
        for (int bs : bandStarts) {
            for (int i = 0; i < boxSize; i++) {
                out[idx++] = grid[bs + i].clone();
            }
        }
        return out;
    }

    private int[][] permuteColStacks(int[][] grid, List<Integer> stackStarts) {
        int[][] out = new int[N][N];
        for (int r = 0; r < N; r++) {
            int idx = 0;
            out[r] = new int[N];
            for (int ss : stackStarts) {
                for (int i = 0; i < boxSize; i++) {
                    out[r][idx++] = grid[r][ss + i];
                }
            }
        }
        return out;
    }

    public SudokuBoard generatePuzzle(String difficulty) {
        int cluesTarget;
        switch (difficulty.toLowerCase()) {
            case "easy":   cluesTarget = scaledCluesRange(44, 54); break;
            case "medium": cluesTarget = scaledCluesRange(32, 40); break;
            case "hard":   cluesTarget = scaledCluesRange(24, 32); break;
            default:       cluesTarget = scaleClues(36);
        }

        int[][] solution = generateFullSolution();
        int[][] puzzle = new int[N][N];
        for (int i = 0; i < N; i++) puzzle[i] = solution[i].clone();

        List<int[]> pairs = new ArrayList<>();
        boolean[][] visited = new boolean[N][N];
        for (int r = 0; r < N; r++) {
            for (int c = 0; c < N; c++) {
                if (visited[r][c]) continue;
                int rr = N - 1 - r, cc = N - 1 - c;
                visited[r][c] = true;
                visited[rr][cc] = true;
                pairs.add(new int[]{r, c, rr, cc});
            }
        }
        Collections.shuffle(pairs, rnd);

        final long timeLimitMs = (N == 9) ? 5L : 20L;
        final long maxCalls    = (N == 9) ? 120_000L : 300_000L;

        SudokuCSP tester = new SudokuCSP(N, true);

        int clues = N * N;
        int attempts = 0;
        int maxAttempts = pairs.size() * 2;

        for (int[] p : pairs) {
            if (clues <= cluesTarget) break;
            if (attempts++ > maxAttempts) break;

            int r1 = p[0], c1 = p[1], r2 = p[2], c2 = p[3];

            boolean sameCell = (r1 == r2 && c1 == c2);
            if (puzzle[r1][c1] == 0) continue;
            if (!sameCell && puzzle[r2][c2] == 0) continue;

            int b1 = puzzle[r1][c1];
            int b2 = sameCell ? 0 : puzzle[r2][c2];

            puzzle[r1][c1] = 0;
            if (!sameCell) puzzle[r2][c2] = 0;

            int[][] copy = new int[N][N];
            for (int i = 0; i < N; i++) copy[i] = puzzle[i].clone();

            boolean ok = tester.solveCSP(copy, maxCalls, timeLimitMs);
            if (ok) {
                clues -= sameCell ? 1 : 2;
            } else {
                puzzle[r1][c1] = b1;
                if (!sameCell) puzzle[r2][c2] = b2;
            }
        }

        SudokuBoard b = new SudokuBoard(puzzle);
        b.setFixedFromGrid();
        return b;
    }

    private int scaledCluesRange(int lo9x9, int hi9x9) {
        int lo = scaleClues(lo9x9);
        int hi = scaleClues(hi9x9);
        return rndBetween(lo, hi);
    }

    private int rndBetween(int a, int b) {
        return a + rnd.nextInt(Math.max(1, b - a + 1));
    }

    private int scaleClues(int base9x9Clues) {
        if (N == 9) return base9x9Clues;
        double factor = (N * N) / 81.0;
        return Math.max(1, (int) Math.round(base9x9Clues * factor));
    }
}

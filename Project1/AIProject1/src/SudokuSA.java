import java.util.*;

public class SudokuSA {
    private final int N;
    private final int boxSize;
    private final Random rnd;

    public static class SAResult {
        public SudokuBoard board;
        public int energy;
        public long timeMs;
        public int iterations;
    }

    public SudokuSA(int N, Random rnd) {
        int b = (int) Math.round(Math.sqrt(N));
        if (b * b != N) throw new IllegalArgumentException("N must be a perfect square");
        this.N = N;
        this.boxSize = b;
        this.rnd = rnd;
    }

    public int[][] generateInitialSolution(int[][] puzzle) {
        int[][] grid = new int[N][N];

        for (int r = 0; r < N; r++)
            System.arraycopy(puzzle[r], 0, grid[r], 0, N);

        for (int br = 0; br < N; br += boxSize) {
            for (int bc = 0; bc < N; bc += boxSize) {
                boolean[] present = new boolean[N + 1];
                List<int[]> emptyCells = new ArrayList<>();

                for (int r = br; r < br + boxSize; r++) {
                    for (int c = bc; c < bc + boxSize; c++) {
                        int v = grid[r][c];
                        if (v >= 1 && v <= N) present[v] = true;
                        else emptyCells.add(new int[]{r, c});
                    }
                }

                List<Integer> missing = new ArrayList<>();
                for (int v = 1; v <= N; v++)
                    if (!present[v]) missing.add(v);

                Collections.shuffle(missing, rnd);

                for (int i = 0; i < emptyCells.size() && i < missing.size(); i++) {
                    int[] rc = emptyCells.get(i);
                    grid[rc[0]][rc[1]] = missing.get(i);
                }
            }
        }
        return grid;
    }

    private int energy(int[][] grid) {
        return new SudokuBoard(grid).countViolations();
    }

    private int[][] neighborSwap(int[][] grid, boolean[][] fixed) {
        int[][] next = new int[N][N];
        for (int i = 0; i < N; i++)
            next[i] = grid[i].clone();

        int boxR = rnd.nextInt(N / boxSize);
        int boxC = rnd.nextInt(N / boxSize);
        int br = boxR * boxSize;
        int bc = boxC * boxSize;

        List<int[]> nonFixed = new ArrayList<>();
        for (int r = br; r < br + boxSize; r++)
            for (int c = bc; c < bc + boxSize; c++)
                if (!fixed[r][c]) nonFixed.add(new int[]{r, c});

        if (nonFixed.size() < 2) return next;

        int i = rnd.nextInt(nonFixed.size());
        int j = rnd.nextInt(nonFixed.size() - 1);
        if (j >= i) j++;

        int[] a = nonFixed.get(i);
        int[] b = nonFixed.get(j);

        int tmp = next[a[0]][a[1]];
        next[a[0]][a[1]] = next[b[0]][b[1]];
        next[b[0]][b[1]] = tmp;

        return next;
    }

    public SAResult solveSA(SudokuBoard puzzleBoard, double initialTemp, double coolingRate, int maxIterations) {
        SAResult res = new SAResult();

        int[][] current = generateInitialSolution(puzzleBoard.grid);
        boolean[][] fixed = puzzleBoard.fixed;

        int currentE = energy(current);
        long start = System.nanoTime();

        double T = initialTemp;
        int iter = 0;

        while (iter < maxIterations && currentE > 0 && T > 1e-9) {
            int[][] next = neighborSwap(current, fixed);
            int nextE = energy(next);

            if (nextE < currentE) {
                current = next;
                currentE = nextE;
            } else {
                double acceptProb = Math.exp((currentE - nextE) / Math.max(T, 1e-12));
                if (Math.random() < acceptProb) {
                    current = next;
                    currentE = nextE;
                }
            }

            T *= coolingRate;
            iter++;
        }

        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                if (puzzleBoard.fixed[r][c])
                    current[r][c] = puzzleBoard.grid[r][c];

        SudokuBoard result = new SudokuBoard(current);
        result.fixed = fixed;

        res.board = result;
        res.energy = currentE;
        res.iterations = iter;
        res.timeMs = (System.nanoTime() - start) / 1_000_000;

        return res;
    }
}
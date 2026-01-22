import java.util.Arrays;

public class SudokuBoard {
    public final int N;
    public final int boxSize;
    public int[][] grid;
    public boolean[][] fixed;

    public SudokuBoard(int N) {
        this.N = N;
        int b = (int) Math.round(Math.sqrt(N));
        if (b * b != N) throw new IllegalArgumentException("N must be a perfect square");
        this.boxSize = b;
        grid = new int[N][N];
        fixed = new boolean[N][N];
    }

    public SudokuBoard(int[][] initial) {
        this(initial.length);
        for (int i = 0; i < N; i++) {
            grid[i] = Arrays.copyOf(initial[i], N);
            for (int j = 0; j < N; j++) {
                fixed[i][j] = (grid[i][j] != 0);
            }
        }
    }

    public SudokuBoard copy() {
        SudokuBoard b = new SudokuBoard(N);
        for (int i = 0; i < N; i++) {
            b.grid[i] = Arrays.copyOf(this.grid[i], N);
            b.fixed[i] = Arrays.copyOf(this.fixed[i], N);
        }
        return b;
    }

    public void setFixedFromGrid() {
        for (int i = 0; i < N; i++)
            for (int j = 0; j < N; j++)
                fixed[i][j] = (grid[i][j] != 0);
    }

    public boolean isFixed(int row, int col) {
        return fixed[row][col];
    }

    public boolean isValidPlacement(int row, int col, int val) {
        if (val < 1 || val > N) return false;

        for (int c = 0; c < N; c++)
            if (c != col && grid[row][c] == val) return false;

        for (int r = 0; r < N; r++)
            if (r != row && grid[r][col] == val) return false;

        int br = (row / boxSize) * boxSize;
        int bc = (col / boxSize) * boxSize;
        for (int r = br; r < br + boxSize; r++)
            for (int c = bc; c < bc + boxSize; c++)
                if (!(r == row && c == col) && grid[r][c] == val) return false;

        return true;
    }

    public int countViolations() {
        int violations = 0;

        for (int r = 0; r < N; r++) {
            int[] cnt = new int[N + 1];
            for (int c = 0; c < N; c++) {
                int v = grid[r][c];
                if (v >= 1 && v <= N) cnt[v]++;
            }
            for (int v = 1; v <= N; v++)
                if (cnt[v] > 1) violations += cnt[v] - 1;
        }

        for (int c = 0; c < N; c++) {
            int[] cnt = new int[N + 1];
            for (int r = 0; r < N; r++) {
                int v = grid[r][c];
                if (v >= 1 && v <= N) cnt[v]++;
            }
            for (int v = 1; v <= N; v++)
                if (cnt[v] > 1) violations += cnt[v] - 1;
        }

        for (int br = 0; br < N; br += boxSize)
            for (int bc = 0; bc < N; bc += boxSize) {
                int[] cnt = new int[N + 1];
                for (int r = br; r < br + boxSize; r++)
                    for (int c = bc; c < bc + boxSize; c++) {
                        int v = grid[r][c];
                        if (v >= 1 && v <= N) cnt[v]++;
                    }
                for (int v = 1; v <= N; v++)
                    if (cnt[v] > 1) violations += cnt[v] - 1;
            }

        return violations;
    }

    public boolean isComplete() {
        for (int r = 0; r < N; r++)
            for (int c = 0; c < N; c++)
                if (grid[r][c] == 0) return false;
        return true;
    }

    public boolean isValidSolution() {
        return isComplete() && countViolations() == 0;
    }

    private String sym(int v) {
        if (v == 0) return ".";
        if (v <= 9) return Integer.toString(v);
        // Map 10..36 to A..Z (sufficient up to N=36; our use is N=16)
        return String.valueOf((char) ('A' + (v - 10)));
    }

    public void print() {
        for (int r = 0; r < N; r++) {
            if (r % boxSize == 0) {
                printHBorder();
            }
            for (int c = 0; c < N; c++) {
                if (c % boxSize == 0) System.out.print("| ");
                int v = grid[r][c];
                System.out.print(sym(v) + " ");
            }
            System.out.println("|");
        }
        printHBorder();
    }

    private void printHBorder() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < (2 * N + (N / boxSize) * 2 + 3); i++) sb.append("-");
        System.out.println(sb.toString());
    }
}
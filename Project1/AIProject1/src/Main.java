import java.util.Arrays;
import java.util.Locale;
import java.util.Random;
import java.util.Scanner;

public class Main {
    static final long GLOBAL_SEED = 42L;

    public static void main(String[] args) {
        Locale.setDefault(Locale.US);
        Scanner sc = new Scanner(System.in);
        Random globalRnd = new Random(GLOBAL_SEED);

        System.out.println("==============================================");
        System.out.println("   SUDOKU: MENU  ");
        System.out.println("==============================================");

        int N = menuChooseSize(sc);

        String difficulty = menuChooseDifficulty(sc);

        SudokuGenerator gen = new SudokuGenerator(N, globalRnd);
        SudokuBoard puzzle = gen.generatePuzzle(difficulty);

        System.out.println("\nGenerated Puzzle (" + N + "x" + N + ", " + difficulty + "):");
        puzzle.print();

        int algo = menuChooseAlgorithm(sc);

        switch (algo) {
            case 1:
                runCSP(puzzle, N, true);
                break;
            case 2:
                runCSP(puzzle, N, false);
                break;
            case 3:
                runSA(puzzle, N, sc);
                break;
            default:
                System.out.println("Unknown algorithm choice.");
        }

        System.out.println("\n==============================================");
        System.out.println("   END OF RUN — THANK YOU                     ");
        System.out.println("==============================================");
    }

    private static int menuChooseSize(Scanner sc) {
        while (true) {
            System.out.println("\nChoose board size:");
            System.out.println("  1) 9 x 9");
            System.out.println("  2) 16 x 16");
            System.out.print("Enter choice [1-2]: ");
            String s = sc.nextLine().trim();
            if (s.equals("1")) return 9;
            if (s.equals("2")) return 16;
            System.out.println("Invalid choice, please try again.");
        }
    }

    private static String menuChooseDifficulty(Scanner sc) {
        while (true) {
            System.out.println("\nChoose difficulty:");
            System.out.println("  1) easy");
            System.out.println("  2) medium");
            System.out.println("  3) hard");
            System.out.print("Enter choice [1-3]: ");
            String s = sc.nextLine().trim();
            if (s.equals("1")) return "easy";
            if (s.equals("2")) return "medium";
            if (s.equals("3")) return "hard";
            System.out.println("Invalid choice, please try again.");
        }
    }

    private static int menuChooseAlgorithm(Scanner sc) {
        while (true) {
            System.out.println("\nChoose algorithm:");
            System.out.println("  1) CSP (MRV + LCV)");
            System.out.println("  2) CSP (MRV only)");
            System.out.println("  3) Simulated Annealing (SA)");
            System.out.print("Enter choice [1-3]: ");
            String s = sc.nextLine().trim();
            if (s.equals("1") || s.equals("2") || s.equals("3")) return Integer.parseInt(s);
            System.out.println("Invalid choice, please try again.");
        }
    }

    private static void runCSP(SudokuBoard puzzle, int N, boolean useLCV) {
        SudokuCSP csp = new SudokuCSP(N, useLCV);

        int[][] gridCopy = copyGrid(puzzle.grid);
        System.out.println("\n--- Solving with CSP (MRV " + (useLCV ? "+ LCV" : "only") + ") ---");

        long t0 = System.nanoTime();
        boolean solved = csp.solveCSP(gridCopy);
        long t1 = System.nanoTime();

        long ns = t1 - t0;
        double ms = ns / 1_000_000.0;

        int cspViolations = new SudokuBoard(gridCopy).countViolations();

        System.out.println("CSP solved = " + solved);
        System.out.printf("CSP time   = %.6f ms (%d ns)%n", ms, ns);
        System.out.println("CSP violations = " + cspViolations);
        System.out.println("CSP calls = " + csp.getCalls());

        if (solved && cspViolations == 0) {
            System.out.println("CSP Solution:");
            new SudokuBoard(gridCopy).print();
        } else {
            System.out.println("No valid solution found by CSP with current settings.");
        }
    }

    private static void runSA(SudokuBoard puzzle, int N, Scanner sc) {
        System.out.println("\n--- Simulated Annealing Parameters (press Enter for defaults) ---");

        // Defaults tuned for snappy runs; 16x16 needs a bit more iterations
        double defaultT0 = 2.0;
        double defaultAlpha = (N == 16) ? 0.9995 : 0.999;
        int defaultMaxIter = (N == 16) ? 300_000 : 200_000;

        double T0 = promptDoubleOrDefault(sc, "Initial temperature T0", defaultT0);
        double alpha = promptDoubleOrDefault(sc, "Cooling rate alpha (0.99..0.9999)", defaultAlpha);
        int maxIter = promptIntOrDefault(sc, "Max iterations", defaultMaxIter);

        SudokuSA sa = new SudokuSA(N, new Random(GLOBAL_SEED));
        SudokuBoard puzzleForSA = puzzle.copy();
        puzzleForSA.setFixedFromGrid();

        long saStart = System.nanoTime();
        SudokuSA.SAResult res = sa.solveSA(puzzleForSA, T0, alpha, maxIter);
        long saEnd = System.nanoTime();

        long saNs = saEnd - saStart;
        double saMs = saNs / 1_000_000.0;

        System.out.println("\n--- SA Results ---");
        System.out.println("SA Final Energy (violations) = " + res.energy);
        System.out.printf("SA time       = %.6f ms (%d ns)%n", saMs, saNs);
        System.out.println("SA Iterations = " + res.iterations);
        System.out.println("SA Valid solution? " + res.board.isValidSolution());

        System.out.println("SA Result Grid:");
        res.board.print();
    }

    // ---------- Helpers ----------

    private static int[][] copyGrid(int[][] g) {
        int N = g.length;
        int[][] c = new int[N][N];
        for (int i = 0; i < N; i++)
            c[i] = Arrays.copyOf(g[i], N);
        return c;
    }

    private static double promptDoubleOrDefault(Scanner sc, String label, double defVal) {
        while (true) {
            System.out.print(label + " [" + defVal + "]: ");
            String s = sc.nextLine().trim();
            if (s.isEmpty()) return defVal;
            try {
                return Double.parseDouble(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number or press Enter for default.");
            }
        }
    }

    private static int promptIntOrDefault(Scanner sc, String label, int defVal) {
        while (true) {
            System.out.print(label + " [" + defVal + "]: ");
            String s = sc.nextLine().trim();
            if (s.isEmpty()) return defVal;
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid integer or press Enter for default.");
            }
        }
    }
}
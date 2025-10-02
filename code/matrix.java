import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class matrix {
    private static final int MAX_SIZE = 512;
    private static final String RESULTS_PATH = "../results/java";
    private static final String BENCHMARKS_PATH = "../benchmarks";

    // Matrix class to hold 2D integer arrays
    static class Matrix {
        int[][] data;
        int size;

        Matrix(int size) {
            this.size = size;
            this.data = new int[size][size];
        }

        Matrix(int[][] data) {
            this.data = data;
            this.size = data.length;
        }
    }

    // Benchmark result structure
    static class BenchmarkResult {
        int size;
        double timeSeconds;
        double memoryMB;
        double cpuPercent;

        BenchmarkResult(int size, double timeSeconds, double memoryMB, double cpuPercent) {
            this.size = size;
            this.timeSeconds = timeSeconds;
            this.memoryMB = memoryMB;
            this.cpuPercent = cpuPercent;
        }
    }

    // Load a matrix from a text file
    public static Matrix loadMatrixFromFile(String filepath) {
        List<List<Integer>> matrixList = new ArrayList<>();
        
        try (BufferedReader reader = Files.newBufferedReader(Paths.get(filepath))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] values = line.trim().split("\\s+");
                List<Integer> row = new ArrayList<>();
                
                for (String value : values) {
                    if (!value.isEmpty()) {
                        row.add(Integer.parseInt(value));
                    }
                }
                
                if (!row.isEmpty()) {
                    matrixList.add(row);
                }
            }
        } catch (IOException e) {
            System.err.println("Error: Could not open file " + filepath);
            return null;
        }

        if (matrixList.isEmpty()) {
            return null;
        }

        int size = matrixList.size();
        int[][] matrix = new int[size][size];
        
        for (int i = 0; i < size; i++) {
            List<Integer> row = matrixList.get(i);
            for (int j = 0; j < row.size() && j < size; j++) {
                matrix[i][j] = row.get(j);
            }
        }

        return new Matrix(matrix);
    }

    // Load matrices for all sizes up to max_size (powers of 2)
    public static List<Object[]> loadMatrices(int maxSize) {
        List<Object[]> matrices = new ArrayList<>();
        int size = 2;

        while (size <= maxSize) {
            String matrixDir = "../input/" + size;
            String matrix1Path = matrixDir + "/1.txt";
            String matrix2Path = matrixDir + "/2.txt";

            if (Files.exists(Paths.get(matrix1Path)) && Files.exists(Paths.get(matrix2Path))) {
                Matrix matrix1 = loadMatrixFromFile(matrix1Path);
                Matrix matrix2 = loadMatrixFromFile(matrix2Path);

                if (matrix1 != null && matrix2 != null) {
                    matrices.add(new Object[]{matrix1, matrix2, size});
                    System.out.println("Loaded matrices for size " + size);
                }
            } else {
                System.out.println("Warning: Matrix files not found for size " + size);
            }

            size *= 2;
        }

        return matrices;
    }

    // Matrix multiplication function
    public static Matrix matrixMultiplication(Matrix A, Matrix B, int n) {
        Matrix C = new Matrix(n);

        for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
                for (int k = 0; k < n; k++) {
                    C.data[i][j] += A.data[i][k] * B.data[k][j];
                }
            }
        }

        return C;
    }

    // Save matrix to file
    public static void saveMatrixToFile(Matrix matrix, String filepath) {
        try {
            // Create directory if it doesn't exist
            Path filePath = Paths.get(filepath);
            Files.createDirectories(filePath.getParent());

            try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(filePath))) {
                for (int i = 0; i < matrix.size; i++) {
                    for (int j = 0; j < matrix.size; j++) {
                        if (j > 0) writer.print(" ");
                        writer.print(matrix.data[i][j]);
                    }
                    writer.println();
                }
            }
        } catch (IOException e) {
            System.err.println("Error: Could not create file " + filepath);
        }
    }

    // Get memory usage in MB
    public static double getMemoryUsageMB() {
        Runtime runtime = Runtime.getRuntime();
        long totalMemory = runtime.totalMemory();
        long freeMemory = runtime.freeMemory();
        long usedMemory = totalMemory - freeMemory;
        return usedMemory / (1024.0 * 1024.0);
    }

    // Benchmark matrix multiplication
    public static Object[] benchmarkMatrixMultiplication(Matrix A, Matrix B, int size) {
        // Get initial measurements
        double initialMemory = getMemoryUsageMB();
        long initialCpuTime = System.nanoTime();

        // Perform matrix multiplication with time measurement
        long startTime = System.nanoTime();
        Matrix result = matrixMultiplication(A, B, size);
        long endTime = System.nanoTime();

        // Calculate metrics
        double timeTaken = (endTime - startTime) / 1_000_000_000.0; // Convert to seconds

        double finalMemory = getMemoryUsageMB();
        double memoryUsed = Math.max(0.0, finalMemory - initialMemory);

        long finalCpuTime = System.nanoTime();
        double cpuTimeUsed = (finalCpuTime - initialCpuTime) / 1_000_000_000.0;
        double cpuPercent = (cpuTimeUsed / timeTaken) * 100.0; // CPU percentage

        return new Object[]{result, timeTaken, memoryUsed, cpuPercent};
    }

    // Run benchmarks on all matrix pairs and save results
    public static void benchmark(List<Object[]> matrices, String resultsPath, String benchmarksPath) {
        try {
            // Ensure directories exist
            Files.createDirectories(Paths.get(resultsPath));
            Files.createDirectories(Paths.get(benchmarksPath));

            List<BenchmarkResult> benchmarkResults = new ArrayList<>();

            for (Object[] matrixData : matrices) {
                Matrix matrix1 = (Matrix) matrixData[0];
                Matrix matrix2 = (Matrix) matrixData[1];
                int size = (Integer) matrixData[2];

                System.out.println("Benchmarking size " + size + "...");

                // Run benchmark
                Object[] benchmarkData = benchmarkMatrixMultiplication(matrix1, matrix2, size);
                Matrix resultMatrix = (Matrix) benchmarkData[0];
                double timeTaken = (Double) benchmarkData[1];
                double memoryMB = (Double) benchmarkData[2];
                double cpuPercent = (Double) benchmarkData[3];

                // Save result matrix
                String resultFilepath = resultsPath + "/" + size + ".txt";
                saveMatrixToFile(resultMatrix, resultFilepath);

                // Store benchmark data
                benchmarkResults.add(new BenchmarkResult(size, timeTaken, memoryMB, cpuPercent));

                System.out.printf("Size %d: Time=%.4fs, Memory=%.2fMB, CPU=%.1f%%%n",
                    size, timeTaken, memoryMB, cpuPercent);
            }

            // Save benchmark results
            String benchmarkFilepath = benchmarksPath + "/java.txt";
            try (PrintWriter writer = new PrintWriter(Files.newBufferedWriter(Paths.get(benchmarkFilepath)))) {
                writer.println("Size\tTime(s)\tMemory(MB)\tCPU(%)");

                for (BenchmarkResult result : benchmarkResults) {
                    writer.printf("%d\t%.4f\t%.2f\t%.1f%n",
                        result.size, result.timeSeconds, result.memoryMB, result.cpuPercent);
                }

                System.out.println("Benchmark results saved to: " + benchmarkFilepath);
            }
        } catch (IOException e) {
            System.err.println("Error creating directories or files: " + e.getMessage());
        }
    }

    public static void main(String[] args) {
        // Check if MAX_SIZE is provided as command-line argument
        int MAX_SIZE = 512; // Default value
        if (args.length > 0) {
            try {
                MAX_SIZE = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.err.println("Error: MAX_SIZE must be an integer");
                System.exit(1);
            }
        }

        System.out.println("Running Java benchmark with MAX_SIZE=" + MAX_SIZE);

        List<Object[]> matrices = loadMatrices(MAX_SIZE);

        if (matrices.isEmpty()) {
            System.err.println("No matrices were loaded. Check if matrix files exist.");
            System.exit(1);
        }

        benchmark(matrices, RESULTS_PATH, BENCHMARKS_PATH);

        System.out.println("Benchmark complete. Results written to: " + RESULTS_PATH +
            "/, benchmarks written to: " + BENCHMARKS_PATH + "/java.txt");
    }
}
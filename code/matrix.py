import os
import time
import psutil
import tracemalloc
import sys
from typing import List, Tuple

Matrix = List[List[int]]

def load_matrix_from_file(filepath: str) -> Matrix:
    matrix = []
    with open(filepath, 'r') as f:
        for line in f:
            row = [int(x) for x in line.strip().split()]
            matrix.append(row)
    return matrix

def load_matrices(max_size: int) -> List[Tuple[Matrix, Matrix, int]]:
    matrices = []
    size = 2
    
    while size <= max_size:
        matrix_dir = f"../input/{size}"
        matrix1_path = os.path.join(matrix_dir, "1.txt")
        matrix2_path = os.path.join(matrix_dir, "2.txt")
        
        if os.path.exists(matrix1_path) and os.path.exists(matrix2_path):
            matrix1 = load_matrix_from_file(matrix1_path)
            matrix2 = load_matrix_from_file(matrix2_path)
            matrices.append((matrix1, matrix2, size))
            print(f"Loaded matrices for size {size}")
        else:
            print(f"Warning: Matrix files not found for size {size}")
        
        size *= 2
    
    return matrices

def matrix_multiplication(A: Matrix, B: Matrix, n: int) -> Matrix:
    C = [[0 for _ in range(n)] for _ in range(n)]

    for i in range(n):
        for j in range(n):
            for k in range(n):
                C[i][j] += A[i][k] * B[k][j]
            
    return C

def save_matrix_to_file(matrix: Matrix, filepath: str) -> None:
    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    with open(filepath, 'w') as f:
        for row in matrix:
            f.write(' '.join(map(str, row)) + '\n')

def benchmark_matrix_multiplication(A: Matrix, B: Matrix, size: int) -> Tuple[Matrix, float, float, float]:
    # Start memory tracking
    tracemalloc.start()
    
    # Get process for CPU monitoring
    process = psutil.Process()
    
    # Start CPU monitoring (interval-based measurement)
    cpu_start_time = time.time()
    process.cpu_percent()  # First call to initialize
    
    # Perform matrix multiplication with time measurement
    start_time = time.time()
    result = matrix_multiplication(A, B, size)
    end_time = time.time()
    
    # Get CPU usage over the operation period
    cpu_percent = process.cpu_percent()  # This gives usage since last call
    
    # Alternative: System-wide CPU during operation
    # cpu_percent = psutil.cpu_percent(interval=None)  # System-wide
    
    # Get peak memory usage
    current, peak = tracemalloc.get_traced_memory()
    tracemalloc.stop()
    memory_peak_mb = peak / 1024 / 1024  # Convert bytes to MB
    
    time_taken = end_time - start_time
    
    return result, time_taken, memory_peak_mb, cpu_percent

def benchmark(matrices: List[Tuple[Matrix, Matrix, int]], results_path: str, benchmarks_path: str) -> None:
    # Ensure directories exist
    os.makedirs(results_path, exist_ok=True)
    os.makedirs(benchmarks_path, exist_ok=True)
    
    benchmark_results = []
    
    for matrix1, matrix2, size in matrices:
        print(f"Benchmarking size {size}...")
        
        # Run benchmark
        result_matrix, time_taken, memory_peak_mb, cpu_percent = benchmark_matrix_multiplication(
            matrix1, matrix2, size
        )
        
        # Save result matrix
        result_filepath = f"{results_path}/{size}.txt"
        save_matrix_to_file(result_matrix, result_filepath)
        
        # Store benchmark data
        benchmark_results.append({
            'size': size,
            'time_seconds': time_taken,
            'memory_peak_mb': memory_peak_mb,
            'cpu_percent': cpu_percent
        })
        
        print(f"Size {size}: Time={time_taken:.4f}s, Memory={memory_peak_mb:.2f}MB, CPU={cpu_percent:.1f}%")
    
    # Save benchmark results
    benchmark_filepath = f"{benchmarks_path}/python.txt"
    with open(benchmark_filepath, 'w') as f:
        f.write("Size\tTime(s)\tMemory(MB)\tCPU(%)\n")
        for result in benchmark_results:
            f.write(f"{result['size']}\t{result['time_seconds']:.4f}\t"
                   f"{result['memory_peak_mb']:.2f}\t{result['cpu_percent']:.1f}\n")
    
    print(f"Benchmark results saved to: {benchmark_filepath}")

def main() -> None:
    # Check if MAX_SIZE is provided as command-line argument
    if len(sys.argv) > 1:
        try:
            MAX_SIZE = int(sys.argv[1])
        except ValueError:
            print("Error: MAX_SIZE must be an integer")
            sys.exit(1)
    else:
        MAX_SIZE = 512  # Default value
    
    RESULTS_PATH = "../results/python"
    BENCHMARKS_PATH = "../benchmarks"
    
    print(f"Running Python benchmark with MAX_SIZE={MAX_SIZE}")
    
    matrices = load_matrices(MAX_SIZE)
    
    if not matrices:
        raise SystemExit("No matrices were loaded. Check if matrix files exist.")
    
    benchmark(matrices, RESULTS_PATH, BENCHMARKS_PATH)
    
    print(f"Benchmark complete. Results written to: {RESULTS_PATH}/, benchmarks written to: {BENCHMARKS_PATH}/python.txt")

if __name__ == "__main__":
    main()
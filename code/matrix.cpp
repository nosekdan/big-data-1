#include <iostream>
#include <fstream>
#include <vector>
#include <string>
#include <chrono>
#include <filesystem>
#include <sstream>
#include <iomanip>
#include <sys/resource.h>

using Matrix = std::vector<std::vector<int>>;
using namespace std;
using namespace std::chrono;

// Load a matrix from a text file
Matrix load_matrix_from_file(const string& filepath) {
    Matrix matrix;
    ifstream file(filepath);
    
    if (!file.is_open()) {
        cerr << "Error: Could not open file " << filepath << endl;
        return matrix;
    }
    
    string line;
    while (getline(file, line)) {
        vector<int> row;
        istringstream iss(line);
        int value;
        
        while (iss >> value) {
            row.push_back(value);
        }
        
        if (!row.empty()) {
            matrix.push_back(row);
        }
    }
    
    file.close();
    return matrix;
}

// Load matrices for all sizes up to max_size (powers of 2)
vector<tuple<Matrix, Matrix, int>> load_matrices(int max_size) {
    vector<tuple<Matrix, Matrix, int>> matrices;
    int size = 2;
    
    while (size <= max_size) {
        string matrix_dir = "../input/" + to_string(size);
        string matrix1_path = matrix_dir + "/1.txt";
        string matrix2_path = matrix_dir + "/2.txt";
        
        if (filesystem::exists(matrix1_path) && filesystem::exists(matrix2_path)) {
            Matrix matrix1 = load_matrix_from_file(matrix1_path);
            Matrix matrix2 = load_matrix_from_file(matrix2_path);
            
            if (!matrix1.empty() && !matrix2.empty()) {
                matrices.push_back(make_tuple(matrix1, matrix2, size));
                cout << "Loaded matrices for size " << size << endl;
            }
        } else {
            cout << "Warning: Matrix files not found for size " << size << endl;
        }
        
        size *= 2;
    }
    
    return matrices;
}

// Matrix multiplication function
Matrix matrix_multiplication(const Matrix& A, const Matrix& B, int n) {
    Matrix C(n, vector<int>(n, 0));
    
    for (int i = 0; i < n; i++) {
        for (int j = 0; j < n; j++) {
            for (int k = 0; k < n; k++) {
                C[i][j] += A[i][k] * B[k][j];
            }
        }
    }
    
    return C;
}

// Save matrix to file
void save_matrix_to_file(const Matrix& matrix, const string& filepath) {
    // Create directory if it doesn't exist
    filesystem::path file_path(filepath);
    filesystem::create_directories(file_path.parent_path());
    
    ofstream file(filepath);
    if (!file.is_open()) {
        cerr << "Error: Could not create file " << filepath << endl;
        return;
    }
    
    for (const auto& row : matrix) {
        for (size_t i = 0; i < row.size(); ++i) {
            if (i > 0) file << " ";
            file << row[i];
        }
        file << "\n";
    }
    
    file.close();
}

// Get memory usage in MB
double get_memory_usage_mb() {
    struct rusage usage;
    getrusage(RUSAGE_SELF, &usage);
    // ru_maxrss is in kilobytes on Linux, bytes on macOS
    #ifdef __APPLE__
        return usage.ru_maxrss / 1024.0 / 1024.0;  // Convert bytes to MB
    #else
        return usage.ru_maxrss / 1024.0;  // Convert KB to MB
    #endif
}

// Get CPU time in seconds
double get_cpu_time() {
    struct rusage usage;
    getrusage(RUSAGE_SELF, &usage);
    return usage.ru_utime.tv_sec + usage.ru_utime.tv_usec / 1000000.0 +
           usage.ru_stime.tv_sec + usage.ru_stime.tv_usec / 1000000.0;
}

// Benchmark matrix multiplication
tuple<Matrix, double, double, double> benchmark_matrix_multiplication(
    const Matrix& A, const Matrix& B, int size) {
    
    // Get initial measurements
    double initial_memory = get_memory_usage_mb();
    double initial_cpu_time = get_cpu_time();
    
    // Perform matrix multiplication with time measurement
    auto start_time = high_resolution_clock::now();
    Matrix result = matrix_multiplication(A, B, size);
    auto end_time = high_resolution_clock::now();
    
    // Calculate metrics
    auto duration = duration_cast<microseconds>(end_time - start_time);
    double time_taken = duration.count() / 1000000.0;  // Convert to seconds
    
    double final_memory = get_memory_usage_mb();
    double memory_used = max(0.0, final_memory - initial_memory);
    
    double final_cpu_time = get_cpu_time();
    double cpu_time_used = final_cpu_time - initial_cpu_time;
    double cpu_percent = (cpu_time_used / time_taken) * 100.0;  // CPU percentage
    
    return make_tuple(result, time_taken, memory_used, cpu_percent);
}

// Benchmark results structure
struct BenchmarkResult {
    int size;
    double time_seconds;
    double memory_mb;
    double cpu_percent;
};

// Run benchmarks on all matrix pairs and save results
void benchmark(const vector<tuple<Matrix, Matrix, int>>& matrices,
               const string& results_path, const string& benchmarks_path) {
    
    // Ensure directories exist
    filesystem::create_directories(results_path);
    filesystem::create_directories(benchmarks_path);
    
    vector<BenchmarkResult> benchmark_results;
    
    for (const auto& [matrix1, matrix2, size] : matrices) {
        cout << "Benchmarking size " << size << "..." << endl;
        
        // Run benchmark
        auto [result_matrix, time_taken, memory_mb, cpu_percent] = 
            benchmark_matrix_multiplication(matrix1, matrix2, size);
        
        // Save result matrix
        string result_filepath = results_path + "/" + to_string(size) + ".txt";
        save_matrix_to_file(result_matrix, result_filepath);
        
        // Store benchmark data
        benchmark_results.push_back({size, time_taken, memory_mb, cpu_percent});
        
        cout << fixed << setprecision(4);
        cout << "Size " << size << ": Time=" << time_taken 
             << "s, Memory=" << setprecision(2) << memory_mb 
             << "MB, CPU=" << setprecision(1) << cpu_percent << "%" << endl;
    }
    
    // Save benchmark results
    string benchmark_filepath = benchmarks_path + "/cpp.txt";
    ofstream benchmark_file(benchmark_filepath);
    
    if (benchmark_file.is_open()) {
        benchmark_file << "Size\tTime(s)\tMemory(MB)\tCPU(%)\n";
        
        for (const auto& result : benchmark_results) {
            benchmark_file << fixed << setprecision(4);
            benchmark_file << result.size << "\t" 
                          << result.time_seconds << "\t"
                          << setprecision(2) << result.memory_mb << "\t"
                          << setprecision(1) << result.cpu_percent << "\n";
        }
        
        benchmark_file.close();
        cout << "Benchmark results saved to: " << benchmark_filepath << endl;
    } else {
        cerr << "Error: Could not create benchmark file " << benchmark_filepath << endl;
    }
}

int main(int argc, char* argv[]) {
    // Check if MAX_SIZE is provided as command-line argument
    int MAX_SIZE = 512; // Default value
    if (argc > 1) {
        MAX_SIZE = atoi(argv[1]);
        if (MAX_SIZE <= 0) {
            cerr << "Error: MAX_SIZE must be a positive integer" << endl;
            return 1;
        }
    }
    
    const string RESULTS_PATH = "../results/cpp";
    const string BENCHMARKS_PATH = "../benchmarks";
    
    cout << "Running C++ benchmark with MAX_SIZE=" << MAX_SIZE << endl;
    
    vector<tuple<Matrix, Matrix, int>> matrices = load_matrices(MAX_SIZE);
    
    if (matrices.empty()) {
        cerr << "No matrices were loaded. Check if matrix files exist." << endl;
        return 1;
    }
    
    benchmark(matrices, RESULTS_PATH, BENCHMARKS_PATH);
    
    cout << "Benchmark complete. Results written to: " << RESULTS_PATH 
         << "/, benchmarks written to: " << BENCHMARKS_PATH << "/cpp.txt" << endl;
    
    return 0;
}




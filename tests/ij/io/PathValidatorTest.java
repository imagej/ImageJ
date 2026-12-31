package ij.io;

import java.io.File;

/**
 * Simple test for PathValidator functionality.
 * Run with: java -cp build ij.io.PathValidatorTest
 */
public class PathValidatorTest {
	
	public static void main(String[] args) {
		System.out.println("Testing PathValidator...\n");
		
		// Test 1: Valid path
		String validPath = "C:/Github/ImageJ/test.txt";
		String result = PathValidator.validateReadPath(validPath);
		System.out.println("Test 1 - Valid path:");
		System.out.println("  Input: " + validPath);
		System.out.println("  Result: " + (result != null ? "PASS" : "FAIL (null is OK if file doesn't exist)"));
		
		// Test 2: Path with traversal attempt
		String traversalPath = "C:/Github/ImageJ/../test.txt";
		result = PathValidator.validateReadPath(traversalPath);
		System.out.println("\nTest 2 - Path traversal attempt:");
		System.out.println("  Input: " + traversalPath);
		System.out.println("  Canonical: " + (result != null ? result : "null"));
		System.out.println("  Should resolve to: C:/Github/test.txt");
		
		// Test 3: Write path validation with base directory
		String baseDir = "C:/Github/ImageJ/";
		String safeWritePath = baseDir + "output.txt";
		result = PathValidator.validateWritePath(safeWritePath, baseDir);
		System.out.println("\nTest 3 - Safe write path:");
		System.out.println("  Base: " + baseDir);
		System.out.println("  Path: " + safeWritePath);
		System.out.println("  Result: " + (result != null ? "PASS" : "FAIL"));
		
		// Test 4: Write path outside base directory
		String unsafeWritePath = "C:/Github/ImageJ/../outside.txt";
		result = PathValidator.validateWritePath(unsafeWritePath, baseDir);
		System.out.println("\nTest 4 - Unsafe write path (outside base):");
		System.out.println("  Base: " + baseDir);
		System.out.println("  Path: " + unsafeWritePath);
		System.out.println("  Result: " + (result == null ? "PASS (blocked)" : "FAIL (should be blocked)"));
		
		// Test 5: Normalize path
		String normalizePath = "C:/Github/ImageJ/./test/../test.txt";
		String normalized = PathValidator.normalizePath(normalizePath);
		System.out.println("\nTest 5 - Path normalization:");
		System.out.println("  Input: " + normalizePath);
		System.out.println("  Normalized: " + normalized);
		
		// Test 6: Get parent directory
		String parentPath = PathValidator.getParentDirectory("C:/Github/ImageJ/test.txt");
		System.out.println("\nTest 6 - Parent directory:");
		System.out.println("  Input: C:/Github/ImageJ/test.txt");
		System.out.println("  Parent: " + parentPath);
		
		System.out.println("\n--- Tests complete ---");
	}
}

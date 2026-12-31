package ij.io;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import ij.IJ;
import ij.Prefs;

/**
 * Utility class for validating file paths to prevent path traversal attacks.
 * Ensures that file operations stay within allowed directories.
 */
public class PathValidator {

	/**
	 * Validates and canonicalizes a file path to prevent path traversal attacks.
	 * 
	 * @param path The path to validate
	 * @param allowedBaseDir Optional base directory that the path must be within. If null, only canonicalization is performed.
	 * @return The canonical path if valid, null if invalid
	 */
	public static String validatePath(String path, String allowedBaseDir) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		
		try {
			// Create File object and get canonical path
			File file = new File(path);
			String canonicalPath = file.getCanonicalPath();
			
			// If a base directory is specified, ensure the path is within it
			if (allowedBaseDir != null && !allowedBaseDir.isEmpty()) {
				File baseDir = new File(allowedBaseDir);
				String canonicalBaseDir = baseDir.getCanonicalPath();
				
				// Ensure base directory ends with separator for proper prefix matching
				if (!canonicalBaseDir.endsWith(File.separator)) {
					canonicalBaseDir = canonicalBaseDir + File.separator;
				}
				
				// Check if canonical path starts with the allowed base directory
				if (!canonicalPath.startsWith(canonicalBaseDir)) {
					IJ.log("Warning: Path traversal attempt blocked: " + path);
					IJ.log("  Canonical path: " + canonicalPath);
					IJ.log("  Allowed base: " + canonicalBaseDir);
					return null;
				}
			}
			
			return canonicalPath;
			
		} catch (IOException e) {
			IJ.log("Error canonicalizing path: " + path);
			IJ.log("  " + e.getMessage());
			return null;
		}
	}
	
	/**
	 * Validates that a file path is safe to read (for opening files).
	 * 
	 * @param path The path to validate
	 * @return The canonical path if valid, null if invalid
	 */
	public static String validateReadPath(String path) {
		// For reading, we can be more permissive - just canonicalize to resolve symlinks and ..
		return validatePath(path, null);
	}
	
	/**
	 * Validates that a file path is safe to write within a specific directory.
	 * 
	 * @param path The path to validate
	 * @param allowedBaseDir The directory where writes are allowed
	 * @return The canonical path if valid, null if invalid
	 */
	public static String validateWritePath(String path, String allowedBaseDir) {
		if (allowedBaseDir == null || allowedBaseDir.isEmpty()) {
			// If no base directory specified, just canonicalize
			return validatePath(path, null);
		}
		return validatePath(path, allowedBaseDir);
	}
	
	/**
	 * Checks if a directory exists and is accessible.
	 * 
	 * @param dirPath The directory path to check
	 * @return true if the directory exists and is accessible
	 */
	public static boolean isAccessibleDirectory(String dirPath) {
		if (dirPath == null || dirPath.isEmpty()) {
			return false;
		}
		
		try {
			File dir = new File(dirPath);
			return dir.exists() && dir.isDirectory() && dir.canRead();
		} catch (Exception e) {
			return false;
		}
	}
	
	/**
	 * Ensures a directory exists, creating it if necessary.
	 * 
	 * @param dirPath The directory path to ensure exists
	 * @return true if the directory exists or was created successfully
	 */
	public static boolean ensureDirectoryExists(String dirPath) {
		if (dirPath == null || dirPath.isEmpty()) {
			return false;
		}
		
		try {
			File dir = new File(dirPath);
			if (dir.exists()) {
				return dir.isDirectory();
			}
			return dir.mkdirs();
		} catch (Exception e) {
			IJ.log("Error creating directory: " + dirPath);
			IJ.log("  " + e.getMessage());
			return false;
		}
	}
	
	/**
	 * Normalizes a path by resolving "." and ".." components without following symlinks.
	 * This is useful for displaying normalized paths to users.
	 * 
	 * @param path The path to normalize
	 * @return The normalized path, or null if the path is invalid
	 */
	public static String normalizePath(String path) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		
		try {
			Path p = Paths.get(path);
			Path normalized = p.normalize();
			return normalized.toString();
		} catch (Exception e) {
			return null;
		}
	}
	
	/**
	 * Gets the parent directory of a path in a safe manner.
	 * 
	 * @param path The file path
	 * @return The parent directory path, or null if none exists
	 */
	public static String getParentDirectory(String path) {
		if (path == null || path.isEmpty()) {
			return null;
		}
		
		try {
			File file = new File(path);
			File parent = file.getParentFile();
			if (parent != null) {
				String parentPath = parent.getAbsolutePath();
				// Ensure path ends with separator
				if (!parentPath.endsWith(File.separator)) {
					parentPath = parentPath + File.separator;
				}
				return parentPath;
			}
			return null;
		} catch (Exception e) {
			return null;
		}
	}
}

package com.sagar.pocketserver;

import java.io.File;

/**
 * FileManager provides safe file access operations for the HTTP server.
 * It manages the shared root directory and validates file paths.
 */
public class FileManager {

    private File sharedRoot;

    public FileManager(File sharedRoot) {
        this.sharedRoot = sharedRoot;
    }

    public File getSharedRoot() {
        return sharedRoot;
    }

    public void setSharedRoot(File sharedRoot) {
        this.sharedRoot = sharedRoot;
    }

    /**
     * Ensures the shared root directory exists, creating it if necessary.
     * Returns true if the directory is available, false otherwise.
     */
    public boolean ensureSharedRoot() {
        if (sharedRoot == null) {
            return false;
        }
        if (!sharedRoot.exists()) {
            return sharedRoot.mkdirs();
        }
        return sharedRoot.isDirectory();
    }

    /**
     * Checks whether the given path is safely within the shared root.
     */
    public boolean isPathSafe(String path) {
        if (sharedRoot == null || path == null) {
            return false;
        }
        try {
            File canonicalRoot = sharedRoot.getCanonicalFile();
            File resolved = new File(canonicalRoot, path);
            File canonicalResolved = resolved.getCanonicalFile();
            String rootPath = canonicalRoot.getPath();
            if (!rootPath.endsWith(File.separator)) {
                rootPath += File.separator;
            }
            String resolvedPath = canonicalResolved.getPath();
            return resolvedPath.startsWith(rootPath);
        } catch (Exception e) {
            return false;
        }
    }
}

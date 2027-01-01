package com.sagar.pocketserver;

import java.io.File;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * HttpServer manages the lifecycle of a lightweight HTTP file server.
 * It listens on a ServerSocket and dispatches incoming connections to
 * ClientHandler instances running on a fixed thread pool.
 */
public class HttpServer {

    private static final int DEFAULT_PORT = 8080;
    private static final int MAX_WORKER_THREADS = 10;

    private int port;
    private ServerSocket serverSocket;
    private boolean running;
    private Thread acceptThread;
    private ExecutorService executor;
    private File sharedRoot;
    private HttpServerListener listener;

    public interface HttpServerListener {
        void onServerStarted(String ip, int port);
        void onServerStopped();
        void onServerError(String message);
    }

    public HttpServer(File sharedRoot) {
        this(DEFAULT_PORT, sharedRoot);
    }

    public HttpServer(int port, File sharedRoot) {
        this.port = port;
        this.sharedRoot = sharedRoot;
        this.running = false;
        this.serverSocket = null;
        this.acceptThread = null;
        this.executor = null;
        this.listener = null;
    }

    public void setListener(HttpServerListener listener) {
        this.listener = listener;
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    public File getSharedRoot() {
        return sharedRoot;
    }

    /**
     * Starts the HTTP server on the configured port.
     * Must be called from a background thread (not the UI thread).
     */
    public synchronized void start() {
        if (running) {
            if (listener != null) {
                listener.onServerError("Server is already running.");
            }
            return;
        }

        try {
            // Ensure shared root exists
            if (sharedRoot == null) {
                throw new IOException("Shared directory is not configured.");
            }
            if (!sharedRoot.exists()) {
                boolean created = sharedRoot.mkdirs();
                if (!created) {
                    throw new IOException("Cannot create shared directory: " + sharedRoot.getAbsolutePath());
                }
            }
            if (!sharedRoot.isDirectory()) {
                throw new IOException("Shared path is not a directory: " + sharedRoot.getAbsolutePath());
            }

            serverSocket = new ServerSocket(port);
            serverSocket.setReuseAddress(true);
            running = true;
            executor = Executors.newFixedThreadPool(MAX_WORKER_THREADS);

            acceptThread = new Thread(new AcceptLoop(), "HttpServer-Accept");
            acceptThread.start();

            if (listener != null) {
                listener.onServerStarted(null, port);
            }
        } catch (IOException e) {
            running = false;
            serverSocket = null;
            executor = null;
            if (listener != null) {
                listener.onServerError(e.getMessage());
            }
        }
    }

    /**
     * Stops the HTTP server, closes the listening socket and shuts down
     * worker threads. Safe to call multiple times.
     */
    public synchronized void stop() {
        if (!running) {
            return;
        }

        running = false;

        // Close the listening socket to unblock accept()
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                // Ignore close errors during shutdown
            }
            serverSocket = null;
        }

        // Shutdown the executor (interrupts worker tasks)
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }

        // Wait for accept thread to finish
        if (acceptThread != null) {
            try {
                acceptThread.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            acceptThread = null;
        }

        if (listener != null) {
            listener.onServerStopped();
        }
    }

    private class AcceptLoop implements Runnable {
        @Override
        public void run() {
            while (running && serverSocket != null && !serverSocket.isClosed()) {
                try {
                    Socket clientSocket = serverSocket.accept();
                    if (!running) {
                        clientSocket.close();
                        break;
                    }
                    executor.execute(new ClientHandler(clientSocket, sharedRoot));
                } catch (IOException e) {
                    if (running) {
                        // Socket may have been closed by stop()
                        if (listener != null) {
                            listener.onServerError("Accept error: " + e.getMessage());
                        }
                    }
                    break;
                }
            }
        }
    }
}

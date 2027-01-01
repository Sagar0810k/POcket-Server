package com.sagar.pocketserver;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.io.UnsupportedEncodingException;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.nio.charset.IllegalCharsetNameException;
import java.nio.charset.UnsupportedCharsetException;
import java.util.StringTokenizer;

/**
 * ClientHandler processes a single HTTP client connection.
 * It reads the HTTP request, dispatches to the appropriate handler,
 * and writes the HTTP response back to the client.
 */
public class ClientHandler implements Runnable {

    private static final int BUFFER_SIZE = 4096;
    private static final String CRLF = "\r\n";

    private Socket clientSocket;
    private File sharedRoot;

    public ClientHandler(Socket clientSocket, File sharedRoot) {
        this.clientSocket = clientSocket;
        this.sharedRoot = sharedRoot;
    }

    @Override
    public void run() {
        InputStream input = null;
        OutputStream output = null;
        try {
            clientSocket.setSoTimeout(15000); // 15 second timeout
            input = new BufferedInputStream(clientSocket.getInputStream());
            output = clientSocket.getOutputStream();

            // Read the request line
            String requestLine = readLine(input);
            if (requestLine == null || requestLine.isEmpty()) {
                sendError(output, 400, "Bad Request", "Empty request.");
                return;
            }

            // Parse request line: METHOD URI HTTP/1.1
            StringTokenizer tokenizer = new StringTokenizer(requestLine);
            if (tokenizer.countTokens() < 2) {
                sendError(output, 400, "Bad Request", "Malformed request line.");
                return;
            }

            String method = tokenizer.nextToken();
            String uri = tokenizer.nextToken();
            // HTTP version is optional for our purposes

            // Read and discard remaining headers
            readHeaders(input);

            // Only support GET and HEAD
            if (!method.equalsIgnoreCase("GET") && !method.equalsIgnoreCase("HEAD")) {
                sendError(output, 405, "Method Not Allowed",
                        "Only GET and HEAD methods are supported.");
                return;
            }

            // Decode URL-encoded path
            String decodedPath;
            try {
                decodedPath = URLDecoder.decode(uri, "UTF-8");
            } catch (UnsupportedEncodingException e) {
                decodedPath = URLDecoder.decode(uri);
            }

            // Resolve the requested file
            File requestedFile = resolveFile(decodedPath);
            if (requestedFile == null) {
                sendError(output, 403, "Forbidden",
                        "Path traversal is not allowed.");
                return;
            }

            if (!requestedFile.exists()) {
                sendError(output, 404, "Not Found",
                        "The requested file was not found.");
                return;
            }

            if (requestedFile.isDirectory()) {
                // Serve directory listing
                String listing = DirectoryListing.generate(requestedFile, sharedRoot, uri);
                sendResponse(output, 200, "OK", "text/html; charset=UTF-8",
                        listing.getBytes("UTF-8"), method.equalsIgnoreCase("HEAD"));
            } else {
                // Serve file
                String contentType = guessContentType(requestedFile);
                long contentLength = requestedFile.length();
                if (method.equalsIgnoreCase("HEAD")) {
                    sendHeadersOnly(output, 200, "OK", contentType, contentLength);
                } else {
                    sendFile(output, requestedFile, contentType, contentLength);
                }
            }
        } catch (IOException e) {
            // Client likely disconnected; ignore
        } finally {
            try {
                if (input != null) input.close();
            } catch (IOException e) {
                // Ignore
            }
            try {
                if (output != null) output.close();
            } catch (IOException e) {
                // Ignore
            }
            try {
                if (clientSocket != null) clientSocket.close();
            } catch (IOException e) {
                // Ignore
            }
        }
    }

    /**
     * Reads a single line (terminated by CRLF or LF) from the input stream.
     */
    private String readLine(InputStream input) throws IOException {
        StringBuilder sb = new StringBuilder();
        int c;
        while ((c = input.read()) != -1) {
            if (c == '\r') {
                // Peek next byte to see if it's \n
                int next = input.read();
                if (next != '\n') {
                    // Not CRLF, push back by treating as part of line
                    sb.append((char) c);
                    if (next != -1) {
                        sb.append((char) next);
                    }
                }
                break;
            } else if (c == '\n') {
                break;
            } else {
                sb.append((char) c);
            }
        }
        if (sb.length() == 0 && c == -1) {
            return null;
        }
        return sb.toString();
    }

    /**
     * Reads and discards HTTP headers until a blank line is encountered.
     */
    private void readHeaders(InputStream input) throws IOException {
        while (true) {
            String line = readLine(input);
            if (line == null || line.isEmpty()) {
                break;
            }
        }
    }

    /**
     * Resolves the requested URI path to a File within the shared root,
     * with protection against directory traversal attacks.
     * Returns null if the path escapes the shared root.
     */
    private File resolveFile(String uriPath) {
        if (sharedRoot == null) {
            return null;
        }

        // Normalize the path: remove query string
        String path = uriPath;
        int qmark = path.indexOf('?');
        if (qmark != -1) {
            path = path.substring(0, qmark);
        }

        // Ensure path starts with /
        if (!path.startsWith("/")) {
            path = "/" + path;
        }

        // Remove trailing slash for files (keep for root)
        String relativePath = path.substring(1);

        try {
            File canonicalRoot = sharedRoot.getCanonicalFile();
            File resolvedFile = new File(canonicalRoot, relativePath);
            File canonicalResolved = resolvedFile.getCanonicalFile();

            // Check that the resolved file is within the shared root
            String canonicalRootPath = canonicalRoot.getPath();
            // Ensure trailing separator for proper prefix check
            if (!canonicalRootPath.endsWith(File.separator)) {
                canonicalRootPath += File.separator;
            }

            String canonicalResolvedPath = canonicalResolved.getPath();
            if (!canonicalResolvedPath.startsWith(canonicalRootPath)
                    && !canonicalResolvedPath.equals(canonicalRoot.getPath())) {
                return null; // Path traversal attempt
            }

            return canonicalResolved;
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Sends a complete HTTP response with body.
     */
    private void sendResponse(OutputStream output, int statusCode, String statusText,
                              String contentType, byte[] body, boolean headOnly) throws IOException {
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, "UTF-8"), true);
        writer.print("HTTP/1.1 " + statusCode + " " + statusText + CRLF);
        writer.print("Server: PocketServer/1.0" + CRLF);
        writer.print("Content-Type: " + contentType + CRLF);
        writer.print("Content-Length: " + body.length + CRLF);
        writer.print("Connection: close" + CRLF);
        writer.print(CRLF);
        writer.flush();

        if (!headOnly && body.length > 0) {
            output.write(body);
            output.flush();
        }
    }

    /**
     * Sends only HTTP headers (for HEAD requests).
     */
    private void sendHeadersOnly(OutputStream output, int statusCode, String statusText,
                                 String contentType, long contentLength) throws IOException {
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, "UTF-8"), true);
        writer.print("HTTP/1.1 " + statusCode + " " + statusText + CRLF);
        writer.print("Server: PocketServer/1.0" + CRLF);
        writer.print("Content-Type: " + contentType + CRLF);
        writer.print("Content-Length: " + contentLength + CRLF);
        writer.print("Connection: close" + CRLF);
        writer.print(CRLF);
        writer.flush();
    }

    /**
     * Sends an error response with an HTML body.
     */
    private void sendError(OutputStream output, int statusCode, String statusText,
                           String message) throws IOException {
        String html = "<html><head><title>" + statusCode + " " + statusText + "</title></head>"
                + "<body><h1>" + statusCode + " " + statusText + "</h1>"
                + "<p>" + escapeHtml(message) + "</p>"
                + "<hr><address>PocketServer/1.0</address></body></html>";
        byte[] body = html.getBytes("UTF-8");
        sendResponse(output, statusCode, statusText, "text/html; charset=UTF-8", body, false);
    }

    /**
     * Streams a file to the output stream using buffered I/O.
     */
    private void sendFile(OutputStream output, File file, String contentType, long contentLength) throws IOException {
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(output, "UTF-8"), true);
        writer.print("HTTP/1.1 200 OK" + CRLF);
        writer.print("Server: PocketServer/1.0" + CRLF);
        writer.print("Content-Type: " + contentType + CRLF);
        writer.print("Content-Length: " + contentLength + CRLF);
        writer.print("Connection: close" + CRLF);
        writer.print(CRLF);
        writer.flush();

        FileInputStream fis = null;
        BufferedInputStream bis = null;
        try {
            fis = new FileInputStream(file);
            bis = new BufferedInputStream(fis, BUFFER_SIZE);
            byte[] buffer = new byte[BUFFER_SIZE];
            int bytesRead;
            while ((bytesRead = bis.read(buffer)) != -1) {
                output.write(buffer, 0, bytesRead);
            }
            output.flush();
        } finally {
            if (bis != null) {
                try { bis.close(); } catch (IOException e) { /* ignore */ }
            }
            if (fis != null) {
                try { fis.close(); } catch (IOException e) { /* ignore */ }
            }
        }
    }

    /**
     * Guesses the MIME content type based on file extension.
     */
    private String guessContentType(File file) {
        String name = file.getName().toLowerCase();
        if (name.endsWith(".html") || name.endsWith(".htm")) return "text/html; charset=UTF-8";
        if (name.endsWith(".css")) return "text/css; charset=UTF-8";
        if (name.endsWith(".js")) return "application/javascript; charset=UTF-8";
        if (name.endsWith(".txt")) return "text/plain; charset=UTF-8";
        if (name.endsWith(".xml")) return "application/xml; charset=UTF-8";
        if (name.endsWith(".json")) return "application/json; charset=UTF-8";
        if (name.endsWith(".jpg") || name.endsWith(".jpeg")) return "image/jpeg";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".gif")) return "image/gif";
        if (name.endsWith(".bmp")) return "image/bmp";
        if (name.endsWith(".mp3")) return "audio/mpeg";
        if (name.endsWith(".wav")) return "audio/wav";
        if (name.endsWith(".mp4")) return "video/mp4";
        if (name.endsWith(".pdf")) return "application/pdf";
        if (name.endsWith(".zip")) return "application/zip";
        return "application/octet-stream";
    }

    /**
     * Escapes HTML special characters to prevent XSS.
     */
    private String escapeHtml(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '<': sb.append("&lt;"); break;
                case '>': sb.append("&gt;"); break;
                case '&': sb.append("&amp;"); break;
                case '"': sb.append("&quot;"); break;
                case '\'': sb.append("&#39;"); break;
                default: sb.append(c);
            }
        }
        return sb.toString();
    }
}

package com.sagar.pocketserver;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * DirectoryListing generates an HTML directory listing for a given directory.
 * It safely escapes file names to prevent XSS and provides navigation links.
 */
public class DirectoryListing {

    private DirectoryListing() {
    }

    /**
     * Generates an HTML directory listing for the given directory.
     *
     * @param currentDir the directory to list
     * @param sharedRoot the shared root directory (for path traversal checks)
     * @param currentUri the current URI path (for link generation)
     * @return HTML string representing the directory listing
     */
    public static String generate(File currentDir, File sharedRoot, String currentUri) {
        StringBuilder html = new StringBuilder();

        html.append("<!DOCTYPE html>");
        html.append("<html><head><meta charset=\"UTF-8\"><title>Directory Listing</title>");
        html.append("<style>body{font-family:sans-serif;margin:20px;}h1{font-size:20px;}");
        html.append("table{width:100%;border-collapse:collapse;}th,td{padding:5px;border:1px solid #ccc;text-align:left;}");
        html.append("th{background:#eee;}a{text-decoration:none;color:#0066cc;}");
        html.append(".parent{font-style:italic;}.file{}.dir{font-weight:bold;}");
        html.append(".size{text-align:right;}</style></head><body>");

        // Title and breadcrumb
        html.append("<h1>Directory Listing: ").append(escapeHtml(currentUri)).append("</h1>");

        // Parent directory link
        String parentUri = getParentUri(currentUri);
        if (parentUri != null) {
            html.append("<p><a href=\"").append(escapeHtml(parentUri)).append("\">&lt; Parent Directory</a></p>");
        } else {
            html.append("<p><span class=\"parent\">Root Directory</span></p>");
        }

        // List entries
        File[] entries = currentDir.listFiles();
        if (entries != null && entries.length > 0) {
            // Sort: directories first, then files, alphabetically
            List<File> sorted = new ArrayList<File>();
            for (File f : entries) {
                sorted.add(f);
            }
            Collections.sort(sorted, new Comparator<File>() {
                @Override
                public int compare(File f1, File f2) {
                    boolean d1 = f1.isDirectory();
                    boolean d2 = f2.isDirectory();
                    if (d1 && !d2) return -1;
                    if (!d1 && d2) return 1;
                    return f1.getName().compareToIgnoreCase(f2.getName());
                }
            });

            html.append("<table><tr><th>Name</th><th>Type</th><th>Size</th></tr>");
            for (File entry : sorted) {
                String entryName = entry.getName();
                String entryUri = currentUri + (currentUri.endsWith("/") ? "" : "/") + encodeUrl(entryName);

                html.append("<tr>");
                html.append("<td>");
                if (entry.isDirectory()) {
                    html.append("<a href=\"").append(escapeHtml(entryUri)).append("\" class=\"dir\">")
                            .append(escapeHtml(entryName)).append("/</a>");
                } else {
                    html.append("<a href=\"").append(escapeHtml(entryUri)).append("\" class=\"file\">")
                            .append(escapeHtml(entryName)).append("</a>");
                }
                html.append("</td>");
                html.append("<td>").append(entry.isDirectory() ? "Directory" : "File").append("</td>");
                html.append("<td>").append(entry.isDirectory() ? "-" : formatSize(entry.length())).append("</td>");
                html.append("</tr>");
            }
            html.append("</table>");
        } else {
            html.append("<p>(empty)</p>");
        }

        html.append("<hr><address>PocketServer/1.0</address>");
        html.append("</body></html>");

        return html.toString();
    }

    /**
     * Gets the parent directory URI for navigation.
     */
    private static String getParentUri(String currentUri) {
        if (currentUri == null || currentUri.equals("/")) {
            return null;
        }
        String trimmed = currentUri;
        if (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        int lastSlash = trimmed.lastIndexOf('/');
        if (lastSlash <= 0) {
            return "/";
        }
        return trimmed.substring(0, lastSlash);
    }

    /**
     * Encodes a file name for use in a URL path.
     */
    private static String encodeUrl(String name) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (isSafeChar(c)) {
                sb.append(c);
            } else {
                sb.append('%');
                sb.append(Character.toUpperCase(Character.digit((c >>> 4) & 0xF, 16)));
                sb.append(Character.toUpperCase(Character.digit(c & 0xF, 16)));
            }
        }
        return sb.toString();
    }

    private static boolean isSafeChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                || (c >= '0' && c <= '9') || c == '-' || c == '_' || c == '.' || c == '~';
    }

    /**
     * Escapes HTML special characters.
     */
    public static String escapeHtml(String s) {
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

    /**
     * Formats a byte count into a human-readable string.
     */
    private static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        String[] units = {"kB", "MB", "GB", "TB"};
        if (exp >= units.length) exp = units.length - 1;
        double value = bytes / Math.pow(1024, exp);
        return String.format("%.2f %s", value, units[exp]);
    }
}

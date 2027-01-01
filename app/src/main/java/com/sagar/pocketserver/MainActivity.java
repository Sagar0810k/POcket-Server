package com.sagar.pocketserver;

import android.app.Activity;
import android.content.Context;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import java.io.File;

/**
 * MainActivity is the primary user interface for PocketServer.
 * It allows the user to start/stop the HTTP server, view the IP address
 * and server URL, and refresh the network information.
 */
public class MainActivity extends Activity implements HttpServer.HttpServerListener {

    private static final int SERVER_PORT = 8080;

    // UI elements
    private TextView tvStatus;
    private TextView tvIp;
    private TextView tvPort;
    private TextView tvUrl;
    private TextView tvWifiStatus;
    private TextView tvSharedDir;
    private TextView tvMessage;
    private Button btnStart;
    private Button btnStop;
    private Button btnRefresh;

    // Server instance
    private HttpServer httpServer;

    // Handler for posting UI updates from background threads
    private Handler uiHandler = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Initialize UI references
        tvStatus = (TextView) findViewById(R.id.tv_status);
        tvIp = (TextView) findViewById(R.id.tv_ip);
        tvPort = (TextView) findViewById(R.id.tv_port);
        tvUrl = (TextView) findViewById(R.id.tv_url);
        tvWifiStatus = (TextView) findViewById(R.id.tv_wifi_status);
        tvSharedDir = (TextView) findViewById(R.id.tv_shared_dir);
        tvMessage = (TextView) findViewById(R.id.tv_message);
        btnStart = (Button) findViewById(R.id.btn_start);
        btnStop = (Button) findViewById(R.id.btn_stop);
        btnRefresh = (Button) findViewById(R.id.btn_refresh);

        // Set up shared directory: external storage/PocketServer or internal files/PocketServer
        File sharedDir = getSharedDirectory();

        // Display shared directory path
        tvSharedDir.setText(getString(R.string.shared_dir_label) + " " + sharedDir.getAbsolutePath());

        // Create the HTTP server
        httpServer = new HttpServer(SERVER_PORT, sharedDir);
        httpServer.setListener(this);

        // Button click listeners
        btnStart.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startServer();
            }
        });

        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopServer();
            }
        });

        btnRefresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                refreshNetworkInfo();
            }
        });

        // Initial network info display
        refreshNetworkInfo();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Stop the server when the activity is destroyed
        if (httpServer != null && httpServer.isRunning()) {
            httpServer.stop();
        }
    }

    /**
     * Determines the shared directory to use.
     * Prefers external storage if available, falls back to internal files dir.
     */
    private File getSharedDirectory() {
        File sharedDir = null;

        // Try external storage first (SD card or internal emulated storage)
        if (isExternalStorageAvailable()) {
            sharedDir = new File(Environment.getExternalStorageDirectory(), "PocketServer");
        }

        // Fall back to application internal files directory
        if (sharedDir == null) {
            sharedDir = new File(getFilesDir(), "PocketServer");
        }

        return sharedDir;
    }

    /**
     * Checks if external storage is available (mounted).
     */
    private boolean isExternalStorageAvailable() {
        String state = Environment.getExternalStorageState();
        return Environment.MEDIA_MOUNTED.equals(state)
                || Environment.MEDIA_MOUNTED_READ_ONLY.equals(state);
    }

    /**
     * Starts the HTTP server on a background thread.
     */
    private void startServer() {
        if (httpServer.isRunning()) {
            showMessage(getString(R.string.already_running));
            return;
        }

        // Check network connectivity
        String ip = NetworkUtils.getLocalIpAddress();
        if (ip == null) {
            showMessage(getString(R.string.no_wifi));
            return;
        }

        // Start server on background thread
        new Thread(new Runnable() {
            @Override
            public void run() {
                httpServer.start();
            }
        }).start();

        // Update UI optimistically; the listener will confirm
        setServerRunningState(true);
        showMessage(getString(R.string.server_started));
    }

    /**
     * Stops the HTTP server.
     */
    private void stopServer() {
        if (httpServer != null) {
            httpServer.stop();
        }
        setServerRunningState(false);
        showMessage(getString(R.string.server_stopped));
    }

    /**
     * Refreshes the displayed Wi-Fi and IP information.
     */
    private void refreshNetworkInfo() {
        tvMessage.setText(getString(R.string.refreshing_ip));

        new Thread(new Runnable() {
            @Override
            public void run() {
                final String ip = NetworkUtils.getLocalIpAddress();
                final boolean wifiConnected = isWifiConnected();

                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        if (wifiConnected && ip != null) {
                            tvWifiStatus.setText(getString(R.string.wifi_label) + " " + getString(R.string.wifi_connected));
                            tvIp.setText(getString(R.string.ip_label) + " " + ip);
                            tvPort.setText(getString(R.string.port_label) + " " + SERVER_PORT);
                            tvUrl.setText("http://" + ip + ":" + SERVER_PORT);
                            tvMessage.setText("");
                        } else {
                            tvWifiStatus.setText(getString(R.string.wifi_label) + " " + getString(R.string.wifi_disconnected));
                            tvIp.setText(getString(R.string.ip_label) + " " + getString(R.string.no_ip));
                            tvUrl.setText("");
                            tvMessage.setText(getString(R.string.no_wifi));
                        }
                    }
                });
            }
        }).start();
    }

    /**
     * Checks whether Wi-Fi is connected.
     */
    private boolean isWifiConnected() {
        try {
            WifiManager wifiManager = (WifiManager) getApplicationContext().getSystemService(Context.WIFI_SERVICE);
            if (wifiManager != null) {
                WifiInfo info = wifiManager.getConnectionInfo();
                return info != null && info.getNetworkId() != -1;
            }
        } catch (Exception e) {
            // Ignore
        }
        return false;
    }

    /**
     * Updates UI elements to reflect server running state.
     */
    private void setServerRunningState(final boolean running) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                if (running) {
                    tvStatus.setText(getString(R.string.status_running));
                    tvStatus.setTextColor(0xFF008000); // green
                    btnStart.setEnabled(false);
                    btnStop.setEnabled(true);
                } else {
                    tvStatus.setText(getString(R.string.status_stopped));
                    tvStatus.setTextColor(0xFFFF0000); // red
                    btnStart.setEnabled(true);
                    btnStop.setEnabled(false);
                    tvIp.setText(getString(R.string.ip_label) + " " + getString(R.string.no_ip));
                    tvUrl.setText("");
                }
            }
        });
    }

    /**
     * Shows a status message to the user.
     */
    private void showMessage(final String message) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                tvMessage.setText(message);
            }
        });
    }

    // --- HttpServer.HttpServerListener implementation ---

    @Override
    public void onServerStarted(final String ip, final int port) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                // Display the actual IP address
                String actualIp = NetworkUtils.getLocalIpAddress();
                if (actualIp != null) {
                    tvIp.setText(getString(R.string.ip_label) + " " + actualIp);
                    tvPort.setText(getString(R.string.port_label) + " " + port);
                    tvUrl.setText("http://" + actualIp + ":" + port);
                } else {
                    tvIp.setText(getString(R.string.ip_label) + " " + getString(R.string.no_ip));
                    tvUrl.setText("");
                }
                setServerRunningState(true);
                showMessage(getString(R.string.server_started));
            }
        });
    }

    @Override
    public void onServerStopped() {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                setServerRunningState(false);
                showMessage(getString(R.string.server_stopped));
            }
        });
    }

    @Override
    public void onServerError(final String message) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                setServerRunningState(false);
                showMessage(getString(R.string.server_start_failed, message));
            }
        });
    }
}

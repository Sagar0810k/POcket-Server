package com.sagar.pocketserver;

import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.Enumeration;

/**
 * NetworkUtils provides network information such as the device's Wi-Fi IP address.
 */
public class NetworkUtils {

    private NetworkUtils() {
    }

    /**
     * Returns the first available non-loopback IPv4 address on any network interface.
     * Returns null if no address is found.
     */
    public static String getLocalIpAddress() {
        try {
            Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
            while (interfaces.hasMoreElements()) {
                NetworkInterface iface = interfaces.nextElement();
                // Skip interfaces that are down or loopback
                if (!iface.isUp() || iface.isLoopback()) {
                    continue;
                }
                Enumeration<InetAddress> addresses = iface.getInetAddresses();
                while (addresses.hasMoreElements()) {
                    InetAddress addr = addresses.nextElement();
                    // We want IPv4 only
                    if (addr.isLoopbackAddress()) continue;
                    if (addr instanceof java.net.Inet6Address) continue;
                    return addr.getHostAddress();
                }
            }
        } catch (SocketException e) {
            // Ignore and return null
        }
        return null;
    }

    /**
     * Returns the Wi-Fi IP address as a human-readable string, or a descriptive
     * message if no address is available.
     */
    public static String getIpDisplayString() {
        String ip = getLocalIpAddress();
        if (ip == null) {
            return "No IP address available";
        }
        return ip;
    }
}

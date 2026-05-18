package com.perfscope.server.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;

public class UrlValidator {

    private static final Logger log = LoggerFactory.getLogger(UrlValidator.class);

    private UrlValidator() {}

    public static boolean isAllowed(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        try {
            URI uri = new URI(url);
            String host = uri.getHost();
            if (host == null) {
                return false;
            }

            // Block non-HTTP schemes
            String scheme = uri.getScheme();
            if (!"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) {
                log.warn("[UrlValidator] Blocked non-HTTP scheme: {}", scheme);
                return false;
            }

            // Block localhost variants
            String lowerHost = host.toLowerCase();
            if (lowerHost.equals("localhost") || lowerHost.equals("127.0.0.1") || lowerHost.startsWith("127.")) {
                log.warn("[UrlValidator] Blocked localhost URL: {}", url);
                return false;
            }

            // Block IPv6 loopback
            if (lowerHost.equals("::1") || lowerHost.equals("[::1]")) {
                log.warn("[UrlValidator] Blocked IPv6 loopback URL: {}", url);
                return false;
            }

            // Block private IP ranges
            InetAddress address = InetAddress.getByName(host);
            if (address.isLoopbackAddress() || address.isSiteLocalAddress() || address.isLinkLocalAddress() || address.isMulticastAddress()) {
                log.warn("[UrlValidator] Blocked private/internal URL: {}", url);
                return false;
            }

            return true;
        } catch (Exception e) {
            log.warn("[UrlValidator] Invalid URL or failed to resolve: {}", url);
            return false;
        }
    }
}

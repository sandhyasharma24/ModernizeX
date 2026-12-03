package com.sandhya.ModernizeX.service.source;

import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.Set;

/**
 * Validates remote repository URLs against SSRF and unsafe schemes.
 */
@Component
public class UrlValidator {

    @FunctionalInterface
    public interface HostResolver {
        InetAddress[] resolve(String host) throws UnknownHostException;
    }

    private static final Set<String> ALLOWED_SCHEMES = Set.of("https", "ssh");
    private static final Set<String> BLOCKED_HOSTNAMES = Set.of(
            "localhost", "localhost.localdomain", "ip6-localhost", "ip6-loopback"
    );

    private final HostResolver hostResolver;

    public UrlValidator() {
        this(InetAddress::getAllByName);
    }

    UrlValidator(HostResolver hostResolver) {
        this.hostResolver = hostResolver;
    }

    public URI validateRemoteRepoUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            throw new IllegalArgumentException("Repository URL cannot be blank.");
        }

        String trimmed = rawUrl.trim();
        URI uri;
        try {
            uri = new URI(trimmed);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Invalid repository URL: " + trimmed, e);
        }

        String scheme = uri.getScheme();
        if (scheme == null || !ALLOWED_SCHEMES.contains(scheme.toLowerCase(Locale.ROOT))) {
            throw new IllegalArgumentException(
                    "Unsupported repository URL scheme '" + scheme + "'. Only https (and ssh) URLs are allowed.");
        }

        if (uri.getRawUserInfo() != null && !uri.getRawUserInfo().isBlank()) {
            throw new IllegalArgumentException(
                    "Credentials must not be embedded in the repository URL. Use the optional access token field instead.");
        }

        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalArgumentException("Repository URL must specify a valid host.");
        }

        String normalizedHost = stripIpv6Brackets(host).toLowerCase(Locale.ROOT);
        if (isBlockedHostname(normalizedHost)) {
            throw new IllegalArgumentException("Repository host is not allowed (localhost/internal): " + normalizedHost);
        }

        if (isIpLiteral(normalizedHost)) {
            checkAddressSafe(normalizedHost);
        } else {
            try {
                InetAddress[] resolved = hostResolver.resolve(normalizedHost);
                for (InetAddress addr : resolved) {
                    if (isBlockedAddress(addr)) {
                        throw new IllegalArgumentException(
                                "Repository host resolves to a restricted network address: " + normalizedHost);
                    }
                }
            } catch (UnknownHostException ignored) {
                // Allow syntax/IP-validated hostnames when DNS is offline; actual clone will report reachability errors.
            }
        }

        return uri;
    }

    private void checkAddressSafe(String ipLiteral) {
        try {
            InetAddress addr = InetAddress.getByName(ipLiteral);
            if (isBlockedAddress(addr)) {
                throw new IllegalArgumentException(
                        "Repository IP address is in a restricted or private range: " + ipLiteral);
            }
        } catch (UnknownHostException e) {
            throw new IllegalArgumentException("Invalid repository IP host: " + ipLiteral, e);
        }
    }

    static boolean isBlockedAddress(InetAddress addr) {
        if (addr.isAnyLocalAddress()
                || addr.isLoopbackAddress()
                || addr.isLinkLocalAddress()
                || addr.isSiteLocalAddress()
                || addr.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = addr.getAddress();
        if (bytes.length == 4) {
            int b0 = bytes[0] & 0xFF;
            int b1 = bytes[1] & 0xFF;
            // 0.0.0.0/8 ("this" network)
            if (b0 == 0) {
                return true;
            }
            // 100.64.0.0/10 (Carrier-grade NAT / shared address space)
            if (b0 == 100 && b1 >= 64 && b1 <= 127) {
                return true;
            }
            // 192.0.0.0/24 or 198.18.0.0/15 benchmark
            if (b0 == 198 && (b1 == 18 || b1 == 19)) {
                return true;
            }
        } else if (bytes.length == 16) {
            int firstByte = bytes[0] & 0xFF;
            // fc00::/7 Unique Local IPv6 Unicast
            if ((firstByte & 0xFE) == 0xFC) {
                return true;
            }
        }
        return false;
    }

    private boolean isBlockedHostname(String host) {
        if (BLOCKED_HOSTNAMES.contains(host)) {
            return true;
        }
        return host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || host.endsWith(".localdomain");
    }

    private String stripIpv6Brackets(String host) {
        if (host.startsWith("[") && host.endsWith("]")) {
            return host.substring(1, host.length() - 1);
        }
        return host;
    }

    private boolean isIpLiteral(String host) {
        if (host.contains(":")) {
            return true;
        }
        String[] parts = host.split("\\.");
        if (parts.length != 4) {
            return false;
        }
        for (String part : parts) {
            if (part.isEmpty() || !part.chars().allMatch(Character::isDigit)) {
                return false;
            }
        }
        return true;
    }
}

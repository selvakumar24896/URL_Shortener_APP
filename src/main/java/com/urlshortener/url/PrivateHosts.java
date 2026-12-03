package com.urlshortener.url;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Decides whether a URL host is localhost or a private, loopback or link-local address (AC4.5).
 * Only looks at the text of the host. It never does a DNS lookup, so a name like
 * "intranet.example.com" that resolves to a private address is not caught here.
 */
final class PrivateHosts {

    private static final Pattern IPV4_LITERAL = Pattern.compile("\\d{1,3}(\\.\\d{1,3}){3}");

    private PrivateHosts() {
    }

    /** @param host as returned by {@link java.net.URI#getHost()}; IPv6 literals still have their [brackets] */
    static boolean isPrivate(String host) {
        String h = host.toLowerCase(Locale.ROOT);
        if (h.endsWith(".")) {
            h = h.substring(0, h.length() - 1); // "localhost." is the same host
        }
        if (h.equals("localhost")) {
            return true;
        }
        if (h.startsWith("[") && h.endsWith("]")) {
            return isPrivateAddress(parseLiteral(h.substring(1, h.length() - 1)));
        }
        if (IPV4_LITERAL.matcher(h).matches()) {
            return isPrivateAddress(parseLiteral(h));
        }
        return false; // an ordinary host name
    }

    /** Safe to call only with an IP literal (digits, dots, colons, hex): this never triggers a DNS lookup. */
    private static InetAddress parseLiteral(String literal) {
        try {
            return InetAddress.getByName(literal);
        } catch (UnknownHostException e) {
            throw new InvalidUrlException("url has an invalid IP address host");
        }
    }

    private static boolean isPrivateAddress(InetAddress address) {
        byte[] b = address.getAddress();
        if (address instanceof Inet4Address) { // also covers IPv4-mapped IPv6 such as ::ffff:127.0.0.1
            int first = b[0] & 0xFF;
            int second = b[1] & 0xFF;
            return first == 127                                   // 127.0.0.0/8
                    || first == 10                                // 10.0.0.0/8
                    || (first == 172 && (second & 0xF0) == 16)    // 172.16.0.0/12
                    || (first == 192 && second == 168)            // 192.168.0.0/16
                    || (first == 169 && second == 254)            // 169.254.0.0/16
                    || first == 0 && second == 0 && b[2] == 0 && b[3] == 0; // 0.0.0.0
        }
        if (address instanceof Inet6Address) {
            int first = b[0] & 0xFF;
            int second = b[1] & 0xFF;
            boolean loopback = address.isLoopbackAddress();       // ::1
            boolean uniqueLocal = (first & 0xFE) == 0xFC;         // fc00::/7
            boolean linkLocal = first == 0xFE && (second & 0xC0) == 0x80; // fe80::/10
            return loopback || uniqueLocal || linkLocal;
        }
        return false;
    }
}

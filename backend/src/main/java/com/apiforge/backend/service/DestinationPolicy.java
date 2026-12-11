package com.apiforge.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Arrays;

/** Resolves each connection through this policy so DNS validation and connection use the same addresses. */
@Component
public class DestinationPolicy {

    public URI validateUrl(String value) {
        if (value == null || value.length() > 8192) {
            throw badUrl();
        }
        final URI uri;
        try {
            uri = URI.create(value);
        } catch (IllegalArgumentException exception) {
            throw badUrl();
        }

        String scheme = uri.getScheme();
        if (uri.getHost() == null || !("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                || uri.getUserInfo() != null || uri.getFragment() != null
                || uri.getPort() == 0 || uri.getPort() > 65535) {
            throw badUrl();
        }

        try {
            resolvePublic(uri.getHost());
        } catch (UnknownHostException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The destination host is unavailable or resolves to a restricted address");
        }
        return uri;
    }

    public InetAddress[] resolvePublic(String host) throws UnknownHostException {
        String lookupHost = host.startsWith("[") && host.endsWith("]")
                ? host.substring(1, host.length() - 1) : host;
        InetAddress[] addresses = InetAddress.getAllByName(lookupHost);
        if (addresses.length == 0 || Arrays.stream(addresses).anyMatch(address -> !isPublicAddress(address))) {
            throw new UnknownHostException("Destination resolves to a restricted address");
        }
        return addresses;
    }

    private boolean isPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress()) {
            return false;
        }
        if (address instanceof Inet4Address) {
            return isPublicIpv4(address.getAddress());
        }
        if (address instanceof Inet6Address) {
            return isPublicIpv6(address.getAddress());
        }
        return false;
    }

    private boolean isPublicIpv4(byte[] ip) {
        int a = ip[0] & 0xff;
        int b = ip[1] & 0xff;
        int c = ip[2] & 0xff;
        return a != 0 && a < 224
                && !(a == 100 && b >= 64 && b <= 127) // Shared address space (100.64.0.0/10)
                && !(a == 192 && (b == 0 || b == 88 || b == 168 || b == 31 && c == 196
                || b == 52 && c == 193 || b == 175 && c == 48))
                && !(a == 198 && (b == 18 || b == 19 || b == 51 && c == 100))
                && !(a == 203 && b == 0 && c == 113);
    }

    private boolean isPublicIpv6(byte[] ip) {
        // Only accept global unicast (2000::/3); exclude documentation, transition, and special-purpose space.
        boolean globalUnicast = (ip[0] & 0xe0) == 0x20;
        boolean documentation = (ip[0] & 0xff) == 0x20 && (ip[1] & 0xff) == 0x01
                && (ip[2] & 0xff) == 0x0d && (ip[3] & 0xff) == 0xb8;
        int secondGroup = ((ip[2] & 0xff) << 8) | (ip[3] & 0xff);
        boolean special2001 = (ip[0] & 0xff) == 0x20 && (ip[1] & 0xff) == 0x01
                && (secondGroup <= 0x01ff || (secondGroup & 0xfff0) == 0x0010
                || (secondGroup & 0xfff0) == 0x0020);
        boolean sixToFour = (ip[0] & 0xff) == 0x20 && (ip[1] & 0xff) == 0x02;
        return globalUnicast && !documentation && !special2001 && !sixToFour;
    }

    private ResponseStatusException badUrl() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Only valid HTTP or HTTPS URLs without credentials or fragments are allowed");
    }
}

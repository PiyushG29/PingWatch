package com.pingwatch.service;

import com.pingwatch.exception.ApiError;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.net.*;
import java.util.*;

@Service
public class UrlSafetyValidator {
    private final boolean allowPrivate;

    public UrlSafetyValidator(@Value("${pingwatch.allow-private-urls:false}") boolean allowPrivate) {
        this.allowPrivate = allowPrivate;
    }

    public InetAddress[] resolve(URI uri) {
        String scheme = uri.getScheme();
        String host = uri.getHost();
        if (scheme == null || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))
                || host == null || uri.getUserInfo() != null || uri.getPort() > 65535)
            throw ApiError.bad("Use a valid HTTP or HTTPS URL");
        try {
            InetAddress[] all = InetAddress.getAllByName(host);
            for (InetAddress ip : all) {
                byte[] b = ip.getAddress();
                boolean extra = b.length == 4 && ((b[0] & 255) == 0 || (b[0] & 255) >= 224
                    || ((b[0] & 255) == 100 && (b[1] & 192) == 64));
                boolean local6 = b.length == 16 && ((b[0] & 254) == 252);
                if (!allowPrivate && (ip.isAnyLocalAddress() || ip.isLoopbackAddress()
                    || ip.isLinkLocalAddress() || ip.isSiteLocalAddress() || ip.isMulticastAddress() || extra || local6))
                    throw ApiError.bad("Private and local URLs are not allowed");
            }
            return all;
        } catch (UnknownHostException e) { throw ApiError.bad("Host could not be resolved"); }
    }

    public URI validate(String url) {
        try {
            URI uri = URI.create(url);
            resolve(uri);
            return uri;
        } catch (IllegalArgumentException e) { throw ApiError.bad("Invalid URL"); }
    }
}

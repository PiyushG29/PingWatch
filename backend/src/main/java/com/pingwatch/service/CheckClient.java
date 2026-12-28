package com.pingwatch.service;

import org.springframework.stereotype.Service;
import javax.net.ssl.*;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

@Service
public class CheckClient {
    private final UrlSafetyValidator urls;

    public CheckClient(UrlSafetyValidator urls) { this.urls = urls; }

    public record Result(Integer code, int ms, boolean success, String error) {}

    public Result check(String url, int timeout) {
        long start = System.nanoTime();
        try {
            URI uri = URI.create(url);
            for (int i = 0; i <= 5; i++) {
                // Use the address already checked by the URL validator.
                InetAddress ip = urls.resolve(uri)[0];
                String host = uri.getHost();
                boolean tls = uri.getScheme().equalsIgnoreCase("https");
                int port = uri.getPort() < 0 ? (tls ? 443 : 80) : uri.getPort();
                try (Socket raw = new Socket()) {
                    raw.connect(new InetSocketAddress(ip, port), timeout * 1000);
                    raw.setSoTimeout(timeout * 1000);
                    Socket sock = raw;
                    if (tls) {
                        var ssl = (SSLSocket)((SSLSocketFactory)SSLSocketFactory.getDefault()).createSocket(raw, host, port, true);
                        var params = ssl.getSSLParameters();
                        params.setEndpointIdentificationAlgorithm("HTTPS");
                        ssl.setSSLParameters(params);
                        ssl.startHandshake();
                        sock = ssl;
                    }
                    String path = uri.getRawPath();
                    if (path == null || path.isEmpty()) path = "/";
                    if (uri.getRawQuery() != null) path += "?" + uri.getRawQuery();
                    String authority = uri.getRawAuthority();
                    String request = "GET " + path + " HTTP/1.1\r\nHost: " + authority + "\r\nConnection: close\r\nUser-Agent: PingWatch/1.0\r\n\r\n";
                    sock.getOutputStream().write(request.getBytes(StandardCharsets.US_ASCII));
                    var in = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.ISO_8859_1));
                    String line = readLine(in);
                    if (line == null || !line.startsWith("HTTP/")) throw new IOException("Invalid response");
                    int code = Integer.parseInt(line.split(" ")[1]);
                    String location = null;
                    while ((line = readLine(in)) != null && !line.isEmpty()) {
                        if (line.regionMatches(true, 0, "Location:", 0, 9)) location = line.substring(9).trim();
                    }
                    if (code >= 300 && code < 400 && location != null) {
                        if (i == 5) throw new IOException("Too many redirects");
                        uri = uri.resolve(location);
                        continue;
                    }
                    return new Result(code, elapsed(start), code >= 200 && code < 400, null);
                }
            }
        } catch (Exception e) {
            return new Result(null, elapsed(start), false, "Connection failed or URL blocked");
        }
        return new Result(null, elapsed(start), false, "Too many redirects");
    }

    private String readLine(BufferedReader in) throws IOException {
        StringBuilder s = new StringBuilder();
        int c;
        while ((c = in.read()) != -1 && c != '\n') {
            if (s.length() >= 8192) throw new IOException("Header too long");
            if (c != '\r') s.append((char)c);
        }
        return c == -1 && s.isEmpty() ? null : s.toString();
    }

    private int elapsed(long start) { return (int)((System.nanoTime() - start) / 1000000); }
}

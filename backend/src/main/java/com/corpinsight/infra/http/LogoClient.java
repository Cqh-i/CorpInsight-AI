package com.corpinsight.infra.http;

import com.corpinsight.infra.OutboundContext;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.util.concurrent.TimeUnit;

@Component
public class LogoClient {

    private static final Logger log = LoggerFactory.getLogger(LogoClient.class);
    private static final int MIN_IMAGE_BYTES = 100;

    private final OkHttpClient httpClient;
    private final String logoDevToken;

    public LogoClient(@Value("${logo.dev.token:}") String logoDevToken,
                      @Value("${http.proxy.host:}") String proxyHost,
                      @Value("${http.proxy.port:0}") int proxyPort) {
        this.logoDevToken = logoDevToken;
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .followRedirects(true);
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort > 0) {
            builder.proxy(new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, proxyPort)));
            log.info("LogoClient using proxy {}:{}", proxyHost, proxyPort);
        } else {
            String envProxy = System.getenv("HTTPS_PROXY");
            if (envProxy == null || envProxy.isBlank()) {
                envProxy = System.getenv("HTTP_PROXY");
            }
            if (envProxy != null && !envProxy.isBlank()) {
                try {
                    URI proxyUri = URI.create(envProxy);
                    String host = proxyUri.getHost();
                    int port = proxyUri.getPort();
                    if (host != null && port > 0) {
                        builder.proxy(new Proxy(Proxy.Type.HTTP, new InetSocketAddress(host, port)));
                        log.info("LogoClient using proxy from env: {}:{}", host, port);
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Failed to parse proxy env var '{}': {}", envProxy, e.getMessage());
                }
            }
        }
        this.httpClient = builder.build();
    }

    public byte[] fetchLogo(String domain, String customerName) {
        // Strategy 1: Logo.dev API
        if (logoDevToken != null && !logoDevToken.isBlank()) {
            String url = "https://img.logo.dev/" + domain + "?token=" + logoDevToken + "&size=128&format=png";
            byte[] logo = downloadImage(url, "Logo.dev", customerName);
            if (logo != null) {
                return logo;
            }
        }

        // Strategy 2: Google Favicon API
        String googleUrl = "https://www.google.com/s2/favicons?domain=" + domain + "&sz=128";
        return downloadImage(googleUrl, "Google Favicon", customerName);
    }

    private byte[] downloadImage(String url, String source, String customerName) {
        Request request = new Request.Builder().url(url).build();
        String safeUrl = (logoDevToken != null && !logoDevToken.isBlank())
                ? url.replace(logoDevToken, "***") : url;
        OutboundContext.addUrl(safeUrl);
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                log.warn("{} failed for {}: HTTP {}", source, customerName, response.code());
                return null;
            }
            byte[] bytes = response.body().bytes();
            if (bytes.length < MIN_IMAGE_BYTES) {
                log.warn("{} returned too-small image for {}: {} bytes", source, customerName, bytes.length);
                return null;
            }
            log.info("Fetched logo for {} from {} ({} bytes)", customerName, source, bytes.length);
            return bytes;
        } catch (IOException e) {
            log.warn("{} error for {}: {}", source, customerName, e.getMessage());
            return null;
        }
    }
}

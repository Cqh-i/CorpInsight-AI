package com.corpinsight.service;

import com.corpinsight.model.CompanySnapshot.Customer;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
public class LogoService {

    private static final Logger log = LoggerFactory.getLogger(LogoService.class);
    private static final int LOGO_SIZE = 128;
    private static final int MIN_IMAGE_BYTES = 100;

    private final OkHttpClient httpClient;
    private final ExecutorService executor;
    private final String logoDevToken;

    public LogoService(@Value("${logo.dev.token:}") String logoDevToken,
                        @Value("${http.proxy.host:}") String proxyHost,
                        @Value("${http.proxy.port:0}") int proxyPort) {
        this.logoDevToken = logoDevToken;
        OkHttpClient.Builder builder = new OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(15, TimeUnit.SECONDS)
                .followRedirects(true);
        if (proxyHost != null && !proxyHost.isBlank() && proxyPort > 0) {
            builder.proxy(new Proxy(Proxy.Type.HTTP, new InetSocketAddress(proxyHost, proxyPort)));
            log.info("LogoService using proxy {}:{}", proxyHost, proxyPort);
        } else {
            // Fallback: parse standard HTTP_PROXY / HTTPS_PROXY env vars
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
                        log.info("LogoService using proxy from env: {}:{}", host, port);
                    }
                } catch (IllegalArgumentException e) {
                    log.warn("Failed to parse proxy env var '{}': {}", envProxy, e.getMessage());
                }
            }
        }
        this.httpClient = builder.build();
        this.executor = Executors.newFixedThreadPool(6);
    }

    /**
     * Fetch logos for all customers concurrently.
     */
    public void fetchLogos(List<Customer> customers) {
        List<CompletableFuture<Void>> futures = customers.stream()
                .map(c -> CompletableFuture.runAsync(() -> fetchLogo(c), executor))
                .toList();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private void fetchLogo(Customer customer) {
        String domain = customer.getDomain();
        if (domain == null || domain.isBlank()) {
            log.warn("No domain for customer: {}, skipping logo fetch", customer.getName());
            return;
        }

        // Strategy 1: Logo.dev API
        if (logoDevToken != null && !logoDevToken.isBlank()) {
            String url = "https://img.logo.dev/" + domain + "?token=" + logoDevToken + "&size=128&format=png";
            byte[] logo = downloadImage(url, "Logo.dev", customer.getName());
            if (logo != null) {
                customer.setLogoUrl(url);
                customer.setLogoBytes(logo);
                return;
            }
        }

        // Strategy 2: Google Favicon API
        String googleUrl = "https://www.google.com/s2/favicons?domain=" + domain + "&sz=128";
        byte[] logo = downloadImage(googleUrl, "Google Favicon", customer.getName());
        if (logo != null) {
            customer.setLogoUrl(googleUrl);
            customer.setLogoBytes(logo);
            return;
        }

        // All sources failed — leave logoBytes null for text fallback in document renderers
        log.warn("All logo sources failed for {}, will use text fallback", customer.getName());
    }

    private byte[] downloadImage(String url, String source, String customerName) {
        Request request = new Request.Builder().url(url).build();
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

    /**
     * Generate a text placeholder image with the first letter of the company name.
     */
    byte[] generatePlaceholder(String companyName) {
        BufferedImage image = new BufferedImage(LOGO_SIZE, LOGO_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g.setColor(new Color(0x42, 0x85, 0xF4));
        g.fillRoundRect(0, 0, LOGO_SIZE, LOGO_SIZE, 16, 16);

        String initial = companyName != null && !companyName.isEmpty()
                ? companyName.substring(0, 1).toUpperCase() : "?";
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, LOGO_SIZE / 2));
        FontMetrics fm = g.getFontMetrics();
        int x = (LOGO_SIZE - fm.stringWidth(initial)) / 2;
        int y = (LOGO_SIZE - fm.getHeight()) / 2 + fm.getAscent();
        g.drawString(initial, x, y);

        g.dispose();
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ImageIO.write(image, "PNG", baos);
            return baos.toByteArray();
        } catch (IOException e) {
            log.error("Failed to generate placeholder for {}: {}", companyName, e.getMessage());
            return new byte[0];
        }
    }
}

package com.corpinsight.service;

import com.corpinsight.infra.http.LogoClient;
import com.corpinsight.model.CompanySnapshot.Customer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.MDC;

@Service
public class LogoService {

    private static final Logger log = LoggerFactory.getLogger(LogoService.class);
    private static final int LOGO_SIZE = 128;

    private final LogoClient logoClient;
    private final ExecutorService executor;

    public LogoService(LogoClient logoClient) {
        this.logoClient = logoClient;
        AtomicInteger counter = new AtomicInteger();
        ThreadFactory threadFactory = r -> {
            Thread t = new Thread(r, "logo-fetch-" + counter.incrementAndGet());
            t.setDaemon(true);
            return t;
        };
        this.executor = new ThreadPoolExecutor(
                6, 6, 0L, TimeUnit.MILLISECONDS,
                new LinkedBlockingQueue<>(50),
                threadFactory,
                new ThreadPoolExecutor.CallerRunsPolicy());
    }

    /**
     * Fetch logos for all customers concurrently.
     */
    public void fetchLogos(List<Customer> customers) {
        Map<String, String> parentContext = MDC.getCopyOfContextMap();
        List<CompletableFuture<Void>> futures = customers.stream()
                .map(c -> CompletableFuture.runAsync(() -> {
                    if (parentContext != null) {
                        MDC.setContextMap(parentContext);
                    }
                    try {
                        fetchLogo(c);
                    } finally {
                        MDC.clear();
                    }
                }, executor))
                .toList();
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();
    }

    private void fetchLogo(Customer customer) {
        String domain = customer.getDomain();
        if (domain == null || domain.isBlank()) {
            log.warn("No domain for customer: {}, skipping logo fetch", customer.getName());
            return;
        }

        byte[] logo = logoClient.fetchLogo(domain, customer.getName());
        if (logo != null) {
            customer.setLogoBytes(logo);
            return;
        }

        // All sources failed — leave logoBytes null for text fallback in document renderers
        log.warn("All logo sources failed for {}, will use text fallback", customer.getName());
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

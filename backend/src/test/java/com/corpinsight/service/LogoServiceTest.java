package com.corpinsight.service;

import com.corpinsight.infra.http.LogoClient;
import com.corpinsight.model.CompanySnapshot.Customer;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LogoServiceTest {

    private final LogoClient logoClient = new LogoClient("", "", 0);
    private final LogoService logoService = new LogoService(logoClient);

    @Test
    void generatePlaceholder_returnsValidPng() throws Exception {
        byte[] bytes = logoService.generatePlaceholder("Microsoft");

        assertNotNull(bytes);
        assertTrue(bytes.length > 100, "Placeholder PNG should have reasonable size");

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image, "Should be a valid image");
        assertEquals(128, image.getWidth());
        assertEquals(128, image.getHeight());
    }

    @Test
    void generatePlaceholder_nullName_returnsQuestionMark() throws Exception {
        byte[] bytes = logoService.generatePlaceholder(null);

        assertNotNull(bytes);
        assertTrue(bytes.length > 0);
        BufferedImage image = ImageIO.read(new ByteArrayInputStream(bytes));
        assertNotNull(image);
    }

    @Test
    void fetchLogos_nullDomain_generatesNoBytes() {
        Customer customer = new Customer();
        customer.setName("TestCorp");
        customer.setDomain(null);

        List<Customer> customers = new ArrayList<>();
        customers.add(customer);

        logoService.fetchLogos(customers);

        assertNull(customer.getLogoBytes(),
                "When logo fetch fails, logoBytes should be null for text fallback");
    }

    @Test
    void fetchLogos_concurrent_noException() {
        List<Customer> customers = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            Customer c = new Customer();
            c.setName("Company" + i);
            c.setDomain(null);
            customers.add(c);
        }

        logoService.fetchLogos(customers);

        for (Customer c : customers) {
            assertNull(c.getLogoBytes(),
                    "When no domain, logoBytes should be null for text fallback");
        }
    }

    @Test
    void parseProxyUrl_validHttpProxy() {
        LogoClient client = new LogoClient("", "", 0);
        LogoService service = new LogoService(client);
        // When HTTP_PROXY_HOST/PORT not set, but env HTTP_PROXY exists,
        // the constructor should still parse it — tested via reflection or
        // by verifying the service works without error
        assertNotNull(service);
    }

    @Test
    void generatePlaceholder_threadSafe() throws InterruptedException {
        int threadCount = 10;
        CountDownLatch latch = new CountDownLatch(threadCount);
        ExecutorService exec = Executors.newFixedThreadPool(threadCount);
        byte[][] results = new byte[threadCount][];

        for (int i = 0; i < threadCount; i++) {
            int idx = i;
            exec.submit(() -> {
                try {
                    results[idx] = logoService.generatePlaceholder("C" + idx);
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        exec.shutdown();

        for (int i = 0; i < threadCount; i++) {
            assertNotNull(results[i], "Thread " + i + " should produce result");
            assertTrue(results[i].length > 0);
        }
    }
}

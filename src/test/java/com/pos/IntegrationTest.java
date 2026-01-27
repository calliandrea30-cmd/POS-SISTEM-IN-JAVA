package com.pos;

import com.pos.model.Product;
import com.pos.model.Settings;
import com.pos.service.DataService;
import com.pos.util.DateUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class IntegrationTest {

    private DataService dataService;

    @BeforeEach
    void setUp() throws IOException {
        dataService = new DataService();
        // Clean up sales file for today to ensure clean state
        String dateStr = DateUtils.todayFile();
        Path salesFile = Paths.get("data", "sales", dateStr + "-sales.csv");
        Files.deleteIfExists(salesFile);
    }

    @Test
    void testFullFlow() {
        // 1. Load Products
        List<Product> products = dataService.loadProducts();
        assertNotNull(products, "Products should not be null");
        assertFalse(products.isEmpty(), "Default products should be created");

        Product p = products.get(0);
        assertNotNull(p.getName());
        assertTrue(p.getPrice() > 0);

        // 2. Load Settings
        Settings settings = dataService.loadSettings();
        assertNotNull(settings);
        assertNotNull(settings.getCurrentBusinessDate());

        // 3. Record a Sale
        String receiptId = dataService.generateReceiptId();
        String dateStr = settings.getCurrentBusinessDate();

        dataService.recordSale(receiptId, "T1", p.getName(), p.getPrice(), 2, p.getPrice() * 2, "Contanti");

        // 4. Verify Daily Stats
        DataService.DailyStats stats = dataService.getDailyStats();
        assertTrue(stats.getTotalRevenue() > 0, "Revenue should be positive");
        assertTrue(stats.getItemQuantities().containsKey(p.getName()), "Item should be in stats");
        assertEquals(2, stats.getItemQuantities().get(p.getName()).intValue());

        // 5. Verify File Existence
        Path salesFile = Paths.get("data", "sales", dateStr + "-sales.csv");
        assertTrue(Files.exists(salesFile), "Sales file should exist");
    }
}

package com.cyberpatrol.config;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Playwright;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class PlaywrightConfig {

    @Value("${cyberpatrol.playwright.headless:true}")
    private boolean headless;

    private volatile Playwright playwright;
    private volatile Browser browser;
    private final Object lock = new Object();

    /**
     * Lazily initializes and returns the shared Chromium Browser instance.
     * Callers should create and close their own BrowserContext per scan.
     */
    public Browser getBrowser() {
        if (browser == null || !browser.isConnected()) {
            synchronized (lock) {
                if (browser == null || !browser.isConnected()) {
                    closeQuietly();
                    log.info("Initializing Playwright Chromium browser (headless={})", headless);
                    playwright = Playwright.create();
                    BrowserType.LaunchOptions options = new BrowserType.LaunchOptions()
                            .setHeadless(headless)
                            .setArgs(java.util.List.of(
                                    "--no-sandbox",
                                    "--disable-dev-shm-usage",
                                    "--disable-gpu",
                                    "--disable-software-rasterizer",
                                    "--disable-extensions",
                                    "--disable-background-networking",
                                    "--disable-sync",
                                    "--mute-audio",
                                    "--no-first-run",
                                    "--no-zygote",
                                    "--renderer-process-limit=1",
                                    "--js-flags=--max-old-space-size=64",
                                    "--disable-blink-features=AutomationControlled"
                            ));
                    browser = playwright.chromium().launch(options);
                }
            }
        }
        return browser;
    }

    @PreDestroy
    public void closeQuietly() {
        try {
            if (browser != null) {
                browser.close();
                browser = null;
            }
        } catch (Exception e) {
            log.debug("Error closing Playwright browser: {}", e.getMessage());
        }
        try {
            if (playwright != null) {
                playwright.close();
                playwright = null;
            }
        } catch (Exception e) {
            log.debug("Error closing Playwright runtime: {}", e.getMessage());
        }
    }
}

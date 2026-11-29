package com.cyberpatrol.service;

import com.cyberpatrol.config.PlaywrightConfig;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.model.WebsiteProfile.CaptureStatus;
import com.cyberpatrol.util.FileUtil;
import com.cyberpatrol.util.HashUtil;
import com.cyberpatrol.util.RegexExtractor;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class PlaywrightService {

    private final PlaywrightConfig playwrightConfig;

    @Value("${cyberpatrol.storage.screenshots-dir:./screenshots}")
    private String screenshotsDir;

    @Value("${cyberpatrol.playwright.timeout-ms:20000}")
    private int timeoutMs;

    public void captureAndInspect(WebsiteProfile profile) {
        String targetUrl = profile.getTargetUrl();
        if (!targetUrl.toLowerCase(Locale.ROOT).startsWith("http")) {
            targetUrl = "https://" + targetUrl;
        }

        try {
            Browser browser = playwrightConfig.getBrowser();
            Browser.NewContextOptions contextOpts = new Browser.NewContextOptions()
                    .setViewportSize(1366, 768)
                    .setIgnoreHTTPSErrors(true)
                    .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36");

            try (BrowserContext context = browser.newContext(contextOpts);
                 Page page = context.newPage()) {

                Response response = page.navigate(targetUrl, new Page.NavigateOptions()
                        .setTimeout(timeoutMs)
                        .setWaitUntil(WaitUntilState.DOMCONTENTLOADED));

                page.waitForTimeout(800);

                int statusCode = response != null ? response.status() : 0;
                profile.setHttpStatusCode(statusCode);
                profile.setFinalRedirectUrl(truncate(page.url(), 1000));

                String visibleText = "";
                try {
                    visibleText = page.innerText("body");
                } catch (Exception ignored) {
                }
                profile.setVisibleText(visibleText);
                profile.setContentSha256(HashUtil.sha256(visibleText));

                // Save screenshot
                Path dir = FileUtil.ensureDirectory(screenshotsDir);
                String filename = "site_" + profile.getId() + "_" + System.currentTimeMillis() + ".png";
                Path screenshotFile = dir.resolve(FileUtil.sanitizeFilename(filename));
                byte[] pngBytes = page.screenshot(new Page.ScreenshotOptions().setPath(screenshotFile).setFullPage(false));
                profile.setScreenshotPath(truncate(screenshotFile.toString(), 500));
                profile.setScreenshotData(pngBytes);
                profile.setScreenshotSha256(HashUtil.sha256File(screenshotFile));

                // Inspect DOM features
                int formCount = page.locator("form").count();
                int passwordInputs = page.locator("input[type='password']").count();
                String lowerText = visibleText.toLowerCase(Locale.ROOT);

                profile.setHasInputForms(formCount > 0);
                profile.setHasLoginForm(passwordInputs > 0 || lowerText.contains("sign in") || lowerText.contains("login"));
                profile.setHasPaymentForm(
                        lowerText.contains("upi") || lowerText.contains("pay now")
                                || lowerText.contains("card number") || lowerText.contains("cvv")
                                || lowerText.contains("razorpay") || lowerText.contains("checkout")
                );

                Set<String> contacts = new LinkedHashSet<>();
                contacts.addAll(RegexExtractor.extractPhones(visibleText));
                contacts.addAll(RegexExtractor.extractEmails(visibleText));
                profile.setDetectedContacts(truncate(String.join(", ", contacts), 1000));

                // Detect CAPTCHA / geo-block / HTTP error states
                if (lowerText.contains("captcha") || lowerText.contains("verify you are human")
                        || page.locator("iframe[src*='recaptcha'], iframe[src*='turnstile'], iframe[src*='hcaptcha']").count() > 0) {
                    profile.setCaptureStatus(CaptureStatus.CAPTCHA);
                    profile.setCaptureError("Anti-bot / CAPTCHA challenge detected on page");
                } else if (statusCode == 403 || lowerText.contains("access denied") || lowerText.contains("not available in your country")) {
                    profile.setCaptureStatus(CaptureStatus.GEO_BLOCKED);
                    profile.setCaptureError("HTTP 403 / Geo-block or WAF restriction");
                } else if (statusCode >= 400) {
                    profile.setCaptureStatus(CaptureStatus.HTTP_ERROR);
                    profile.setCaptureError("HTTP status " + statusCode);
                } else {
                    profile.setCaptureStatus(CaptureStatus.SUCCESS);
                    profile.setCaptureError(null);
                }
            }
        } catch (TimeoutError te) {
            log.warn("Playwright timeout for {}: {}", targetUrl, te.getMessage());
            profile.setCaptureStatus(CaptureStatus.TIMEOUT);
            profile.setCaptureError("Navigation timed out after " + timeoutMs + " ms");
            fallbackJsoupInspect(profile, targetUrl);
        } catch (Throwable e) {
            log.warn("Playwright capture failed for {}: {}", targetUrl, e.getMessage());
            profile.setCaptureStatus(CaptureStatus.CONNECTION_ERROR);
            String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            profile.setCaptureError(truncate(msg, 800));
            fallbackJsoupInspect(profile, targetUrl);
        } finally {
            playwrightConfig.closeQuietly();
        }
    }

    private void fallbackJsoupInspect(WebsiteProfile profile, String targetUrl) {
        try {
            Connection.Response resp = Jsoup.connect(targetUrl)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(6000)
                    .ignoreHttpErrors(true)
                    .followRedirects(true)
                    .execute();
            int status = resp.statusCode();
            profile.setHttpStatusCode(status);
            profile.setFinalRedirectUrl(truncate(resp.url().toString(), 1000));
            Document doc = resp.parse();
            String visibleText = doc.body() != null ? doc.body().text() : "";
            profile.setVisibleText(visibleText);
            profile.setContentSha256(HashUtil.sha256(visibleText));
            String lower = visibleText.toLowerCase(Locale.ROOT);
            profile.setHasInputForms(!doc.select("form").isEmpty());
            profile.setHasLoginForm(!doc.select("input[type=password]").isEmpty() || lower.contains("sign in") || lower.contains("login"));
            profile.setHasPaymentForm(lower.contains("upi") || lower.contains("pay now") || lower.contains("card number") || lower.contains("cvv") || lower.contains("razorpay") || lower.contains("checkout"));
            Set<String> contacts = new LinkedHashSet<>();
            contacts.addAll(RegexExtractor.extractPhones(visibleText));
            contacts.addAll(RegexExtractor.extractEmails(visibleText));
            profile.setDetectedContacts(truncate(String.join(", ", contacts), 1000));
            if (status >= 200 && status < 400) {
                profile.setCaptureStatus(CaptureStatus.SUCCESS);
                profile.setCaptureError("Captured via lightweight HTTP fallback (no screenshot)");
            }
        } catch (Exception ex) {
            log.debug("Jsoup fallback also failed for {}: {}", targetUrl, ex.getMessage());
        }
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) return val;
        return val.substring(0, maxLen);
    }
}

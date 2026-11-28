package com.cyberpatrol.util;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class RegexExtractorTest {

    @Test
    void extractsUrlsDomainsPhonesUpiAndEmails() {
        String text = "Victim clicked https://fake-bank-kyc.xyz/login and paid Rs 5000 to scammer@ybl. "
                + "Contacted via +91 9876543210 or support@fake-bank-kyc.xyz and @telegram_scam.";

        Set<String> urls = RegexExtractor.extractUrls(text);
        Set<String> phones = RegexExtractor.extractPhones(text);
        Set<String> upis = RegexExtractor.extractUpiIds(text);
        Set<String> emails = RegexExtractor.extractEmails(text);
        Set<String> handles = RegexExtractor.extractSocialHandles(text);

        assertTrue(urls.contains("https://fake-bank-kyc.xyz/login"));
        assertTrue(phones.contains("+919876543210"));
        assertTrue(upis.contains("scammer@ybl"));
        assertTrue(emails.contains("support@fake-bank-kyc.xyz"));
        assertTrue(handles.contains("@telegram_scam"));
        assertEquals("fake-bank-kyc.xyz", RegexExtractor.extractDomainFromUrl("https://www.fake-bank-kyc.xyz/login"));
    }
}

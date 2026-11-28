package com.cyberpatrol.service;

import com.cyberpatrol.model.DomainIntelligence;
import com.cyberpatrol.model.WebsiteProfile;
import com.cyberpatrol.repository.DomainIntelligenceRepository;
import com.cyberpatrol.util.DomainAgeUtil;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.xbill.DNS.*;
import org.xbill.DNS.Record;

import javax.net.ssl.HttpsURLConnection;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URL;
import java.security.cert.Certificate;
import java.security.cert.X509Certificate;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class WhoisDnsService {

    private final DomainIntelligenceRepository domainIntelRepository;

    @Qualifier("externalWebClient")
    private final WebClient externalWebClient;

    private final ObjectMapper objectMapper;

    public DomainIntelligence collectAndSave(WebsiteProfile profile, String domain) {
        DomainIntelligence intel = domainIntelRepository.findByWebsiteProfileId(profile.getId())
                .orElse(DomainIntelligence.builder().websiteProfile(profile).domainName(domain).build());

        intel.setDomainName(domain);
        populateDnsRecords(intel, domain);
        populateWhois(intel, domain);
        populateIpAsn(intel);
        populateSslInfo(intel, domain);

        return domainIntelRepository.save(intel);
    }

    private void populateDnsRecords(DomainIntelligence intel, String domain) {
        intel.setARecords(String.join(", ", lookupRecords(domain, Type.A)));
        intel.setMxRecords(String.join(", ", lookupRecords(domain, Type.MX)));
        intel.setNsRecords(String.join(", ", lookupRecords(domain, Type.NS)));
        try {
            InetAddress addr = InetAddress.getByName(domain);
            intel.setResolvedIp(addr.getHostAddress());
        } catch (Exception e) {
            log.debug("InetAddress resolution failed for {}: {}", domain, e.getMessage());
        }
    }

    public List<String> lookupRecords(String domain, int type) {
        List<String> results = new ArrayList<>();
        try {
            Lookup lookup = new Lookup(domain, type);
            Record[] records = lookup.run();
            if (records != null) {
                for (Record rec : records) {
                    results.add(rec.rdataToString());
                }
            }
        } catch (Exception e) {
            log.debug("DNS lookup type={} failed for {}: {}", type, domain, e.getMessage());
        }
        return results;
    }

    private void populateWhois(DomainIntelligence intel, String domain) {
        try {
            String ianaResp = queryWhoisServer("whois.iana.org", domain);
            String referralServer = extractField(ianaResp, "refer");
            String rawWhois = (referralServer != null && !referralServer.isBlank())
                    ? queryWhoisServer(referralServer.trim(), domain)
                    : ianaResp;

            intel.setRawWhois(rawWhois);
            intel.setRegistrar(firstNonNull(
                    extractField(rawWhois, "Registrar"),
                    extractField(rawWhois, "Sponsoring Registrar")
            ));
            intel.setAbuseEmail(firstNonNull(
                    extractField(rawWhois, "Registrar Abuse Contact Email"),
                    extractField(rawWhois, "Abuse Email")
            ));

            LocalDate created = DomainAgeUtil.parseDate(firstNonNull(
                    extractField(rawWhois, "Creation Date"),
                    extractField(rawWhois, "Created On"),
                    extractField(rawWhois, "Registration Time")
            ));
            LocalDate expiry = DomainAgeUtil.parseDate(firstNonNull(
                    extractField(rawWhois, "Registry Expiry Date"),
                    extractField(rawWhois, "Registrar Registration Expiration Date"),
                    extractField(rawWhois, "Expiration Date")
            ));

            intel.setCreationDate(created);
            intel.setExpiryDate(expiry);
            intel.setDomainAgeDays(DomainAgeUtil.calculateAgeDays(created));

            String lower = rawWhois == null ? "" : rawWhois.toLowerCase(Locale.ROOT);
            intel.setWhoisPrivacyProtected(
                    lower.contains("privacy") || lower.contains("redacted for privacy") || lower.contains("whoisguard")
            );
        } catch (Exception e) {
            log.debug("WHOIS lookup failed for {}: {}", domain, e.getMessage());
        }
    }

    private String queryWhoisServer(String server, String query) throws Exception {
        StringBuilder sb = new StringBuilder();
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(server, 43), 5000);
            socket.setSoTimeout(5000);
            PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
            out.println(query);
            try (BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null) {
                    sb.append(line).append("\n");
                }
            }
        }
        return sb.toString();
    }

    private void populateIpAsn(DomainIntelligence intel) {
        String ip = intel.getResolvedIp();
        if (ip == null || ip.isBlank()) return;
        try {
            String json = externalWebClient.get()
                    .uri("http://ip-api.com/json/{ip}?fields=isp,org,as", ip)
                    .retrieve()
                    .bodyToMono(String.class)
                    .block();
            if (json != null) {
                JsonNode node = objectMapper.readTree(json);
                intel.setHostingProvider(node.path("isp").asText(node.path("org").asText(null)));
                intel.setAsn(node.path("as").asText(null));
            }
        } catch (Exception e) {
            log.debug("ASN/Hosting lookup failed for {}: {}", ip, e.getMessage());
        }
    }

    private void populateSslInfo(DomainIntelligence intel, String domain) {
        HttpsURLConnection conn = null;
        try {
            URL url = new URL("https://" + domain);
            conn = (HttpsURLConnection) url.openConnection();
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(5000);
            conn.connect();
            Certificate[] certs = conn.getServerCertificates();
            if (certs != null && certs.length > 0 && certs[0] instanceof X509Certificate x509) {
                intel.setSslIssuer(x509.getIssuerX500Principal().getName());
                intel.setSslValidUntil(x509.getNotAfter().toInstant()
                        .atZone(ZoneId.systemDefault()).toLocalDateTime());
            }
        } catch (Exception e) {
            log.debug("SSL check failed for {}: {}", domain, e.getMessage());
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String extractField(String raw, String fieldName) {
        if (raw == null) return null;
        Pattern p = Pattern.compile("(?im)^\\s*" + Pattern.quote(fieldName) + "\\s*:\\s*(.+)$");
        Matcher m = p.matcher(raw);
        return m.find() ? m.group(1).trim() : null;
    }

    private String firstNonNull(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) return v;
        }
        return null;
    }
}

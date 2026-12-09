package com.cloudsentinel.service;

import com.cloudsentinel.entity.SecurityScan;
import com.cloudsentinel.repository.SecurityScanRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class SecurityScanService {

    private final List<Pattern> secretPatterns =
            new ArrayList<>();

    private final SecurityScanRepository securityScanRepository;

    public SecurityScanService(
            SecurityScanRepository securityScanRepository) {

        this.securityScanRepository =
                securityScanRepository;

        secretPatterns.add(
                Pattern.compile(
                        "AKIA[0-9A-Z]{16}",
                        Pattern.CASE_INSENSITIVE
                )
        );

        secretPatterns.add(
                Pattern.compile(
                        "github_pat_[A-Za-z0-9_]{20,}",
                        Pattern.CASE_INSENSITIVE
                )
        );

        secretPatterns.add(
                Pattern.compile(
                        "ghp_[A-Za-z0-9]{20,}",
                        Pattern.CASE_INSENSITIVE
                )
        );

        secretPatterns.add(
                Pattern.compile(
                        "AIza[0-9A-Za-z\\-_]{20,}",
                        Pattern.CASE_INSENSITIVE
                )
        );

        secretPatterns.add(
                Pattern.compile(
                        "-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----",
                        Pattern.CASE_INSENSITIVE
                )
        );
    }

    public List<String> scanText(String content) {

        List<String> findings =
                new ArrayList<>();

        if (content == null ||
                content.isEmpty()) {

            return findings;
        }

        for (Pattern pattern : secretPatterns) {

            if (pattern.matcher(content).find()) {

                findings.add(
                        "Possible secret detected: "
                                + pattern.pattern()
                );
            }
        }

        return findings;
    }

    public void saveScanResult(
            Long projectId,
            int filesScanned,
            List<String> findings) {

        int findingsCount = findings.size();

        String status;

        if (findingsCount == 0) {
            status = "PASS";
        } else {
            status = "WARNING";
        }

        SecurityScan securityScan =
                new SecurityScan(
                        projectId,
                        status,
                        filesScanned,
                        findingsCount,
                        LocalDateTime.now()
                );

        securityScanRepository.save(
                securityScan
        );
    }
}
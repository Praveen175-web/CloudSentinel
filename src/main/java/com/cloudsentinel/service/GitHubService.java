
package com.cloudsentinel.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
public class GitHubService {

    private final RestTemplate restTemplate =
            new RestTemplate();

    private final SecurityScanService securityScanService;

    public GitHubService(
            SecurityScanService securityScanService) {

        this.securityScanService =
                securityScanService;
    }

    private HttpHeaders createHeaders() {

        String token = System.getenv("GITHUB_TOKEN");

        if (token == null || token.isBlank()) {
            throw new IllegalStateException(
                    "GITHUB_TOKEN environment variable is not configured."
            );
        }

        HttpHeaders headers = new HttpHeaders();

        headers.set(
                "Authorization",
                "Bearer " + token
        );

        headers.set(
                "Accept",
                "application/vnd.github+json"
        );

        headers.set(
                "X-GitHub-Api-Version",
                "2022-11-28"
        );

        return headers;
    }

    private Map<String, Object> getFromGitHub(String url) {

        HttpEntity<Void> request =
                new HttpEntity<>(createHeaders());

        ResponseEntity<Map> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        request,
                        Map.class
                );

        return response.getBody();
    }

    public Map<String, Object> getRepository(
            String owner,
            String repository) {

        String url =
                "https://api.github.com/repos/"
                        + owner
                        + "/"
                        + repository;

        return getFromGitHub(url);
    }

    public String getFileContent(String url) {

        Map<String, Object> fileInfo =
                getFromGitHub(url);

        if (fileInfo == null ||
                fileInfo.get("content") == null) {

            throw new RuntimeException(
                    "Could not read file content from GitHub."
            );
        }

        String encodedContent =
                fileInfo.get("content").toString();

        byte[] decodedBytes =
                Base64.getMimeDecoder().decode(
                        encodedContent
                );

        return new String(
                decodedBytes,
                StandardCharsets.UTF_8
        );
    }

    public List<String> scanRepository(
            String owner,
            String repository,
            Long projectId) {

        List<String> findings =
                new ArrayList<>();

        Map<String, Object> repositoryInfo =
                getRepository(
                        owner,
                        repository
                );

        if (repositoryInfo == null) {

            findings.add(
                    "GitHub repository could not be found."
            );

            saveScan(projectId, 0, findings);

            return findings;
        }

        String defaultBranch =
                (String) repositoryInfo.get(
                        "default_branch"
                );

        if (defaultBranch == null ||
                defaultBranch.isBlank()) {

            findings.add(
                    "Default branch could not be found."
            );

            saveScan(projectId, 0, findings);

            return findings;
        }

        String treeUrl =
                "https://api.github.com/repos/"
                        + owner
                        + "/"
                        + repository
                        + "/git/trees/"
                        + defaultBranch
                        + "?recursive=1";

        Map<String, Object> treeResponse =
                getFromGitHub(treeUrl);

        if (treeResponse == null) {

            findings.add(
                    "Could not read GitHub repository files."
            );

            saveScan(projectId, 0, findings);

            return findings;
        }

        Object treeObject =
                treeResponse.get("tree");

        if (!(treeObject instanceof List<?>)) {

            findings.add(
                    "No repository files were found."
            );

            saveScan(projectId, 0, findings);

            return findings;
        }

        List<?> tree = (List<?>) treeObject;

        int scannedFiles = 0;

        for (Object item : tree) {

            if (!(item instanceof Map<?, ?>)) {
                continue;
            }

            Map<?, ?> file = (Map<?, ?>) item;

            Object typeObject = file.get("type");
            Object pathObject = file.get("path");
            Object urlObject = file.get("url");

            if (typeObject == null ||
                    pathObject == null ||
                    urlObject == null) {
                continue;
            }

            String type = typeObject.toString();
            String path = pathObject.toString();
            String fileUrl = urlObject.toString();

            if (!"blob".equals(type)) {
                continue;
            }

            if (!isScannableFile(path)) {
                continue;
            }

            if (scannedFiles >= 50) {
                break;
            }

            try {

                Map<String, Object> blob =
                        getFromGitHub(fileUrl);

                if (blob == null ||
                        blob.get("content") == null) {
                    continue;
                }

                String encodedContent =
                        blob.get("content").toString();

                String decodedContent =
                        new String(
                                Base64.getMimeDecoder()
                                        .decode(encodedContent),
                                StandardCharsets.UTF_8
                        );

                List<String> fileFindings =
                        securityScanService.scanText(
                                decodedContent
                        );

                for (String finding : fileFindings) {

                    findings.add(
                            path + " - " + finding
                    );
                }

                scannedFiles++;

            } catch (Exception e) {

                System.out.println(
                        "Could not scan file: " + path
                );
            }
        }

        saveScan(
                projectId,
                scannedFiles,
                findings
        );

        if (findings.isEmpty()) {

            findings.add(
                    "Security scan completed. "
                            + scannedFiles
                            + " files scanned. "
                            + "No suspicious secrets were detected."
            );
        }

        return findings;
    }

    private void saveScan(
            Long projectId,
            int filesScanned,
            List<String> findings) {

        securityScanService.saveScanResult(
                projectId,
                filesScanned,
                findings
        );
    }

    private boolean isScannableFile(String path) {

        String lowerPath = path.toLowerCase();

        String[] ignoredExtensions = {
                ".png", ".jpg", ".jpeg", ".gif",
                ".webp", ".ico", ".pdf", ".zip",
                ".jar", ".class", ".exe", ".dll",
                ".mp4", ".mp3", ".woff", ".woff2",
                ".ttf", ".otf"
        };

        for (String extension : ignoredExtensions) {

            if (lowerPath.endsWith(extension)) {
                return false;
            }
        }

        return true;
    }
}

package com.cloudsentinel.service;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DependencyScanService {

    private final RestTemplate restTemplate = new RestTemplate();

    private final Pattern mavenDependencyPattern = Pattern.compile(
            "<dependency>\\s*" +
                    "<groupId>(.*?)</groupId>\\s*" +
                    "<artifactId>(.*?)</artifactId>\\s*" +
                    "(?:<version>(.*?)</version>)?",
            Pattern.DOTALL
    );

    private final Pattern gradleDependencyPattern = Pattern.compile(
            "(?:implementation|api|compileOnly|runtimeOnly|testImplementation|testRuntimeOnly|classpath)\\s*\\(?\\s*['\"]([^'\"]+)['\"]"
    );

    public List<String> findDependencies(String fileContent) {

        List<String> dependencies = new ArrayList<>();

        if (fileContent == null || fileContent.isBlank()) {
            return dependencies;
        }

        if (fileContent.contains("<project")
                || fileContent.contains("<dependencies")) {

            findMavenDependencies(fileContent, dependencies);

        } else {

            findGradleDependencies(fileContent, dependencies);
        }

        return dependencies;
    }

    private void findMavenDependencies(
            String pomContent,
            List<String> dependencies) {

        Matcher matcher = mavenDependencyPattern.matcher(pomContent);

        while (matcher.find()) {

            String groupId = matcher.group(1).trim();
            String artifactId = matcher.group(2).trim();
            String version = matcher.group(3);

            if (version == null || version.isBlank()) {
                version = "version-managed";
            } else {
                version = version.trim();
            }

            dependencies.add(
                    groupId + ":" + artifactId + ":" + version
            );
        }
    }

    private void findGradleDependencies(
            String gradleContent,
            List<String> dependencies) {

        Matcher matcher = gradleDependencyPattern.matcher(gradleContent);

        while (matcher.find()) {

            String dependency = matcher.group(1).trim();
            String[] parts = dependency.split(":");

            if (parts.length >= 3) {

                String groupId = parts[0];
                String artifactId = parts[1];
                String version = parts[2];

                if (version.isBlank()
                        || version.startsWith("$")
                        || version.startsWith("{")) {
                    version = "version-managed";
                }

                dependencies.add(
                        groupId + ":" + artifactId + ":" + version
                );

            } else if (parts.length == 2) {

                dependencies.add(
                        parts[0] + ":" + parts[1] + ":version-managed"
                );
            }
        }
    }

    public List<String> checkVulnerabilities(
            List<String> dependencies) {

        List<String> vulnerabilities = new ArrayList<>();

        for (String dependency : dependencies) {

            String[] parts = dependency.split(":", -1);

            if (parts.length != 3) {
                continue;
            }

            String groupId = parts[0];
            String artifactId = parts[1];
            String version = parts[2];

            if ("version-managed".equals(version)) {
                continue;
            }

            try {

                String url = "https://api.osv.dev/v1/query";

                HttpHeaders headers = new HttpHeaders();
                headers.set("Content-Type", "application/json");

                String json =
                        "{"
                                + "\"package\":{"
                                + "\"name\":\""
                                + groupId + ":" + artifactId
                                + "\","
                                + "\"ecosystem\":\"Maven\""
                                + "},"
                                + "\"version\":\""
                                + version
                                + "\""
                                + "}";

                HttpEntity<String> request =
                        new HttpEntity<>(json, headers);

                ResponseEntity<Map> response =
                        restTemplate.exchange(
                                url,
                                HttpMethod.POST,
                                request,
                                Map.class
                        );

                Map body = response.getBody();

                if (body == null) {
                    continue;
                }

                Object vulnsObject = body.get("vulns");

                if (vulnsObject instanceof List<?> vulns) {

                    for (Object vulnObject : vulns) {

                        if (vulnObject instanceof Map<?, ?> vuln) {

                            Object id = vuln.get("id");
                            Object summary = vuln.get("summary");

                            vulnerabilities.add(
                                    dependency
                                            + " - Vulnerability: "
                                            + (id != null ? id : "Unknown")
                                            + " - "
                                            + (summary != null
                                            ? summary
                                            : "No description")
                            );
                        }
                    }
                }

            } catch (Exception e) {

                vulnerabilities.add(
                        dependency
                                + " - Could not check vulnerability database."
                );
            }
        }

        return vulnerabilities;
    }
}
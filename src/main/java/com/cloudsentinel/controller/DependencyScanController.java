package com.cloudsentinel.controller;

import com.cloudsentinel.entity.DependencyScanHistory;
import com.cloudsentinel.entity.Project;
import com.cloudsentinel.entity.User;
import com.cloudsentinel.repository.DependencyScanHistoryRepository;
import com.cloudsentinel.repository.ProjectRepository;
import com.cloudsentinel.repository.UserRepository;
import com.cloudsentinel.service.DependencyScanService;
import com.cloudsentinel.service.GitHubService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/dependency-scan")
public class DependencyScanController {

    private final GitHubService gitHubService;
    private final DependencyScanService dependencyScanService;
    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final DependencyScanHistoryRepository historyRepository;

    public DependencyScanController(
            GitHubService gitHubService,
            DependencyScanService dependencyScanService,
            ProjectRepository projectRepository,
            UserRepository userRepository,
            DependencyScanHistoryRepository historyRepository) {

        this.gitHubService = gitHubService;
        this.dependencyScanService = dependencyScanService;
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.historyRepository = historyRepository;
    }

    @PostMapping("/check")
    public ResponseEntity<?> checkDependencies(
            @RequestParam Long projectId,
            Authentication authentication) {

        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Please log in first."));
        }

        Optional<User> userOptional =
                userRepository.findByEmail(authentication.getName());

        if (userOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not found."));
        }

        User user = userOptional.get();

        Optional<Project> projectOptional =
                projectRepository.findById(projectId);

        if (projectOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Project not found."));
        }

        Project project = projectOptional.get();

        if (!project.getUserId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You do not own this project."));
        }

        try {
            String githubUrl = project.getGithubUrl();

            if (githubUrl == null || githubUrl.isBlank()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "GitHub repository URL is missing."));
            }

            String cleanedUrl = githubUrl.trim();

            if (cleanedUrl.endsWith("/")) {
                cleanedUrl = cleanedUrl.substring(0, cleanedUrl.length() - 1);
            }

            String[] parts = cleanedUrl.split("/");

            if (parts.length < 2) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Invalid GitHub repository URL."));
            }

            String owner = parts[parts.length - 2];
            String repository = parts[parts.length - 1]
                    .replace(".git", "");

            Map<String, Object> repositoryInfo =
                    gitHubService.getRepository(owner, repository);

            Object branchObject = repositoryInfo.get("default_branch");

            if (branchObject == null) {
                return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                        .body(Map.of(
                                "error",
                                "Could not determine the repository's default branch."
                        ));
            }

            String branch = branchObject.toString();

            String[] buildFiles = {
                    "pom.xml",
                    "build.gradle",
                    "build.gradle.kts"
            };

            String selectedBuildFile = null;
            String fileContent = null;

            for (String buildFile : buildFiles) {
                try {
                    String encodedBranch = URLEncoder.encode(
                            branch,
                            StandardCharsets.UTF_8
                    );

                    String fileUrl = "https://api.github.com/repos/"
                            + owner + "/"
                            + repository
                            + "/contents/"
                            + buildFile
                            + "?ref="
                            + encodedBranch;

                    fileContent = gitHubService.getFileContent(fileUrl);
                    selectedBuildFile = buildFile;
                    break;

                } catch (Exception ignored) {
                    // Try the next supported build file.
                }
            }

            if (selectedBuildFile == null || fileContent == null) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of(
                                "error",
                                "No supported build file was found. Expected pom.xml, build.gradle, or build.gradle.kts."
                        ));
            }

            List<String> dependencies =
                    dependencyScanService.findDependencies(fileContent);

            List<String> vulnerabilities =
                    dependencyScanService.checkVulnerabilities(dependencies);

            int databaseErrors = 0;
            int vulnerabilitiesFound = 0;

            for (String finding : vulnerabilities) {
                if (finding.toLowerCase().contains(
                        "could not check vulnerability database")) {
                    databaseErrors++;
                } else {
                    vulnerabilitiesFound++;
                }
            }

            String status;

            if (databaseErrors > 0) {
                status = "INCOMPLETE";
            } else if (vulnerabilitiesFound > 0) {
                status = "WARNING";
            } else {
                status = "PASS";
            }

            DependencyScanHistory history = new DependencyScanHistory();

            history.setProjectId(projectId);
            history.setRepositoryName(owner + "/" + repository);
            history.setBuildFile(selectedBuildFile);
            history.setDependenciesFound(dependencies.size());
            history.setVulnerabilitiesFound(vulnerabilitiesFound);
            history.setDatabaseErrors(databaseErrors);
            history.setStatus(status);
            history.setDependenciesText(String.join("\n", dependencies));
            history.setVulnerabilitiesText(String.join("\n", vulnerabilities));

            DependencyScanHistory savedHistory =
                    historyRepository.save(history);

            Map<String, Object> response = new HashMap<>();

            response.put("message", "Dependency scan completed.");
            response.put("historyId", savedHistory.getId());
            response.put("projectId", projectId);
            response.put("repository", owner + "/" + repository);
            response.put("buildFile", selectedBuildFile);
            response.put("dependenciesFound", dependencies.size());
            response.put("vulnerabilitiesFound", vulnerabilitiesFound);
            response.put("databaseErrors", databaseErrors);
            response.put("status", status);
            response.put("dependencies", dependencies);
            response.put("vulnerabilities", vulnerabilities);

            return ResponseEntity.ok(response);

        } catch (Exception exception) {
            Map<String, Object> error = new HashMap<>();
            error.put("error", "Dependency scan failed.");
            error.put("details", exception.getMessage());

            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(error);
        }
    }

    @GetMapping("/history")
    public ResponseEntity<?> getScanHistory(
            @RequestParam Long projectId,
            Authentication authentication) {

        if (authentication == null || authentication.getName() == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Please log in first."));
        }

        Optional<User> userOptional =
                userRepository.findByEmail(authentication.getName());

        if (userOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "User not found."));
        }

        User user = userOptional.get();

        Optional<Project> projectOptional =
                projectRepository.findById(projectId);

        if (projectOptional.isEmpty()) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "Project not found."));
        }

        Project project = projectOptional.get();

        if (!project.getUserId().equals(user.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "You do not own this project."));
        }

        List<DependencyScanHistory> histories =
                historyRepository.findByProjectIdOrderByCreatedAtDesc(projectId);

        List<Map<String, Object>> results = new ArrayList<>();

        for (DependencyScanHistory history : histories) {
            Map<String, Object> result = new HashMap<>();

            result.put("id", history.getId());
            result.put("projectId", history.getProjectId());
            result.put("repository", history.getRepositoryName());
            result.put("buildFile", history.getBuildFile());
            result.put("dependenciesFound", history.getDependenciesFound());
            result.put("vulnerabilitiesFound", history.getVulnerabilitiesFound());
            result.put("databaseErrors", history.getDatabaseErrors());
            result.put("status", history.getStatus());
            result.put("dependencies", history.getDependenciesText());
            result.put("vulnerabilities", history.getVulnerabilitiesText());
            result.put("createdAt", history.getCreatedAt());

            results.add(result);
        }

        return ResponseEntity.ok(results);
    }
}

package com.cloudsentinel.controller;

import com.cloudsentinel.entity.Project;
import com.cloudsentinel.repository.ProjectRepository;
import com.cloudsentinel.service.GitHubService;
import com.cloudsentinel.service.SecurityScanService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/security-scan")
public class SecurityScanController {

    private final SecurityScanService securityScanService;
    private final ProjectRepository projectRepository;
    private final GitHubService gitHubService;

    public SecurityScanController(
            SecurityScanService securityScanService,
            ProjectRepository projectRepository,
            GitHubService gitHubService) {

        this.securityScanService =
                securityScanService;

        this.projectRepository =
                projectRepository;

        this.gitHubService =
                gitHubService;
    }

    @PostMapping("/text")
    public List<String> scanText(
            @RequestBody String content) {

        return securityScanService.scanText(content);
    }

    @PostMapping("/project")
    public List<String> scanProject(
            @RequestParam Long projectId) {

        Project project =
                projectRepository.findById(projectId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        String githubUrl =
                project.getGithubUrl();

        System.out.println(
                "Security scan started for project: "
                        + project.getName()
        );

        System.out.println(
                "GitHub URL: "
                        + githubUrl
        );

        String[] parts =
                githubUrl
                        .replace(
                                "https://github.com/",
                                ""
                        )
                        .replace(
                                "http://github.com/",
                                ""
                        )
                        .split("/");

        if (parts.length < 2) {

            throw new RuntimeException(
                    "Invalid GitHub repository URL"
            );
        }

        String owner =
                parts[0];

        String repository =
                parts[1]
                        .replace(
                                ".git",
                                ""
                        );

        return gitHubService.scanRepository(
                owner,
                repository,
                projectId
        );
    }
}
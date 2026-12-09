package com.cloudsentinel.controller;

import com.cloudsentinel.entity.Project;
import com.cloudsentinel.repository.ProjectRepository;
import com.cloudsentinel.service.GitHubService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/github")
public class GitHubController {

    private final GitHubService gitHubService;

    private final ProjectRepository projectRepository;

    public GitHubController(
            GitHubService gitHubService,
            ProjectRepository projectRepository) {

        this.gitHubService =
                gitHubService;

        this.projectRepository =
                projectRepository;
    }

    @GetMapping("/repository")
    public Map<String, Object> getRepository(
            @RequestParam String owner,
            @RequestParam String repository) {

        return gitHubService.getRepository(
                owner,
                repository
        );
    }

    @GetMapping("/scan")
    public List<String> scanRepository(
            @RequestParam String owner,
            @RequestParam String repository,
            @RequestParam Long projectId) {

        Project project =
                projectRepository.findById(projectId)
                        .orElseThrow(() ->
                                new RuntimeException(
                                        "Project not found"
                                )
                        );

        return gitHubService.scanRepository(
                owner,
                repository,
                project.getId()
        );
    }
}
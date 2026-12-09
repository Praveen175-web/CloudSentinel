package com.cloudsentinel.controller;

import com.cloudsentinel.entity.Project;
import com.cloudsentinel.entity.User;
import com.cloudsentinel.repository.ProjectRepository;
import com.cloudsentinel.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/projects")
public class ProjectController {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;

    public ProjectController(ProjectRepository projectRepository,
                             UserRepository userRepository) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
    }

    // Create project for the logged-in user
    @PostMapping
    public Project createProject(
            @RequestBody Project project,
            Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        project.setUserId(user.getId());

        return projectRepository.save(project);
    }

    // Get projects of the logged-in user
    @GetMapping("/my")
    public List<Project> getMyProjects(
            Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return projectRepository.findByUserId(user.getId());
    }
}
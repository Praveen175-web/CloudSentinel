package com.cloudsentinel.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "dependency_scan_history")
public class DependencyScanHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long projectId;
    private String repositoryName;
    private String buildFile;
    private int dependenciesFound;
    private int vulnerabilitiesFound;
    private int databaseErrors;
    private String status;

    @Lob
    private String dependenciesText;

    @Lob
    private String vulnerabilitiesText;

    private LocalDateTime createdAt;

    public DependencyScanHistory() {
    }

    @PrePersist
    public void beforeSave() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getProjectId() {
        return projectId;
    }

    public void setProjectId(Long projectId) {
        this.projectId = projectId;
    }

    public String getRepositoryName() {
        return repositoryName;
    }

    public void setRepositoryName(String repositoryName) {
        this.repositoryName = repositoryName;
    }

    public String getBuildFile() {
        return buildFile;
    }

    public void setBuildFile(String buildFile) {
        this.buildFile = buildFile;
    }

    public int getDependenciesFound() {
        return dependenciesFound;
    }

    public void setDependenciesFound(int dependenciesFound) {
        this.dependenciesFound = dependenciesFound;
    }

    public int getVulnerabilitiesFound() {
        return vulnerabilitiesFound;
    }

    public void setVulnerabilitiesFound(int vulnerabilitiesFound) {
        this.vulnerabilitiesFound = vulnerabilitiesFound;
    }

    public int getDatabaseErrors() {
        return databaseErrors;
    }

    public void setDatabaseErrors(int databaseErrors) {
        this.databaseErrors = databaseErrors;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getDependenciesText() {
        return dependenciesText;
    }

    public void setDependenciesText(String dependenciesText) {
        this.dependenciesText = dependenciesText;
    }

    public String getVulnerabilitiesText() {
        return vulnerabilitiesText;
    }

    public void setVulnerabilitiesText(String vulnerabilitiesText) {
        this.vulnerabilitiesText = vulnerabilitiesText;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}


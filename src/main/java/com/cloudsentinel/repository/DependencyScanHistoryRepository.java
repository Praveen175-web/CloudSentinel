package com.cloudsentinel.repository;

import com.cloudsentinel.entity.DependencyScanHistory;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DependencyScanHistoryRepository
        extends JpaRepository<DependencyScanHistory, Long> {

    List<DependencyScanHistory> findByProjectIdOrderByCreatedAtDesc(
            Long projectId
    );
}
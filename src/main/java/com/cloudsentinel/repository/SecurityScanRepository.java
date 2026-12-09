package com.cloudsentinel.repository;

import com.cloudsentinel.entity.SecurityScan;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SecurityScanRepository
        extends JpaRepository<SecurityScan, Long> {

    List<SecurityScan> findByProjectIdOrderByScannedAtDesc(
            Long projectId
    );
}

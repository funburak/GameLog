package com.funburak.gamelog.repository;

import com.funburak.gamelog.entity.PendingProcess;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface PendingProcessRepository extends JpaRepository<PendingProcess, Long> {

    List<PendingProcess> findByStatus(String status);

    long countByStatus(String status);

    Optional<PendingProcess> findByExecutableName(String executableName);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT OR IGNORE INTO pending_process (executable_name, executable_path, first_seen_at, status)
            VALUES (:name, :path, :firstSeenAt, 'PENDING')
            """, nativeQuery = true)
    void insertIfAbsent(String name, String path, Instant firstSeenAt);
}

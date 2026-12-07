package com.funburak.gamelog.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "pending_process", uniqueConstraints = @UniqueConstraint(columnNames = "executable_name"))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PendingProcess {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "executable_name", nullable = false)
    private String executableName;

    @Column(name = "executable_path")
    private String executablePath;

    @Column(name = "first_seen_at", nullable = false)
    private Instant firstSeenAt;

    @Column(name = "status", nullable = false)
    private String status; // PENDING, IGNORED
}

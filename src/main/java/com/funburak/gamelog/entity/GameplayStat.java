package com.funburak.gamelog.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(
        name = "gameplay_stat",
        uniqueConstraints = @UniqueConstraint(columnNames = {"game_name", "year_month"})
)
@Getter
@Setter
@Builder
public class GameplayStat {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "game_name", nullable = false)
    private String gameName;

    @Column(name = "year_month", nullable = false, length = 7) // yyyy-MM
    private String yearMonth;

    @Column(name = "launch_count", nullable = false)
    private Long launchCount;

    @Column(name = "time_played_seconds", nullable = false)
    private Long timePlayedSeconds;
}

package com.funburak.gamelog.repository;

import com.funburak.gamelog.entity.GameplayStat;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GameplayStatRepository extends JpaRepository<GameplayStat, Long> {

    interface MonthlyUsageRow {
        String getGameName();
        Long getLaunchCount();
        Long getTimePlayedSeconds();
    }

    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO gameplay_stat (game_name, year_month, launch_count, time_played_seconds)
        VALUES (:gameName, :yearMonth, 1, 0)
        ON CONFLICT (game_name, year_month)
        DO UPDATE SET launch_count = gameplay_stat.launch_count + 1
        """, nativeQuery = true)
    void incrementLaunch(String gameName, String yearMonth);

    @Modifying
    @Transactional
    @Query(value = """
        INSERT INTO gameplay_stat (game_name, year_month, launch_count, time_played_seconds)
        VALUES (:gameName, :yearMonth, 0, :seconds)
        ON CONFLICT (game_name, year_month)
        DO UPDATE SET time_played_seconds = gameplay_stat.time_played_seconds + :seconds
        """, nativeQuery = true)
    void addPlayedSeconds(String gameName, String yearMonth, long seconds);

    @Query(value = """
        SELECT game_name AS gameName,
               launch_count AS launchCount,
               time_played_seconds AS timePlayedSeconds
        FROM gameplay_stat
        WHERE year_month = :yearMonth
        ORDER BY time_played_seconds DESC, launch_count DESC
        """, nativeQuery = true)
    List<MonthlyUsageRow> findMonthlyReport(String yearMonth);

    @Query(value = "SELECT DISTINCT year_month FROM gameplay_stat ORDER BY year_month DESC", nativeQuery = true)
    List<String> findAllYearMonths();
}

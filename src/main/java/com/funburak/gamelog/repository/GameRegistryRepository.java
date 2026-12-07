package com.funburak.gamelog.repository;

import com.funburak.gamelog.entity.GameRegistry;
import jakarta.transaction.Transactional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface GameRegistryRepository extends JpaRepository<GameRegistry, Long> {

    Optional<GameRegistry> findByExecutableName(String executableName);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO game_registry (executable_name, game_name)
            VALUES (:#{#e.executableName}, :#{#e.gameName})
            ON CONFLICT (executable_name)
             DO UPDATE SET game_name = EXCLUDED.game_name
            """, nativeQuery = true)
    void upsert(@Param("e") GameRegistry e);
}

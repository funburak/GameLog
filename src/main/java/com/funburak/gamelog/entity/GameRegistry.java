package com.funburak.gamelog.entity;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "game_registry",
uniqueConstraints = {
           @UniqueConstraint(columnNames = {"executable_name", "os"})
       })
public class GameRegistry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "executable_name", nullable = false)
    private String executableName;

    @Column(nullable = false)
    private String gameName;

    @Builder
    public GameRegistry(String executableName, String gameName, String os) {
        this.executableName = executableName;
        this.gameName = gameName;
    }
}

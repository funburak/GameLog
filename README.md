# GameLog

A self-contained Windows background service that automatically tracks your gaming activity and serves a local web dashboard — no external database server required.

## What it does

GameLog runs silently in the background, scanning running processes every 10 seconds to detect games. It logs how many times you launch each game and how long you play. Open `http://localhost:8080` to browse your stats by month with charts and rankings.

## Tech Stack

- **Java 17–25** / **Spring Boot 4.0.6**
- **SQLite** — single-file database, zero configuration, easy to share
- **Spring Data JPA / Hibernate 7** + `hibernate-community-dialects`
- **Thymeleaf** — server-side rendered web UI
- **Chart.js** — bar charts in the browser
- **Maven** — build tool

## Features

### Monthly Stats Dashboard
Browse your playtime by month. Each month shows:
- Total time played, total launches, number of games, most-played game
- Horizontal bar chart of top 10 games
- Full ranked table with gold/silver/bronze medals and inline time-share bars

### Auto Game Discovery
When an unknown executable is detected in a known game store directory (Steam, Epic Games, GOG, EA, Ubisoft, Battle.net, Riot, etc.), it's queued in a **Pending** list. Open `http://localhost:8080/pending` to:
- **Add as Game** — name it and start tracking it immediately
- **Ignore** — never flag it again

Processes outside game store directories (browsers, system processes, IDEs, etc.) are silently ignored.

## How it works

1. Every 10 seconds, `ProcessScanner` runs `tasklist.exe` and cross-references results against the game registry (held in memory).
2. When a new game process appears, it increments `launch_count` and records a start timestamp.
3. When a game stops, elapsed time is added to `time_played_seconds`.
4. For unrecognized executables, a one-time PowerShell path lookup checks whether it came from a game store directory. If so, it's added to the pending queue.
5. On graceful shutdown, any in-flight playtime is flushed to the database.

## Running

```bash
mvn clean package
java -jar target/GameLog-0.0.1-SNAPSHOT.jar
```

SQLite creates `gamelog.db` in the working directory on first run — no setup needed. Open `http://localhost:8080` in your browser.

## Configuration

`src/main/resources/application.properties`:
```properties
spring.datasource.url=jdbc:sqlite:gamelog.db
spring.jpa.hibernate.ddl-auto=update
server.port=8080
```

Change `server.port` if 8080 is already in use.

## Database Schema

### `game_registry`
Maps executable names to human-readable game names.

| Column          | Type    | Notes                     |
|-----------------|---------|---------------------------|
| id              | INTEGER | PK, auto-increment        |
| executable_name | TEXT    | e.g. `BF6.exe`            |
| game_name       | TEXT    | e.g. `Battlefield 6`      |

### `gameplay_stat`
Monthly aggregated playtime per game.

| Column              | Type    | Notes             |
|---------------------|---------|-------------------|
| id                  | INTEGER | PK, auto-increment|
| game_name           | TEXT    |                   |
| year_month          | TEXT    | Format: `yyyy-MM` |
| launch_count        | INTEGER |                   |
| time_played_seconds | INTEGER |                   |

### `pending_process`
Unrecognized executables from game store directories awaiting review.

| Column          | Type    | Notes                  |
|-----------------|---------|------------------------|
| id              | INTEGER | PK, auto-increment     |
| executable_name | TEXT    | Unique                 |
| executable_path | TEXT    | Full path on disk      |
| first_seen_at   | TEXT    | ISO-8601 timestamp     |
| status          | TEXT    | `PENDING` or `IGNORED` |

## Project Structure

```
src/main/java/com/funburak/gamelog/
├── GameLogApplication.java
├── controller/
│   ├── PageController.java       # Thymeleaf pages (/stats, /pending)
│   ├── StatsController.java      # REST: /api/stats/*
│   └── PendingController.java    # REST: /api/pending/*
├── entity/
│   ├── GameRegistry.java
│   ├── GameplayStat.java
│   └── PendingProcess.java
├── repository/
│   ├── GameRegistryRepository.java
│   ├── GameplayStatRepository.java
│   └── PendingProcessRepository.java
└── scanner/
    └── ProcessScanner.java       # 10s scan loop + path resolution

src/main/resources/
├── application.properties
├── static/css/style.css          # Red/black gaming theme
└── templates/
    ├── fragments/
    │   ├── head.html
    │   └── nav.html
    ├── stats.html                 # Monthly stats page
    └── pending.html               # Pending processes page
```

## Sharing

Since GameLog uses SQLite, the entire database is a single file (`gamelog.db`). To share your stats or move the app to another machine, just copy the JAR and `gamelog.db` together.

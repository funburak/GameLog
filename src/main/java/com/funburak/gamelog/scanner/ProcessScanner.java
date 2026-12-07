package com.funburak.gamelog.scanner;

import com.funburak.gamelog.repository.GameRegistryRepository;
import com.funburak.gamelog.repository.GameplayStatRepository;
import com.funburak.gamelog.repository.PendingProcessRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.Duration;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
@Slf4j
public class ProcessScanner {

    private final GameRegistryRepository registryRepository;
    private final GameplayStatRepository gameplayStatRepository;
    private final PendingProcessRepository pendingProcessRepository;

    private final Set<String> previousRunningGames = ConcurrentHashMap.newKeySet();
    private final Map<String, Instant> startedAtByGame = new ConcurrentHashMap<>();

    // exe name → game name; kept in sync so the scan loop avoids DB hits per process
    private final Map<String, String> gameRegistryCache = new ConcurrentHashMap<>();
    // exe names we already know are not games (system processes, pending, or ignored)
    private final Set<String> knownNonGameExes = ConcurrentHashMap.newKeySet();

    @PostConstruct
    public void init() {
        registryRepository.findAll().forEach(r ->
                gameRegistryCache.put(r.getExecutableName(), r.getGameName()));

        pendingProcessRepository.findAll().forEach(p ->
                knownNonGameExes.add(p.getExecutableName()));
    }

    /** Called by PendingController after a pending process is approved as a game. */
    public void onGameRegistered(String executableName, String gameName) {
        gameRegistryCache.put(executableName, gameName);
        knownNonGameExes.remove(executableName);
    }

    @Scheduled(fixedDelay = 10000)
    public void scan() {
        try {
            Set<String> currentRunningGames = new HashSet<>();
            Instant now = Instant.now();

            for (String exeName : listRunningExeNames()) {
                String gameName = gameRegistryCache.get(exeName);
                if (gameName != null) {
                    currentRunningGames.add(gameName);
                    continue;
                }
                if (!knownNonGameExes.contains(exeName)) {
                    handleUnknownExe(exeName);
                }
            }

            String ym = YearMonth.now().toString();

            Set<String> newStarts = new HashSet<>(currentRunningGames);
            newStarts.removeAll(previousRunningGames);
            for (String gameName : newStarts) {
                gameplayStatRepository.incrementLaunch(gameName, ym);
                startedAtByGame.put(gameName, now);
            }

            Set<String> stopped = new HashSet<>(previousRunningGames);
            stopped.removeAll(currentRunningGames);
            for (String gameName : stopped) {
                Instant started = startedAtByGame.remove(gameName);
                if (started == null) continue;
                long seconds = Duration.between(started, now).getSeconds();
                if (seconds > 0) {
                    String startedYm = YearMonth.from(started.atZone(ZoneId.systemDefault())).toString();
                    gameplayStatRepository.addPlayedSeconds(gameName, startedYm, seconds);
                }
            }

            previousRunningGames.clear();
            previousRunningGames.addAll(currentRunningGames);

        } catch (IOException e) {
            log.error("Process scan failed: {}", e.getMessage());
        }
    }

    @PreDestroy
    public void flushOnShutdown() {
        Instant now = Instant.now();
        for (String gameName : new HashSet<>(previousRunningGames)) {
            Instant started = startedAtByGame.remove(gameName);
            if (started == null) continue;
            long seconds = Duration.between(started, now).getSeconds();
            if (seconds > 0) {
                String startedYm = YearMonth.from(started.atZone(ZoneId.systemDefault())).toString();
                gameplayStatRepository.addPlayedSeconds(gameName, startedYm, seconds);
            }
        }
    }

    private Set<String> listRunningExeNames() throws IOException {
        boolean isWindows = System.getProperty("os.name").toLowerCase().contains("win");
        ProcessBuilder pb = isWindows
                ? new ProcessBuilder("tasklist.exe", "/fo", "csv", "/nh")
                : new ProcessBuilder("ps", "-e", "-o", "comm=");

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(pb.start().getInputStream()))) {
            return reader.lines()
                    .map(line -> line.split(",")[0].replace("\"", "").trim())
                    .filter(name -> !name.isBlank())
                    .collect(Collectors.toSet());
        }
    }

    private void handleUnknownExe(String exeName) {
        // Add immediately so concurrent scans don't double-process this exe
        knownNonGameExes.add(exeName);

        String path = resolveExePath(exeName);

        if (!isGameStorePath(path)) {
            return; // not from a known game store directory — ignore silently
        }

        pendingProcessRepository.insertIfAbsent(exeName, path, Instant.now());
        log.info("Unrecognized process queued for review: {} ({})", exeName, path);
    }

    private String resolveExePath(String exeName) {
        String baseName = exeName.endsWith(".exe")
                ? exeName.substring(0, exeName.length() - 4)
                : exeName;
        // Guard against names that could break the PowerShell command
        if (!baseName.matches("[\\w\\-. ]+")) return "";

        try {
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell", "-NoProfile", "-NonInteractive", "-Command",
                    "(Get-Process -Name '" + baseName + "' -ErrorAction SilentlyContinue" +
                    " | Select-Object -First 1 -ExpandProperty Path)"
            );
            Process proc = pb.start();
            String path = new BufferedReader(new InputStreamReader(proc.getInputStream()))
                    .lines().collect(Collectors.joining()).trim();
            proc.waitFor();
            return path;
        } catch (Exception e) {
            log.debug("Could not resolve path for {}: {}", exeName, e.getMessage());
            return "";
        }
    }

    private static final List<String> GAME_STORE_PATHS = List.of(
            "\\steamapps\\",
            "\\epic games\\",
            "\\gog galaxy\\games\\",
            "\\ea games\\",
            "\\ea desktop\\",
            "\\origin games\\",
            "\\ubisoft\\ubisoft game launcher\\games\\",
            "\\battle.net\\",
            "\\blizzard entertainment\\",
            "\\riot games\\",
            "\\xbox games\\",
            "\\bethesda.net launcher\\games\\"
    );

    private boolean isGameStorePath(String path) {
        if (path == null || path.isBlank()) return false;
        String lower = path.toLowerCase(Locale.ROOT);
        return GAME_STORE_PATHS.stream().anyMatch(lower::contains);
    }
}

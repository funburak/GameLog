package com.funburak.gamelog.controller;

import com.funburak.gamelog.repository.GameplayStatRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stats")
@RequiredArgsConstructor
public class StatsController {

    private final GameplayStatRepository statRepository;

    @GetMapping("/months")
    public List<String> months() {
        return statRepository.findAllYearMonths();
    }

    @GetMapping("/{yearMonth}")
    public List<StatRow> monthly(@PathVariable String yearMonth) {
        return statRepository.findMonthlyReport(yearMonth).stream()
                .map(r -> new StatRow(r.getGameName(), r.getLaunchCount(), r.getTimePlayedSeconds()))
                .toList();
    }

    public record StatRow(String gameName, long launchCount, long timePlayedSeconds) {}
}

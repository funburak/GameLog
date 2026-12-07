package com.funburak.gamelog.controller;

import com.funburak.gamelog.repository.GameplayStatRepository;
import com.funburak.gamelog.repository.PendingProcessRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.YearMonth;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.*;

@Controller
@RequiredArgsConstructor
public class PageController {

    private final GameplayStatRepository statRepository;
    private final PendingProcessRepository pendingRepository;

    @ModelAttribute("pendingCount")
    public long pendingCount() {
        return pendingRepository.countByStatus("PENDING");
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/stats";
    }

    @GetMapping("/stats")
    public String stats(@RequestParam(required = false) String month, Model model) {
        List<String> months = statRepository.findAllYearMonths();
        String selectedMonth = months.contains(month) ? month : (months.isEmpty() ? null : months.get(0));

        List<StatRow> stats = List.of();
        if (selectedMonth != null) {
            var rows = statRepository.findMonthlyReport(selectedMonth);
            long maxSeconds = rows.isEmpty() ? 1 : rows.get(0).getTimePlayedSeconds();
            stats = rows.stream()
                    .map(r -> new StatRow(
                            r.getGameName(),
                            r.getLaunchCount(),
                            r.getTimePlayedSeconds(),
                            formatDuration(r.getTimePlayedSeconds()),
                            maxSeconds == 0 ? 0 : (int) (r.getTimePlayedSeconds() * 100 / maxSeconds)
                    ))
                    .toList();
        }

        long totalSeconds = stats.stream().mapToLong(StatRow::timePlayedSeconds).sum();
        long totalLaunches = stats.stream().mapToLong(StatRow::launchCount).sum();

        // Chart data for top 10 — passed as List<Map> so Thymeleaf serializes it natively in JS inline
        int chartItems = Math.min(10, stats.size());
        List<Map<String, Object>> chartData = new ArrayList<>();
        for (StatRow s : stats.subList(0, chartItems)) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("name", s.gameName());
            entry.put("hours", Math.round(s.timePlayedSeconds() * 100.0 / 3600) / 100.0);
            chartData.add(entry);
        }

        model.addAttribute("months", months);
        model.addAttribute("selectedMonth", selectedMonth);
        model.addAttribute("displayMonth", formatMonthDisplay(selectedMonth));
        model.addAttribute("stats", stats);
        model.addAttribute("totalTime", formatDuration(totalSeconds));
        model.addAttribute("totalLaunches", totalLaunches);
        model.addAttribute("topGame", stats.isEmpty() ? "—" : stats.get(0).gameName());
        model.addAttribute("gameCount", stats.size());
        model.addAttribute("chartData", chartData);
        model.addAttribute("chartHeight", Math.max(220, chartItems * 44 + 60));

        return "stats";
    }

    @GetMapping("/pending")
    public String pending(Model model) {
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("MMM d, yyyy").withZone(ZoneId.systemDefault());
        List<PendingRow> processes = pendingRepository.findByStatus("PENDING").stream()
                .map(p -> new PendingRow(
                        p.getId(),
                        p.getExecutableName(),
                        p.getExecutablePath() != null ? p.getExecutablePath() : "",
                        fmt.format(p.getFirstSeenAt())
                ))
                .toList();
        model.addAttribute("processes", processes);
        return "pending";
    }

    private static String formatDuration(long seconds) {
        long h = seconds / 3600;
        long m = (seconds % 3600) / 60;
        if (h == 0) return m + "m";
        if (m == 0) return h + "h";
        return h + "h " + m + "m";
    }

    private static String formatMonthDisplay(String yearMonth) {
        if (yearMonth == null) return "";
        YearMonth ym = YearMonth.parse(yearMonth);
        return ym.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + ym.getYear();
    }

    public record StatRow(String gameName, long launchCount, long timePlayedSeconds,
                          String formattedTime, int sharePercent) {}

    public record PendingRow(Long id, String executableName, String executablePath, String firstSeenAt) {}
}

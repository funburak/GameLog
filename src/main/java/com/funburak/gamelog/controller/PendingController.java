package com.funburak.gamelog.controller;

import com.funburak.gamelog.entity.GameRegistry;
import com.funburak.gamelog.entity.PendingProcess;
import com.funburak.gamelog.repository.GameRegistryRepository;
import com.funburak.gamelog.repository.PendingProcessRepository;
import com.funburak.gamelog.scanner.ProcessScanner;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/pending")
@RequiredArgsConstructor
public class PendingController {

    private final PendingProcessRepository pendingRepository;
    private final GameRegistryRepository registryRepository;
    private final ProcessScanner processScanner;

    @GetMapping
    public List<PendingProcess> pending() {
        return pendingRepository.findByStatus("PENDING");
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Void> approve(@PathVariable Long id, @RequestParam String gameName) {
        Optional<PendingProcess> opt = pendingRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        PendingProcess pending = opt.get();
        GameRegistry registry = GameRegistry.builder()
                .executableName(pending.getExecutableName())
                .gameName(gameName.trim())
                .build();
        registryRepository.save(registry);
        pendingRepository.deleteById(id);
        processScanner.onGameRegistered(pending.getExecutableName(), gameName.trim());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/ignore")
    public ResponseEntity<Void> ignore(@PathVariable Long id) {
        Optional<PendingProcess> opt = pendingRepository.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();

        PendingProcess pending = opt.get();
        pending.setStatus("IGNORED");
        pendingRepository.save(pending);
        return ResponseEntity.ok().build();
    }
}

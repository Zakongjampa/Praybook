package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


import jakarta.validation.Valid;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})

@RestController
public class PrayerController {
    private final PrayerService ps;

    public PrayerController(PrayerService ps) {
        this.ps = ps;
    }

    // Create
    @PostMapping("/prayer")
    public ResponseEntity<PrayerDTO> createPrayer(@Valid @RequestBody PrayerDTO dto) {
        PrayerDTO created = ps.createPrayer(dto);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.getNumber())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    // Read: Get by ID
    @GetMapping("/prayer/{id}")
    public ResponseEntity<PrayerDTO> getPrayerById(@PathVariable Long id) {
        return ResponseEntity.ok(ps.getPrayerById(id));
    }

    // Read: Get a page, ordered by like count
    @GetMapping({"/prayer", "/prayerList"})
    public Page<PrayerDTO> getPrayers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be non-negative and size must be between 1 and 100");
        }
        Pageable pageable = PageRequest.of(page, size);
        return ps.getPrayers(pageable);
    }

    // Get : Prayer names only
    @GetMapping("/prayer/names")
    public ResponseEntity<List<PrayerSummaryDTO>> getPrayerNames() {
        return ResponseEntity.ok(ps.getAllPrayerSummaries());
    }

    // Search : Prayer names
    @GetMapping("/prayer/search")
    public ResponseEntity<List<PrayerSummaryDTO>> searchPrayers(@RequestParam String query) {
        return ResponseEntity.ok(ps.searchPrayerSummaries(query));
    }

    // Update
    @PutMapping("/prayer/{id}")
    public ResponseEntity<PrayerDTO> updatePrayer(@PathVariable Long id, @Valid @RequestBody PrayerDTO dto) {
        return ResponseEntity.ok(ps.updatePrayer(id, dto));
    }

    // Delete
    @DeleteMapping("/prayer/{id}")
    public ResponseEntity<Void> deletePrayer(@PathVariable Long id) {
        ps.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}

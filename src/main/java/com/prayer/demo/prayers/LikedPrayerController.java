package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RequestMapping("/liked")
@RestController
public class LikedPrayerController {
    private final LikedPrayerService service;

    public LikedPrayerController(LikedPrayerService service) {
        this.service = service;
    }

    @PostMapping("/{userId}/{prayerId}")
    public ResponseEntity<Void> likePrayer(@PathVariable Long userId, @PathVariable Long prayerId) {
        boolean created = service.likePrayer(userId, prayerId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }

    @PutMapping("/{userId}/{prayerId}")
    public ResponseEntity<Void> putLikePrayer(@PathVariable Long userId, @PathVariable Long prayerId) {
        service.likePrayer(userId, prayerId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}/{prayerId}")
    public ResponseEntity<Void> unlikePrayer(@PathVariable Long userId, @PathVariable Long prayerId) {
        service.unlikePrayer(userId, prayerId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<Long>> getLikedByUser(@PathVariable Long userId) {
        List<Long> likedIds = service.likedByUser(userId);
        return ResponseEntity.ok(likedIds);
    }

    @GetMapping("/{userId}/prayers")
    public ResponseEntity<List<PrayerSummaryDTO>> getLikedPrayersByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(service.likedPrayerSummariesByUser(userId));
    }

    @GetMapping("/top-liked")
    public List<PrayerPopularityDTO> getTopLiked() {
        return service.getTop10MostLikedPrayers();
    }

}

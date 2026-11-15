package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RequestMapping("/api/v1/users/me/likes")
@RestController
@Tag(name = "Likes", description = "Manage prayer likes for the currently authenticated account.")
@SecurityRequirement(name = "bearerAuth")
public class CurrentUserLikedPrayerController {
    private final LikedPrayerService service;

    public CurrentUserLikedPrayerController(LikedPrayerService service) {
        this.service = service;
    }

    @PostMapping("/{prayerId}")
    @Operation(summary = "Like a prayer", description =
            "Input: prayerId in the path; no body. Output: 201 for a new like, 200 if already liked.")
    public ResponseEntity<Void> likePrayer(
            @PathVariable Long prayerId,
            Authentication authentication) {
        boolean created = service.likePrayer(authentication.getName(), prayerId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }

    @PutMapping("/{prayerId}")
    @Operation(summary = "Ensure a prayer is liked", description =
            "Input: prayerId in the path; no body. Output: 204 No Content; safe to repeat.")
    public ResponseEntity<Void> putLikePrayer(
            @PathVariable Long prayerId,
            Authentication authentication) {
        service.likePrayer(authentication.getName(), prayerId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{prayerId}")
    @Operation(summary = "Remove a prayer like", description =
            "Input: prayerId in the path; no body. Output: 204 No Content.")
    public ResponseEntity<Void> unlikePrayer(
            @PathVariable Long prayerId,
            Authentication authentication) {
        service.unlikePrayer(authentication.getName(), prayerId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @Operation(summary = "List my liked prayer IDs", description =
            "Input: no body. Output example: [12,18].")
    public ResponseEntity<List<Long>> getLikedByCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(service.likedByUser(authentication.getName()));
    }

    @GetMapping("/prayers")
    @Operation(summary = "List my liked prayers", description =
            "Input: no body. Output example: [{\"number\":12,\"name\":\"Morning prayer\"}].")
    public ResponseEntity<List<PrayerSummaryDTO>> getLikedPrayersByCurrentUser(Authentication authentication) {
        return ResponseEntity.ok(service.likedPrayerSummariesByUser(authentication.getName()));
    }
}

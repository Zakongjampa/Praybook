package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@CrossOrigin(origins = {"http://localhost:5175", "https://prayer-frontend-eight.vercel.app"})
@RequestMapping("/api/v1/liked")
@RestController
@Tag(name = "Popular prayers", description = "Public prayer popularity summaries.")
public class LikedPrayerController {
    private final LikedPrayerService service;

    public LikedPrayerController(LikedPrayerService service) {
        this.service = service;
    }

    @GetMapping("/top-liked")
    @Operation(summary = "Get top-liked prayers", description =
            "Input: none. Output example: [{\"number\":12,\"name\":\"Morning prayer\",\"content\":\"...\",\"likeCount\":8}].")
    public List<PrayerPopularityDTO> getTopLiked() {
        return service.getTop10MostLikedPrayers();
    }

}

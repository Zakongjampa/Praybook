package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.prayer.demo.user.UserRepo;
import com.prayer.demo.user.User;

@Service
public class LikedPrayerService {
    private final LikedPrayerRepo likedRepo;
    private final PrayerRepo prayerRepo;
    private final UserRepo userRepo;

    public LikedPrayerService(
            LikedPrayerRepo likeRepo,
            PrayerRepo prayerRepo,
            UserRepo userRepo) {
        this.likedRepo = likeRepo;
        this.prayerRepo = prayerRepo;
        this.userRepo = userRepo;
    }

    // liked
    @Transactional
    public boolean likePrayer(String username, Long prayerId) {
        User user = getUserOrThrow(username);
        Prayer prayer = getPrayerOrThrow(prayerId);

        if (likedRepo.existsByUserAndPrayer(user, prayer)) {
            return false;
        }

        LikedPrayer likePrayer = new LikedPrayer();
        likePrayer.setPrayer(prayer);
        likePrayer.setUser(user);

        likedRepo.save(likePrayer);
        return true;
    }

    // unliked
    @Transactional
    public void unlikePrayer(String username, Long prayerId) {
        User user = getUserOrThrow(username);
        Prayer prayer = getPrayerOrThrow(prayerId);

        likedRepo.deleteByUserAndPrayer(user, prayer);
    }

    // getAllLiked prayer IDs
    public List<Long> likedByUser(String username) {
        User user = getUserOrThrow(username);
        return likedRepo.findPrayerIdsByUserId(user.getId());
    }

    public List<PrayerSummaryDTO> likedPrayerSummariesByUser(String username) {
        User user = getUserOrThrow(username);
        return likedRepo.findPrayerSummariesByUserId(user.getId());
    }

    private User getUserOrThrow(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Prayer getPrayerOrThrow(Long prayerId) {
        return prayerRepo.findById(prayerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer not found"));
    }

    public List<PrayerPopularityDTO> getTop10MostLikedPrayers() {
        return likedRepo.findMostLikedPrayers(PageRequest.of(0, 10));
    }

}

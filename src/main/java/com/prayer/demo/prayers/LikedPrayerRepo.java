package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import com.prayer.demo.user.User;

public interface LikedPrayerRepo extends JpaRepository<LikedPrayer, Long> {
    boolean existsByUserAndPrayer(User user, Prayer prayer);

    void deleteByUserAndPrayer(User user, Prayer prayer);

    @Query("select l.prayer.number from LikedPrayer l where l.user.id = :userId")
    List<Long> findPrayerIdsByUserId(@Param("userId") Long userId);

    @Query("""
            select new com.prayer.demo.prayers.PrayerSummaryDTO(p.number, p.name)
            from LikedPrayer l join l.prayer p
            where l.user.id = :userId
            order by l.likedAt desc
            """)
    List<PrayerSummaryDTO> findPrayerSummariesByUserId(@Param("userId") Long userId);

    @Query("""
            select new com.prayer.demo.prayers.PrayerPopularityDTO(
                p.number, p.name, p.content, count(l))
            from Prayer p left join p.likedByUsers l
            group by p
            order by count(l) desc, p.name asc
            """)
    List<PrayerPopularityDTO> findMostLikedPrayers(Pageable pageable);
}

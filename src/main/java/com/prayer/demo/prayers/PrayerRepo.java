package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

public interface PrayerRepo extends JpaRepository<Prayer, Long> {
    @Query("select new com.prayer.demo.prayers.PrayerSummaryDTO(p.number, p.name) from Prayer p order by p.name asc")
    List<PrayerSummaryDTO> findAllPrayerSummaries();

    @Query("""
            select new com.prayer.demo.prayers.PrayerSummaryDTO(p.number, p.name)
            from Prayer p
            where lower(p.name) like lower(concat('%', :query, '%'))
            order by p.name asc
            """)
    List<PrayerSummaryDTO> searchPrayerSummaries(@Param("query") String query);

    @Query(value = """
            select p
            from Prayer p left join p.likedByUsers l
            group by p
            order by count(l) desc, p.name asc
            """,
            countQuery = "select count(p) from Prayer p")
    Page<Prayer> findAllOrderByLikeCount(Pageable pageable);
}

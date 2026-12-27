package com.prayer.demo.prayers;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrayerService {
    PrayerRepo repo;

    public PrayerService(PrayerRepo repo) {
        this.repo = repo;
    }

    // Create
    public PrayerDTO createPrayer(PrayerDTO dto) {
        Prayer prayer = PrayerMapper.toEntity(dto);
        Prayer saved = repo.save(prayer);
        return PrayerMapper.toDTO(saved);
    }

    public List<PrayerSummaryDTO> getAllPrayerSummaries() {
        return repo.findAllPrayerSummaries();
    }

    public List<PrayerSummaryDTO> searchPrayerSummaries(String query) {
        return repo.searchPrayerSummaries(query.trim());
    }

    public Page<PrayerDTO> getPrayers(Pageable pageable) {
        return repo.findAllOrderByLikeCount(pageable).map(PrayerMapper::toDTO);
    }

    // Get Prayer by id
    public PrayerDTO getPrayerById(Long id) {
        return repo.findById(id)
                .map(PrayerMapper::toDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer not found"));
    }

    public PrayerDTO updatePrayer(Long id, PrayerDTO dto) {
        return repo.findById(id)
                .map(pr -> {
                    pr.setName(dto.getName());
                    pr.setContent(dto.getContent());
                    pr.setSourceBook(dto.getSourceBook());
                    Prayer updated = repo.save(pr);
                    return PrayerMapper.toDTO(updated);
                })
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer not found"));
    }

    @Transactional
    public void deleteById(Long id) {
        if (!repo.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Prayer not found");
        }
        repo.deleteById(id);
    }
}

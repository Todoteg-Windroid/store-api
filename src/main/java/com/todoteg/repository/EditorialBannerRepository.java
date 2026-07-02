package com.todoteg.repository;

import com.todoteg.model.EditorialBanner;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EditorialBannerRepository extends JpaRepository<EditorialBanner, Long> {
    List<EditorialBanner> findAllByActiveTrueOrderByPositionAsc();
    List<EditorialBanner> findAllByOrderByPositionAsc();
}

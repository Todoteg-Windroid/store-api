package com.todoteg.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.todoteg.model.DetailOrder;

public interface DetailOrderRepository extends JpaRepository<DetailOrder, Long> {
    List<DetailOrder> findByOrderId(Long orderId);

    boolean existsByVariantId(Long variantId);

    @Query("SELECT COUNT(d) > 0 FROM DetailOrder d WHERE d.variant.id IN :variantIds")
    boolean existsByVariantIdIn(@Param("variantIds") java.util.Set<Long> variantIds);
}

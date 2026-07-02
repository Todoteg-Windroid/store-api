package com.todoteg.service;

import com.todoteg.dto.BannerCreateRequest;
import com.todoteg.dto.BannerUpdateRequest;
import com.todoteg.dto.EditorialBannerDTO;
import com.todoteg.exception.ResourceNotFoundException;
import com.todoteg.model.EditorialBanner;
import com.todoteg.model.Product;
import com.todoteg.repository.EditorialBannerRepository;
import com.todoteg.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EditorialBannerService {

    private final EditorialBannerRepository bannerRepository;
    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<EditorialBannerDTO> getActiveBanners() {
        return bannerRepository.findAllByActiveTrueOrderByPositionAsc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<EditorialBannerDTO> getAllBanners() {
        return bannerRepository.findAllByOrderByPositionAsc().stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public EditorialBannerDTO createBanner(BannerCreateRequest request) {
        EditorialBanner banner = new EditorialBanner();
        banner.setImageUrl(request.getImageUrl());
        banner.setTitle(request.getTitle());
        banner.setSubtitle(request.getSubtitle());
        banner.setLinkUrl(request.getLinkUrl());
        banner.setPosition(request.getPosition() != null ? request.getPosition() : 0);
        banner.setActive(request.getActive() != null ? request.getActive() : true);

        if (request.getProductId() != null) {
            Product product = productRepository.findById(request.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado con ID: " + request.getProductId()));
            banner.setProduct(product);
        }

        banner = bannerRepository.save(banner);
        return toDTO(banner);
    }

    @Transactional
    public EditorialBannerDTO updateBanner(Long id, BannerUpdateRequest request) {
        EditorialBanner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner no encontrado con ID: " + id));

        if (request.getImageUrl() != null) banner.setImageUrl(request.getImageUrl());
        if (request.getTitle() != null) banner.setTitle(request.getTitle());
        if (request.getSubtitle() != null) banner.setSubtitle(request.getSubtitle());
        if (request.getLinkUrl() != null) banner.setLinkUrl(request.getLinkUrl());
        if (request.getPosition() != null) banner.setPosition(request.getPosition());
        if (request.getActive() != null) banner.setActive(request.getActive());

        if (request.getProductId() != null) {
            Product product = productRepository.findById(request.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no encontrado con ID: " + request.getProductId()));
            banner.setProduct(product);
        }

        banner = bannerRepository.save(banner);
        return toDTO(banner);
    }

    @Transactional(readOnly = true)
    public EditorialBannerDTO getBannerById(Long id) {
        EditorialBanner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner no encontrado con ID: " + id));
        return toDTO(banner);
    }

    @Transactional
    public void deleteBanner(Long id) {
        EditorialBanner banner = bannerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Banner no encontrado con ID: " + id));
        bannerRepository.delete(banner);
    }

    private EditorialBannerDTO toDTO(EditorialBanner b) {
        Product p = b.getProduct();
        return new EditorialBannerDTO(
                b.getId(),
                b.getImageUrl(),
                b.getTitle(),
                b.getSubtitle(),
                b.getLinkUrl(),
                b.getPosition(),
                b.getActive(),
                p != null ? p.getId() : null,
                p != null ? p.getTitle() : null,
                p != null ? p.getSlug() : null,
                b.getCreatedAt() != null ? b.getCreatedAt().toString() : null
        );
    }
}

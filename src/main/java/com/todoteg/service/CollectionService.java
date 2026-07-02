package com.todoteg.service;

import com.todoteg.dto.CollectionCreateRequest;
import com.todoteg.dto.CollectionDTO;
import com.todoteg.dto.CollectionFilters;
import com.todoteg.dto.CollectionUpdateRequest;
import com.todoteg.model.Collection;
import com.todoteg.repository.CollectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CollectionService {

    private final CollectionRepository collectionRepository;

    @Transactional(readOnly = true)
    public List<CollectionDTO> getActiveCollections() {
        return collectionRepository.findAllByActiveTrueOrderByPositionAsc()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CollectionDTO> getAllCollections() {
        return collectionRepository.findAllByOrderByPositionAsc()
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public CollectionDTO getCollectionBySlug(String slug) {
        return collectionRepository.findBySlugAndActiveTrue(slug)
                .map(this::toDTO)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Collection not found with slug: " + slug));
    }

    @Transactional(readOnly = true)
    public CollectionDTO getCollectionById(Long id) {
        Collection collection = collectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Collection not found with ID: " + id));
        return toDTO(collection);
    }

    @Transactional
    public CollectionDTO createCollection(CollectionCreateRequest request) {
        collectionRepository.findBySlug(request.getSlug()).ifPresent(existing -> {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Slug already in use: " + request.getSlug());
        });

        Collection collection = new Collection();
        collection.setSlug(request.getSlug());
        collection.setTitle(request.getTitle());
        collection.setDescription(request.getDescription());
        collection.setHeroImageUrl(request.getHeroImageUrl());
        collection.setActive(request.getActive() != null ? request.getActive() : true);
        collection.setPosition(request.getPosition() != null ? request.getPosition() : 0);
        collection.setFilters(request.getFilters() != null ? request.getFilters() : new CollectionFilters());

        collection = collectionRepository.save(collection);
        return toDTO(collection);
    }

    @Transactional
    public CollectionDTO updateCollection(Long id, CollectionUpdateRequest request) {
        Collection collection = collectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Collection not found with ID: " + id));

        // Check slug uniqueness only if slug is being changed
        if (request.getSlug() != null && !request.getSlug().equals(collection.getSlug())) {
            collectionRepository.findBySlug(request.getSlug()).ifPresent(existing -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Slug already in use: " + request.getSlug());
            });
            collection.setSlug(request.getSlug());
        }

        if (request.getTitle() != null) collection.setTitle(request.getTitle());
        if (request.getDescription() != null) collection.setDescription(request.getDescription());
        if (request.getHeroImageUrl() != null) collection.setHeroImageUrl(request.getHeroImageUrl());
        if (request.getActive() != null) collection.setActive(request.getActive());
        if (request.getPosition() != null) collection.setPosition(request.getPosition());
        if (request.getFilters() != null) collection.setFilters(request.getFilters());

        collection = collectionRepository.save(collection);
        return toDTO(collection);
    }

    @Transactional
    public void deleteCollection(Long id) {
        Collection collection = collectionRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Collection not found with ID: " + id));
        collectionRepository.delete(collection);
    }

    private CollectionDTO toDTO(Collection c) {
        return new CollectionDTO(
                c.getId(),
                c.getSlug(),
                c.getTitle(),
                c.getDescription(),
                c.getHeroImageUrl(),
                c.getActive(),
                c.getPosition(),
                c.getCreatedAt() != null ? c.getCreatedAt().toString() : null,
                c.getFilters() != null ? c.getFilters() : new CollectionFilters()
        );
    }
}

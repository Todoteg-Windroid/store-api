package com.todoteg.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.todoteg.dto.ProductDetailDTO;
import com.todoteg.dto.ProductListDTO;
import com.todoteg.dto.TagDTO;
import com.todoteg.model.Color;
import com.todoteg.model.Images;
import com.todoteg.model.Product;
import com.todoteg.model.Size;
import com.todoteg.model.Tag;
import com.todoteg.repository.ImagesRepository;
import com.todoteg.repository.ProductRepository;
import com.todoteg.repository.TagRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductService {
    
    private final ProductRepository productRepository;
    private final ImagesRepository imagesRepository;
    private final TagRepository tagRepository;
    private final CloudinaryService cloudinaryService;
    
    public Page<ProductListDTO> getPublishedProducts(String search, Pageable pageable) {
        Page<Product> products;
        
        if (search != null && !search.isEmpty()) {
            products = productRepository.searchByStatus("published",search, pageable);
        } else {
            products = productRepository.findAllPublished(pageable);
        }
        
        return products.map(this::convertToListDTO);
    }
    
    public ProductDetailDTO getProductBySlug(String slug) {
        Product product = productRepository.findBySlug(slug)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        
        return convertToDetailDTO(product);
    }
    
    public List<TagDTO> getAllTags() {
        return tagRepository.findAll().stream()
                .map(tag -> new TagDTO(tag.getId(), tag.getName(), tag.getImageURL()))
                .collect(Collectors.toList());
    }
    
    private ProductListDTO convertToListDTO(Product product) {
        List<Images> images = imagesRepository.findByProductId(product.getId());
        String imageUrl = images.isEmpty() ? "" : 
                cloudinaryService.getImageUrl(images.get(0).getImage());
        
        List<String> sizes = product.getSizes().stream()
                .map(Size::toString)
                .collect(Collectors.toList());
        
        List<String> colors = product.getColors().stream()
                .map(Color::toString)
                .collect(Collectors.toList());
        
        ProductListDTO dto = new ProductListDTO();
        dto.setId(product.getId());
        dto.setImage(imageUrl);
        dto.setTitle(product.getTitle());
        dto.setSlug(product.getSlug());
        dto.setSizes(sizes);
        dto.setColors(colors);
        dto.setPrice(product.getPrice().toString());
        dto.setStock(product.getStock());
        
        return dto;
    }
    
    private ProductDetailDTO convertToDetailDTO(Product product) {
        List<Images> images = imagesRepository.findByProductId(product.getId());
        List<String> imageUrls = images.stream()
                .map(img -> cloudinaryService.getImageUrl(img.getImage()))
                .collect(Collectors.toList());
        
        List<String> sizes = product.getSizes().stream()
                .map(Size::toString)
                .collect(Collectors.toList());
        
        List<String> colors = product.getColors().stream()
                .map(Color::toString)
                .collect(Collectors.toList());
        
        List<String> tags = product.getTags().stream()
                .map(Tag::toString)
                .collect(Collectors.toList());
        
        ProductDetailDTO dto = new ProductDetailDTO();
        dto.setId(product.getId());
        dto.setImages(imageUrls);
        dto.setTitle(product.getTitle());
        dto.setDescription(product.getDescription());
        dto.setSizes(sizes);
        dto.setTags(tags);
        dto.setColors(colors);
        dto.setPrice(product.getPrice().toString());
        dto.setStock(product.getStock());
        
        return dto;
    }
}
package com.todoteg.service;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.todoteg.dto.ImageDTO;
import com.todoteg.dto.TagDTO;
import com.todoteg.dto.admin.ColorCreateRequest;
import com.todoteg.dto.admin.ColorDTO;
import com.todoteg.dto.admin.ColorUpdateRequest;
import com.todoteg.dto.admin.ProductAdminResponse;
import com.todoteg.dto.admin.ProductCreateRequest;
import com.todoteg.dto.admin.ProductImageUploadRequest;
import com.todoteg.dto.admin.ProductUpdateRequest;
import com.todoteg.dto.admin.SizeCreateRequest;
import com.todoteg.dto.admin.SizeDTO;
import com.todoteg.dto.admin.SizeUpdateRequest;
import com.todoteg.dto.admin.TagCreateRequest;
import com.todoteg.dto.admin.TagUpdateRequest;
import com.todoteg.model.Color;
import com.todoteg.model.Images;
import com.todoteg.model.Product;
import com.todoteg.model.Size;
import com.todoteg.model.Tag;
import com.todoteg.repository.ColorRepository;
import com.todoteg.repository.ImagesRepository;
import com.todoteg.repository.ProductRepository;
import com.todoteg.repository.SizeRepository;
import com.todoteg.repository.TagRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AdminService {
    
    private final ProductRepository productRepository;
    private final TagRepository tagRepository;
    private final SizeRepository sizeRepository;
    private final ColorRepository colorRepository;
    private final ImagesRepository imagesRepository;
    private final CloudinaryService cloudinaryService;
    
    // ==================== PRODUCT MANAGEMENT ====================
    
    @Transactional
    public ProductAdminResponse createProduct(ProductCreateRequest request) {
        Product product = new Product();
        product.setTitle(request.getTitle());
        product.setPrice(request.getPrice());
        product.setDescription(request.getDescription());
        product.setSlug(request.getSlug());
        product.setStock(request.getStock());
        product.setStatus(request.getStatus() != null ? request.getStatus() : "draft");
        product.setPublished(LocalDateTime.now());
        
        // Asignar tallas
        if (request.getSizeIds() != null && !request.getSizeIds().isEmpty()) {
            Set<Size> sizes = new HashSet<>(sizeRepository.findAllById(request.getSizeIds()));
            product.setSizes(sizes);
        }
        
        // Asignar colores
        if (request.getColorIds() != null && !request.getColorIds().isEmpty()) {
            Set<Color> colors = new HashSet<>(colorRepository.findAllById(request.getColorIds()));
            product.setColors(colors);
        }
        
        // Asignar tags
        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            Set<Tag> tags = new HashSet<>(tagRepository.findAllById(request.getTagIds()));
            product.setTags(tags);
        }
        
        product = productRepository.save(product);
        return convertToAdminResponse(product);
    }
    
    @Transactional
    public ProductAdminResponse updateProduct(Long productId, ProductUpdateRequest request) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        
        if (request.getTitle() != null) {
            product.setTitle(request.getTitle());
        }
        if (request.getPrice() != null) {
            product.setPrice(request.getPrice());
        }
        if (request.getDescription() != null) {
            product.setDescription(request.getDescription());
        }
        if (request.getSlug() != null) {
            product.setSlug(request.getSlug());
        }
        if (request.getStock() != null) {
            product.setStock(request.getStock());
        }
        if (request.getStatus() != null) {
            product.setStatus(request.getStatus());
        }
        
        // Actualizar tallas
        if (request.getSizeIds() != null) {
            Set<Size> sizes = new HashSet<>(sizeRepository.findAllById(request.getSizeIds()));
            product.setSizes(sizes);
        }
        
        // Actualizar colores
        if (request.getColorIds() != null) {
            Set<Color> colors = new HashSet<>(colorRepository.findAllById(request.getColorIds()));
            product.setColors(colors);
        }
        
        // Actualizar tags
        if (request.getTagIds() != null) {
            Set<Tag> tags = new HashSet<>(tagRepository.findAllById(request.getTagIds()));
            product.setTags(tags);
        }
        
        product = productRepository.save(product);
        return convertToAdminResponse(product);
    }
    
    public void deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        productRepository.delete(product);
    }
    
    public Page<ProductAdminResponse> getAllProducts(String search, Pageable pageable) {
    	
        return search != null
        		?  productRepository.searchByStatus(null, search, pageable).map(this::convertToAdminResponse)
        		:  productRepository.findAll(pageable).map(this::convertToAdminResponse);
    }
    
    public ProductAdminResponse getProductById(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));
        return convertToAdminResponse(product);
    }
    
    // ==================== IMAGE MANAGEMENT ====================
    
    @Transactional
    public void uploadProductImage(ProductImageUploadRequest request) throws Exception {
        Product product = productRepository.findById(request.getProductId())
                .orElseThrow(() -> new RuntimeException("Product not found"));
        
        // Subir imagen a Cloudinary
        String imageUrl = cloudinaryService.uploadBase64Image(request.getImageBase64());
        
        // Crear registro de imagen
        Images image = new Images();
        image.setProduct(product);
        image.setImage(imageUrl);
        
        imagesRepository.save(image);
    }
    
    public void deleteProductImage(Long imageId) {
        Images image = imagesRepository.findById(imageId)
                .orElseThrow(() -> new RuntimeException("Image not found"));
        imagesRepository.delete(image);
    }
    
    // ==================== TAG MANAGEMENT ====================
    
    @Transactional
    public TagDTO createTag(TagCreateRequest request) {
        Tag tag = new Tag();
        tag.setName(request.getName());
        tag.setImageURL(request.getImageURL());
        tag = tagRepository.save(tag);
        return new TagDTO(tag.getId(), tag.getName(), tag.getImageURL());
    }
    
    @Transactional
    public TagDTO updateTag(Long tagId, TagUpdateRequest request) {
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new RuntimeException("Tag not found"));
        
        if (request.getName() != null) {
            tag.setName(request.getName());
        }
        if (request.getImageURL() != null) {
            tag.setImageURL(request.getImageURL());
        }
        
        tag = tagRepository.save(tag);
        return new TagDTO(tag.getId(), tag.getName(), tag.getImageURL());
    }
    
    public void deleteTag(Long tagId) {
        Tag tag = tagRepository.findById(tagId)
                .orElseThrow(() -> new RuntimeException("Tag not found"));
        tagRepository.delete(tag);
    }
    
    public List<TagDTO> getAllTagsAdmin() {
        return tagRepository.findAll().stream()
                .map(tag -> new TagDTO(tag.getId(), tag.getName(), tag.getImageURL()))
                .collect(Collectors.toList());
    }
    
    // ==================== SIZE MANAGEMENT ====================
    
    @Transactional
    public SizeDTO createSize(SizeCreateRequest request) {
        Size size = new Size();
        size.setName(request.getName());
        size = sizeRepository.save(size);
        return new SizeDTO(size.getId(), size.getName());
    }
    
    @Transactional
    public SizeDTO updateSize(Long sizeId, SizeUpdateRequest request) {
        Size size = sizeRepository.findById(sizeId)
                .orElseThrow(() -> new RuntimeException("Size not found"));
        
        if (request.getName() != null) {
            size.setName(request.getName());
        }
        
        size = sizeRepository.save(size);
        return new SizeDTO(size.getId(), size.getName());
    }
    
    public void deleteSize(Long sizeId) {
        Size size = sizeRepository.findById(sizeId)
                .orElseThrow(() -> new RuntimeException("Size not found"));
        sizeRepository.delete(size);
    }
    
    public List<SizeDTO> getAllSizes() {
        return sizeRepository.findAll().stream()
                .map(size -> new SizeDTO(size.getId(), size.getName()))
                .collect(Collectors.toList());
    }
    
    // ==================== COLOR MANAGEMENT ====================
    
    @Transactional
    public ColorDTO createColor(ColorCreateRequest request) {
        Color color = new Color();
        color.setName(request.getName());
        color = colorRepository.save(color);
        return new ColorDTO(color.getId(), color.getName());
    }
    
    @Transactional
    public ColorDTO updateColor(Long colorId, ColorUpdateRequest request) {
        Color color = colorRepository.findById(colorId)
                .orElseThrow(() -> new RuntimeException("Color not found"));
        
        if (request.getName() != null) {
            color.setName(request.getName());
        }
        
        color = colorRepository.save(color);
        return new ColorDTO(color.getId(), color.getName());
    }
    
    public void deleteColor(Long colorId) {
        Color color = colorRepository.findById(colorId)
                .orElseThrow(() -> new RuntimeException("Color not found"));
        colorRepository.delete(color);
    }
    
    public List<ColorDTO> getAllColors() {
        return colorRepository.findAll().stream()
                .map(color -> new ColorDTO(color.getId(), color.getName()))
                .collect(Collectors.toList());
    }
    
    // ==================== HELPER METHODS ====================
    
    private ProductAdminResponse convertToAdminResponse(Product product) {
        List<Images> images = imagesRepository.findByProductId(product.getId());
        List<ImageDTO> imageUrls = images.stream()
                .map(img -> new ImageDTO(img.getId(), cloudinaryService.getImageUrl(img.getImage())))
                .collect(Collectors.toList());
        
        List<SizeDTO> sizeDTOs = product.getSizes().stream()
                .map(size -> new SizeDTO(size.getId(), size.getName()))
                .collect(Collectors.toList());
        
        List<ColorDTO> colorDTOs = product.getColors().stream()
                .map(color -> new ColorDTO(color.getId(), color.getName()))
                .collect(Collectors.toList());
        
        List<TagDTO> tagDTOs = product.getTags().stream()
                .map(tag -> new TagDTO(tag.getId(), tag.getName(), tag.getImageURL()))
                .collect(Collectors.toList());
        
        ProductAdminResponse response = new ProductAdminResponse();
        response.setId(product.getId());
        response.setTitle(product.getTitle());
        response.setPrice(product.getPrice().toString());
        response.setDescription(product.getDescription());
        response.setSlug(product.getSlug());
        response.setStock(product.getStock());
        response.setStatus(product.getStatus());
        response.setPublished(product.getPublished().toString());
        response.setSizes(sizeDTOs);
        response.setColors(colorDTOs);
        response.setTags(tagDTOs);
        response.setImages(imageUrls);
        
        return response;
    }
}
package com.todoteg.controller;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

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
import com.todoteg.service.AdminService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    
    private final AdminService adminService;
    
    // ==================== PRODUCT ENDPOINTS ====================
    
    /**
     * POST /admin/products - Crear nuevo producto
     * Requiere rol ADMIN
     */
    @PostMapping("/products")
    public ResponseEntity<ProductAdminResponse> createProduct(
            @Valid @RequestBody ProductCreateRequest request) {
        ProductAdminResponse response = adminService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    
    /**
     * GET /admin/products - Listar todos los productos (incluye drafts)
     * Requiere rol ADMIN
     */
    @GetMapping("/products")
    public ResponseEntity<Page<ProductAdminResponse>> getAllProducts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(name = "page_size", defaultValue = "20") int pageSize) {
        
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by("published").descending());
        Page<ProductAdminResponse> products = adminService.getAllProducts(pageable);
        return ResponseEntity.ok(products);
    }
    
    /**
     * GET /admin/products/{id} - Obtener producto por ID
     * Requiere rol ADMIN
     */
    @GetMapping("/products/{id}")
    public ResponseEntity<ProductAdminResponse> getProductById(@PathVariable Long id) {
        ProductAdminResponse product = adminService.getProductById(id);
        return ResponseEntity.ok(product);
    }
    
    /**
     * PUT /admin/products/{id} - Actualizar producto
     * Requiere rol ADMIN
     */
    @PutMapping("/products/{id}")
    public ResponseEntity<ProductAdminResponse> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody ProductUpdateRequest request) {
        ProductAdminResponse response = adminService.updateProduct(id, request);
        return ResponseEntity.ok(response);
    }
    
    /**
     * DELETE /admin/products/{id} - Eliminar producto
     * Requiere rol ADMIN
     */
    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        adminService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
    
    // ==================== IMAGE ENDPOINTS ====================
    
    /**
     * POST /admin/products/images - Subir imagen de producto
     * Requiere rol ADMIN
     * Acepta imagen en Base64
     */
    @PostMapping("/products/images")
    public ResponseEntity<Void> uploadProductImage(
            @Valid @RequestBody ProductImageUploadRequest request) throws Exception {
        adminService.uploadProductImage(request);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }
    
    /**
     * DELETE /admin/products/images/{id} - Eliminar imagen
     * Requiere rol ADMIN
     */
    @DeleteMapping("/products/images/{id}")
    public ResponseEntity<Void> deleteProductImage(@PathVariable Long id) {
        adminService.deleteProductImage(id);
        return ResponseEntity.noContent().build();
    }
    
    // ==================== TAG ENDPOINTS ====================
    
    /**
     * POST /admin/tags - Crear nueva categoría/tag
     * Requiere rol ADMIN
     */
    @PostMapping("/tags")
    public ResponseEntity<TagDTO> createTag(@Valid @RequestBody TagCreateRequest request) {
        TagDTO tag = adminService.createTag(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(tag);
    }
    
    /**
     * GET /admin/tags - Listar todos los tags
     * Requiere rol ADMIN
     */
    @GetMapping("/tags")
    public ResponseEntity<List<TagDTO>> getAllTags() {
        List<TagDTO> tags = adminService.getAllTagsAdmin();
        return ResponseEntity.ok(tags);
    }
    
    /**
     * PUT /admin/tags/{id} - Actualizar tag
     * Requiere rol ADMIN
     */
    @PutMapping("/tags/{id}")
    public ResponseEntity<TagDTO> updateTag(
            @PathVariable Long id,
            @Valid @RequestBody TagUpdateRequest request) {
        TagDTO tag = adminService.updateTag(id, request);
        return ResponseEntity.ok(tag);
    }
    
    /**
     * DELETE /admin/tags/{id} - Eliminar tag
     * Requiere rol ADMIN
     */
    @DeleteMapping("/tags/{id}")
    public ResponseEntity<Void> deleteTag(@PathVariable Long id) {
        adminService.deleteTag(id);
        return ResponseEntity.noContent().build();
    }
    
    // ==================== SIZE ENDPOINTS ====================
    
    /**
     * POST /admin/sizes - Crear nueva talla
     * Requiere rol ADMIN
     */
    @PostMapping("/sizes")
    public ResponseEntity<SizeDTO> createSize(@Valid @RequestBody SizeCreateRequest request) {
        SizeDTO size = adminService.createSize(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(size);
    }
    
    /**
     * GET /admin/sizes - Listar todas las tallas
     * Requiere rol ADMIN
     */
    @GetMapping("/sizes")
    public ResponseEntity<List<SizeDTO>> getAllSizes() {
        List<SizeDTO> sizes = adminService.getAllSizes();
        return ResponseEntity.ok(sizes);
    }
    
    /**
     * PUT /admin/sizes/{id} - Actualizar talla
     * Requiere rol ADMIN
     */
    @PutMapping("/sizes/{id}")
    public ResponseEntity<SizeDTO> updateSize(
            @PathVariable Long id,
            @Valid @RequestBody SizeUpdateRequest request) {
        SizeDTO size = adminService.updateSize(id, request);
        return ResponseEntity.ok(size);
    }
    
    /**
     * DELETE /admin/sizes/{id} - Eliminar talla
     * Requiere rol ADMIN
     */
    @DeleteMapping("/sizes/{id}")
    public ResponseEntity<Void> deleteSize(@PathVariable Long id) {
        adminService.deleteSize(id);
        return ResponseEntity.noContent().build();
    }
    
    // ==================== COLOR ENDPOINTS ====================
    
    /**
     * POST /admin/colors - Crear nuevo color
     * Requiere rol ADMIN
     */
    @PostMapping("/colors")
    public ResponseEntity<ColorDTO> createColor(@Valid @RequestBody ColorCreateRequest request) {
        ColorDTO color = adminService.createColor(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(color);
    }
    
    /**
     * GET /admin/colors - Listar todos los colores
     * Requiere rol ADMIN
     */
    @GetMapping("/colors")
    public ResponseEntity<List<ColorDTO>> getAllColors() {
        List<ColorDTO> colors = adminService.getAllColors();
        return ResponseEntity.ok(colors);
    }
    
    /**
     * PUT /admin/colors/{id} - Actualizar color
     * Requiere rol ADMIN
     */
    @PutMapping("/colors/{id}")
    public ResponseEntity<ColorDTO> updateColor(
            @PathVariable Long id,
            @Valid @RequestBody ColorUpdateRequest request) {
        ColorDTO color = adminService.updateColor(id, request);
        return ResponseEntity.ok(color);
    }
    
    /**
     * DELETE /admin/colors/{id} - Eliminar color
     * Requiere rol ADMIN
     */
    @DeleteMapping("/colors/{id}")
    public ResponseEntity<Void> deleteColor(@PathVariable Long id) {
        adminService.deleteColor(id);
        return ResponseEntity.noContent().build();
    }
}
package com.todoteg.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.todoteg.dto.AddressDTO;
import com.todoteg.dto.AddressRequest;
import com.todoteg.model.UserProfile;
import com.todoteg.service.AddressService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * CRUD de direcciones del usuario autenticado.
 * Todas las operaciones se limitan a las direcciones de su propia cuenta.
 */
@RestController
@RequestMapping("/user/addresses")
@RequiredArgsConstructor
public class AddressController {

    private final AddressService addressService;

    @GetMapping
    public ResponseEntity<List<AddressDTO>> getAddresses(Authentication authentication) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        return ResponseEntity.ok(addressService.getUserAddresses(user.getId()));
    }

    @PostMapping
    public ResponseEntity<AddressDTO> createAddress(
            Authentication authentication,
            @Valid @RequestBody AddressRequest request) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        AddressDTO created = addressService.createAddress(user.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{addressId}")
    public ResponseEntity<AddressDTO> updateAddress(
            Authentication authentication,
            @PathVariable Long addressId,
            @Valid @RequestBody AddressRequest request) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        return ResponseEntity.ok(addressService.updateAddress(user.getId(), addressId, request));
    }

    @DeleteMapping("/{addressId}")
    public ResponseEntity<Void> deleteAddress(
            Authentication authentication,
            @PathVariable Long addressId) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        addressService.deleteAddress(user.getId(), addressId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{addressId}/default")
    public ResponseEntity<AddressDTO> setDefaultAddress(
            Authentication authentication,
            @PathVariable Long addressId) {
        UserProfile user = (UserProfile) authentication.getPrincipal();
        return ResponseEntity.ok(addressService.setDefaultAddress(user.getId(), addressId));
    }
}

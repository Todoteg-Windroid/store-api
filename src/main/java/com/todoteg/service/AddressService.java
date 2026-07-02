package com.todoteg.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.todoteg.dto.AddressDTO;
import com.todoteg.dto.AddressRequest;
import com.todoteg.exception.ResourceNotFoundException;
import com.todoteg.model.Account;
import com.todoteg.model.Address;
import com.todoteg.repository.AccountRepository;
import com.todoteg.repository.AddressRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class AddressService {

    private final AddressRepository addressRepository;
    private final AccountRepository accountRepository;

    @Transactional(readOnly = true)
    public List<AddressDTO> getUserAddresses(Long userId) {
        Account account = findAccount(userId);
        return addressRepository.findByAccountIdOrderByIsDefaultDescIdAsc(account.getId())
                .stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public AddressDTO createAddress(Long userId, AddressRequest request) {
        Account account = findAccount(userId);

        Address address = new Address();
        address.setAccount(account);
        applyRequest(address, request);

        boolean isFirst = addressRepository.countByAccountId(account.getId()) == 0;
        boolean wantsDefault = Boolean.TRUE.equals(request.getIsDefault());

        if (wantsDefault) {
            clearDefault(account.getId());
        }
        // La primera dirección siempre queda como predeterminada
        address.setIsDefault(isFirst || wantsDefault);

        return toDTO(addressRepository.save(address));
    }

    @Transactional
    public AddressDTO updateAddress(Long userId, Long addressId, AddressRequest request) {
        Account account = findAccount(userId);
        Address address = findOwnedAddress(addressId, account.getId());

        applyRequest(address, request);

        if (Boolean.TRUE.equals(request.getIsDefault()) && !Boolean.TRUE.equals(address.getIsDefault())) {
            clearDefault(account.getId());
            address.setIsDefault(true);
        }

        return toDTO(addressRepository.save(address));
    }

    @Transactional
    public void deleteAddress(Long userId, Long addressId) {
        Account account = findAccount(userId);
        Address address = findOwnedAddress(addressId, account.getId());

        boolean wasDefault = Boolean.TRUE.equals(address.getIsDefault());
        addressRepository.delete(address);

        // Si se eliminó la predeterminada, promover la siguiente disponible
        if (wasDefault) {
            addressRepository.findByAccountIdOrderByIsDefaultDescIdAsc(account.getId())
                    .stream()
                    .findFirst()
                    .ifPresent(next -> {
                        next.setIsDefault(true);
                        addressRepository.save(next);
                    });
        }
    }

    @Transactional
    public AddressDTO setDefaultAddress(Long userId, Long addressId) {
        Account account = findAccount(userId);
        Address address = findOwnedAddress(addressId, account.getId());

        clearDefault(account.getId());
        address.setIsDefault(true);

        return toDTO(addressRepository.save(address));
    }

    private void clearDefault(Long accountId) {
        addressRepository.findFirstByAccountIdAndIsDefaultTrue(accountId)
                .ifPresent(current -> {
                    current.setIsDefault(false);
                    addressRepository.save(current);
                });
    }

    private void applyRequest(Address address, AddressRequest request) {
        address.setCountry(request.getCountry());
        address.setAddressLine1(request.getAddressLine1());
        address.setAddressLine2(request.getAddressLine2());
        address.setCity(request.getCity());
        address.setState(request.getState());
        address.setPostalCode(request.getPostalCode());
        address.setDistrict(request.getDistrict());
    }

    private Account findAccount(Long userId) {
        return accountRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cuenta no encontrada para el usuario"));
    }

    private Address findOwnedAddress(Long addressId, Long accountId) {
        return addressRepository.findByIdAndAccountId(addressId, accountId)
                .orElseThrow(() -> new ResourceNotFoundException("Dirección no encontrada con ID: " + addressId));
    }

    public AddressDTO toDTO(Address address) {
        if (address == null) return null;
        AddressDTO dto = new AddressDTO();
        dto.setId(address.getId());
        dto.setCountry(address.getCountry());
        dto.setAddressLine1(address.getAddressLine1());
        dto.setAddressLine2(address.getAddressLine2());
        dto.setCity(address.getCity());
        dto.setState(address.getState());
        dto.setPostalCode(address.getPostalCode());
        dto.setDistrict(address.getDistrict());
        dto.setIsDefault(address.getIsDefault());
        return dto;
    }
}

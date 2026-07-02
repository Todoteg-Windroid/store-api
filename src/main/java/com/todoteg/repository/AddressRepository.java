package com.todoteg.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.todoteg.model.Address;

public interface AddressRepository extends JpaRepository<Address, Long> {

    List<Address> findByAccountIdOrderByIsDefaultDescIdAsc(Long accountId);

    Optional<Address> findByIdAndAccountId(Long id, Long accountId);

    Optional<Address> findFirstByAccountIdAndIsDefaultTrue(Long accountId);

    long countByAccountId(Long accountId);
}

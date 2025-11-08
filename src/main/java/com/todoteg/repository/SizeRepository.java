package com.todoteg.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.todoteg.model.Size;

public interface SizeRepository extends JpaRepository<Size, Long> {
}
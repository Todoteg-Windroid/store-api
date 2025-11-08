package com.todoteg.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.todoteg.model.Color;

public interface ColorRepository extends JpaRepository<Color, Long> {
}
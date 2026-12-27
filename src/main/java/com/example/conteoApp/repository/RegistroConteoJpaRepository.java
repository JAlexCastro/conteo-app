package com.example.conteoApp.repository;

import com.example.conteoApp.model.RegistroConteo;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroConteoJpaRepository extends JpaRepository<RegistroConteo, Long> { }

package com.example.conteoApp.conteo.infrastructure.persistence;

import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.conteo.domain.RegistroConteoRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RegistroConteoJpaRepository extends JpaRepository<RegistroConteo, Long>, RegistroConteoRepository { }

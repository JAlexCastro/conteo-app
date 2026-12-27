package com.example.conteoApp.conteo.domain;

public interface RegistroConteoRepository {
    RegistroConteo saveAndFlush(RegistroConteo registro);
}

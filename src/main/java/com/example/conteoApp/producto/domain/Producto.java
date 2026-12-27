package com.example.conteoApp.producto.domain;

import java.time.Instant;

public record Producto(Long id, String codigo, String nombre, Formato formato,
                       Instant creadoEn, boolean activo) { }

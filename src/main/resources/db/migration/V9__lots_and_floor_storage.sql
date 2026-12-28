-- Bodegas sin racks: el producto se guarda a piso, así que admiten varios conteos.
-- El límite de un conteo por ubicación se mantiene solo para las posiciones de rack.
DROP INDEX uq_conteo_ubicacion_por_inventario;
CREATE UNIQUE INDEX uq_conteo_ubicacion_por_inventario
    ON conteo (inventario_id, bodega_id, rack_id, COALESCE(nivel, ''), COALESCE(fila, ''), COALESCE(posicion, ''))
    WHERE rack_id IS NOT NULL;

-- Identifica cada envío del formulario: repetirlo no duplica los kilos.
ALTER TABLE conteo ADD COLUMN envio_id VARCHAR(36);
CREATE UNIQUE INDEX uq_conteo_envio ON conteo (envio_id);

-- Un producto puede repetirse en un conteo solo si cambia el lote.
CREATE UNIQUE INDEX uq_detalle_conteo_producto_lote
    ON detalle_conteo (conteo_id, snapshot_id, upper(btrim(COALESCE(lote, ''))));

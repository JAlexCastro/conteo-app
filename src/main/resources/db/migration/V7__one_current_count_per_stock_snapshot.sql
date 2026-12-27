DO $$
BEGIN
    IF EXISTS (
        SELECT snapshot_id
        FROM detalle_conteo
        GROUP BY snapshot_id
        HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'No se puede aplicar V7: existen líneas de stock contabilizadas más de una vez. Revise duplicados de detalle_conteo por snapshot_id antes de reintentar.';
    END IF;
END $$;

CREATE UNIQUE INDEX uq_detalle_conteo_snapshot_unico
    ON detalle_conteo (snapshot_id);

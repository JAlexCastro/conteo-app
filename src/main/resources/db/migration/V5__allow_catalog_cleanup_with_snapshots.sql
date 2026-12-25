ALTER TABLE inventario_snapshot
    DROP CONSTRAINT inventario_snapshot_producto_id_fkey;
ALTER TABLE inventario_snapshot
    ALTER COLUMN producto_id DROP NOT NULL;
ALTER TABLE inventario_snapshot
    ADD CONSTRAINT fk_snapshot_producto
        FOREIGN KEY (producto_id) REFERENCES producto(id) ON DELETE SET NULL;

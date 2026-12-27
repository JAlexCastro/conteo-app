package com.example.conteoApp.reporte.application;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.conteo.domain.DetalleConteo;
import com.example.conteoApp.conteo.domain.RegistroConteo;
import com.example.conteoApp.inventario.application.InventarioService;
import com.example.conteoApp.inventario.domain.Inventario;
import com.example.conteoApp.inventario.domain.ProductoSnapshot;
import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import com.example.conteoApp.usuario.domain.UsuarioEntity;
import com.example.conteoApp.usuario.domain.UsuarioRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

/**
 * Compara cada línea del stock inicial (snapshot) con su conteo vigente.
 * No consulta el Stock Actual: sus cambios no afectan a inventarios ya creados.
 */
@Service
public class ComparacionInventarioService {
    private final InventarioService inventarioService;
    private final BodegaService bodegaService;
    private final UsuarioRepository usuarioRepository;

    public ComparacionInventarioService(InventarioService inventarioService, BodegaService bodegaService,
                                        UsuarioRepository usuarioRepository) {
        this.inventarioService = inventarioService;
        this.bodegaService = bodegaService;
        this.usuarioRepository = usuarioRepository;
    }

    public List<ComparacionStockItem> comparar(Long inventarioId) {
        Inventario inventario = inventarioService.obtenerInventario(inventarioId);

        Map<Long, String> usuarios = new HashMap<>();
        for (UsuarioEntity usuario : usuarioRepository.buscarTodos()) {
            usuarios.put(usuario.getId(), usuario.getUsername());
        }
        Map<Long, Bodega> bodegas = new HashMap<>();
        for (Bodega bodega : bodegaService.listarBodegas()) {
            bodegas.put(bodega.getId(), bodega);
        }

        // Cada línea del snapshot tiene como máximo un conteo vigente.
        Map<Long, Conteo> conteos = new HashMap<>();
        for (RegistroConteo registro : inventario.getRegistros()) {
            for (DetalleConteo detalle : registro.getDetalles()) {
                conteos.put(detalle.getSnapshotId(), new Conteo(registro, detalle));
            }
        }

        List<ComparacionStockItem> resultado = new ArrayList<>();
        for (ProductoSnapshot linea : inventario.getStockInicial()) {
            resultado.add(comparar(linea, conteos.get(linea.getId()), usuarios, bodegas));
        }
        resultado.sort(Comparator.comparing(ComparacionStockItem::getCodigo, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ComparacionStockItem::getStockItemId));
        return resultado;
    }

    private ComparacionStockItem comparar(ProductoSnapshot linea, Conteo conteo,
                                          Map<Long, String> usuarios, Map<Long, Bodega> bodegas) {
        if (conteo == null) {
            return new ComparacionStockItem(linea.getStockItemId(), linea.getCodigo(), linea.getNombre(),
                    linea.getFormato(), linea.getLote(), linea.getCantidadInicial(), BigDecimal.ZERO,
                    false, null, null, null);
        }
        RegistroConteo registro = conteo.registro();
        Bodega bodega = bodegas.get(registro.getBodegaId());
        String usuario = registro.getUserId() == null ? null : usuarios.get(registro.getUserId());
        return new ComparacionStockItem(linea.getStockItemId(), linea.getCodigo(), linea.getNombre(),
                linea.getFormato(), linea.getLote(), linea.getCantidadInicial(),
                conteo.detalle().getCantidadFisica(), true,
                usuario == null ? "Sin usuario" : usuario,
                bodega == null ? "No disponible" : bodega.getNombre(),
                ubicacion(registro, bodega));
    }

    private String ubicacion(RegistroConteo registro, Bodega bodega) {
        StringJoiner texto = new StringJoiner(" · ");
        Rack rack = bodegaService.obtenerRack(bodega, registro.getRackId());
        if (rack != null) texto.add("Rack " + rack.getCodigo());
        if (registro.getFila() != null) texto.add("ROW " + registro.getFila());
        if (registro.getPosicion() != null) texto.add("Pos. " + registro.getPosicion());
        return texto.length() == 0 ? null : texto.toString();
    }

    private record Conteo(RegistroConteo registro, DetalleConteo detalle) { }
}

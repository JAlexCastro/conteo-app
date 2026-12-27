
package com.example.conteoApp.bodega.infrastructure.excel;
import com.example.conteoApp.bodega.application.BodegaService;

import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Rack;
import com.example.conteoApp.bodega.domain.NivelRack;
import com.example.conteoApp.bodega.domain.Ubicacion;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.text.Normalizer;
import java.util.*;

@Service
public class ExcelRackService {

    private static final String HOJA_UBICACIONES = "POSICIONES Y RACK - BODEGA";
    private static final int FILAS_BUSQUEDA_ENCABEZADO = 10;

    private final BodegaService bodegaService;

    public ExcelRackService(BodegaService bodegaService) {
        this.bodegaService = bodegaService;
    }

    public int importar(MultipartFile archivo) throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Selecciona un archivo Excel.");
        }

        String nombreArchivo = archivo.getOriginalFilename();

        if (nombreArchivo == null ||
                !nombreArchivo.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException(
                    "El archivo debe tener formato .xlsx.");
        }

        // Estructura temporal que se construirá antes de borrar los datos.
        Map<String, Bodega> bodegasTemporales = new LinkedHashMap<>();

        // Evita repetir la combinación ROW + POSICION dentro del rack.
        Set<String> combinaciones = new HashSet<>();

        int totalUbicaciones = 0;

        try (Workbook workbook =
                     WorkbookFactory.create(archivo.getInputStream())) {

            if (workbook.getNumberOfSheets() == 0) {
                throw new IllegalArgumentException(
                        "El Excel no contiene hojas.");
            }

            // Lee la lista completa de ubicaciones; si no existe, la primera hoja.
            Sheet sheet = buscarHoja(workbook);

            DataFormatter formatter = new DataFormatter(Locale.ROOT);

            FormulaEvaluator evaluator =
                    workbook.getCreationHelper().createFormulaEvaluator();

            // Los encabezados pueden no estar en la primera fila.
            Map<String, Integer> columnas = new HashMap<>();
            int filaEncabezado = buscarEncabezado(
                    sheet, formatter, evaluator, columnas);

            // La lista completa llama "UBICACIÓN" a la columna de la bodega.
            int colBodega = columnas.containsKey("bodega")
                    ? columnas.get("bodega")
                    : requerida(columnas, "ubicacion");
            int colRack = requerida(columnas, "rack");
            int colPosicion = requerida(columnas, "posicion");
            int colRow = requerida(columnas, "row");

            // Leer filas del Excel.
            for (int i = filaEncabezado + 1; i <= sheet.getLastRowNum(); i++) {

                Row filaExcel = sheet.getRow(i);

                if (filaExcel == null) {
                    continue;
                }

                String bodegaNombre = valor(
                        filaExcel, colBodega, formatter, evaluator).trim();

                String rackCodigo = valor(
                        filaExcel, colRack, formatter, evaluator).trim();

                String posicion = valor(
                        filaExcel, colPosicion, formatter, evaluator).trim();

                String row = valor(
                        filaExcel, colRow, formatter, evaluator).trim();

                if (bodegaNombre.isBlank()
                        && rackCodigo.isBlank()
                        && posicion.isBlank()
                        && row.isBlank()) {
                    continue;
                }

                int numeroFila = i + 1;

                if (bodegaNombre.isBlank()
                        || rackCodigo.isBlank()
                        || posicion.isBlank()
                        || row.isBlank()) {

                    throw new IllegalArgumentException(
                            "Hay campos vacíos en la fila "
                                    + numeroFila + ".");
                }

                // Obtener o crear bodega temporal.
                String claveBodega = normalizarNombre(bodegaNombre);

                Bodega bodega = bodegasTemporales.computeIfAbsent(
                        claveBodega,
                        clave -> {

                            Bodega nueva = new Bodega();

                            nueva.setNombre(bodegaNombre);
                            nueva.setDescripcion("");
                            nueva.setUtilizaRacks(true);
                            nueva.setRacks(new ArrayList<>());
                            nueva.setUbicaciones(new ArrayList<>());

                            return nueva;
                        }
                );

                // Obtener o crear rack dentro de la bodega.
                String claveRack = normalizarNombre(rackCodigo);

                Rack rack = bodega.getRacks().stream()
                        .filter(r -> normalizarNombre(r.getCodigo())
                                .equals(claveRack))
                        .findFirst()
                        .orElse(null);

                if (rack == null) {

                    rack = new Rack();

                    rack.setCodigo(rackCodigo);
                    rack.setNiveles(new ArrayList<>());
                    rack.setUbicaciones(new ArrayList<>());

                    bodega.getRacks().add(rack);
                }

                // Validar combinación ROW + POSICION.
                String claveCombinacion = claveBodega + "|"
                        + claveRack + "|"
                        + normalizarNombre(row) + "|"
                        + normalizarNombre(posicion);

                if (!combinaciones.add(claveCombinacion)) {
                    throw new IllegalArgumentException(
                            "Combinación ROW + POSICION duplicada en la fila "
                                    + numeroFila + ": "
                                    + row + " + " + posicion
                                    + " (Rack: " + rackCodigo + ")");
                }

                // Crear ubicación.
                Ubicacion ubicacion = new Ubicacion(
                        null,
                        row,
                        posicion
                );

                rack.getUbicaciones().add(ubicacion);

                // Mantener también la configuración de ROW y posición.
                NivelRack nivel = new NivelRack();

                nivel.setNumero(row);
                nivel.setCantidadPosiciones(posicion);

                rack.getNiveles().add(nivel);

                totalUbicaciones++;
            }

            if (totalUbicaciones == 0) {
                throw new IllegalArgumentException(
                        "No se encontraron ubicaciones en el Excel.");
            }

        } catch (IllegalArgumentException ex) {

            throw ex;

        } catch (Exception ex) {

            throw new IllegalArgumentException(
                    "No se pudo leer el Excel. Revisa su estructura.", ex);
        }

        // Convertir la estructura temporal en una lista.
        List<Bodega> nuevasBodegas =
                new ArrayList<>(bodegasTemporales.values());

        // Reemplazar todas las bodegas, racks y ubicaciones anteriores.
        // Este método asigna los nuevos identificadores.
        bodegaService.reemplazarTodasLasBodegas(nuevasBodegas);

        return totalUbicaciones;
    }

    // =================================
    // UBICAR HOJA Y ENCABEZADOS
    // =================================

    private Sheet buscarHoja(Workbook workbook) {

        for (Sheet hoja : workbook) {
            if (normalizarNombre(hoja.getSheetName())
                    .equals(normalizarNombre(HOJA_UBICACIONES))) {
                return hoja;
            }
        }

        return workbook.getSheetAt(0);
    }

    /**
     * Busca la fila que contiene RACK, POSICION, ROW y BODEGA (o UBICACIÓN),
     * y guarda en qué columna está cada encabezado.
     */
    private int buscarEncabezado(
            Sheet sheet,
            DataFormatter formatter,
            FormulaEvaluator evaluator,
            Map<String, Integer> columnas) {

        int ultima = Math.min(
                sheet.getLastRowNum(), FILAS_BUSQUEDA_ENCABEZADO - 1);

        for (int i = 0; i <= ultima; i++) {

            Row fila = sheet.getRow(i);

            if (fila == null) {
                continue;
            }

            columnas.clear();

            for (Cell cell : fila) {

                String columna = normalizarEncabezado(
                        formatter.formatCellValue(cell, evaluator));

                if (!columna.isBlank()) {
                    columnas.putIfAbsent(columna, cell.getColumnIndex());
                }
            }

            if (columnas.containsKey("rack")
                    && columnas.containsKey("posicion")
                    && columnas.containsKey("row")
                    && (columnas.containsKey("bodega")
                        || columnas.containsKey("ubicacion"))) {
                return i;
            }
        }

        throw new IllegalArgumentException(
                "Faltan columnas requeridas en la hoja \""
                        + sheet.getSheetName()
                        + "\": BODEGA (o UBICACIÓN), RACK, POSICION y ROW.");
    }

    // =================================
    // VALIDAR ENCABEZADOS
    // =================================

    private int requerida(
            Map<String, Integer> columnas,
            String nombre) {

        Integer indice = columnas.get(nombre);

        if (indice == null) {
            throw new IllegalArgumentException(
                    "Falta la columna requerida: "
                            + nombre.toUpperCase(Locale.ROOT));
        }

        return indice;
    }

    // =================================
    // LEER CELDAS
    // =================================

    private String valor(
            Row fila,
            int columna,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        Cell cell = fila.getCell(
                columna,
                Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);

        return cell == null
                ? ""
                : formatter.formatCellValue(cell, evaluator);
    }

    // =================================
    // NORMALIZACIONES
    // =================================

    private String normalizarEncabezado(String texto) {

        if (texto == null) {
            return "";
        }

        // Quita las tildes: "POSICIÓN" y "POSICION" son la misma columna.
        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replace("\uFEFF", "")
                .replace("\u00A0", "")
                .replace("\u200B", "")
                .trim()
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]", "");
    }

    private String normalizarNombre(String texto) {

        if (texto == null) {
            return "";
        }

        return texto
                .replace("\uFEFF", "")
                .replace("\u00A0", " ")
                .replace("\u200B", "")
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
    }
}


package com.example.conteoApp.stock.infrastructure.excel;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.domain.StockItem;

import org.apache.poi.ss.usermodel.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExcelStockService {

    private static final String HOJA_STOCK = "Stock General";

    public List<StockItem> importar(MultipartFile archivo)
            throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un archivo Excel.");
        }

        List<StockItem> resultados = new ArrayList<>();

        try (Workbook workbook =
                     WorkbookFactory.create(archivo.getInputStream())) {

            Sheet hoja = buscarHoja(workbook);

            if (hoja == null || hoja.getPhysicalNumberOfRows() < 2) {
                throw new IllegalArgumentException(
                        "El Excel no contiene registros.");
            }

            DataFormatter formatter = new DataFormatter();

            Row encabezado = hoja.getRow(0);

            int colCodigo = buscarColumna(
                    encabezado, formatter, "CODIGO");

            int colDescripcion = buscarColumna(
                    encabezado, formatter, "ARTICULO DESCRIPCION");

            int colUnidad = buscarColumna(
                    encabezado, formatter, "UNIDAD MEDIDA");

            int colStock = buscarColumna(
                    encabezado, formatter, "STOCK GRAL.");

            if (colCodigo < 0 || colDescripcion < 0
                    || colUnidad < 0 || colStock < 0) {

                throw new IllegalArgumentException(
                        "El Excel debe contener las columnas: "
                                + "CODIGO, ARTICULO DESCRIPCION, "
                                + "UNIDAD MEDIDA y STOCK GRAL.");
            }

            for (int i = 1; i <= hoja.getLastRowNum(); i++) {

                Row fila = hoja.getRow(i);

                if (fila == null) {
                    continue;
                }

                String codigo = leerTexto(
                        fila, colCodigo, formatter);

                String descripcion = leerTexto(
                        fila, colDescripcion, formatter);

                BigDecimal cantidad = leerCantidad(
                        fila, colStock, formatter, i + 1);

                if (codigo.isBlank() || descripcion.isBlank() || cantidad == null) {
                    continue;
                }

                String unidad = leerTexto(
                        fila, colUnidad, formatter);

                Formato formato = convertirFormato(
                        unidad, i + 1);

                StockItem item = new StockItem();

                item.setCodigoProducto(codigo);
                item.setNombreProducto(descripcion);
                item.setFormato(formato);
                item.setCantidad(cantidad);

                // Inicialmente sin asignación física.
                item.setBodega(null);
                item.setLote(null);
                item.setUbicacion(null);

                resultados.add(item);
            }

            if (resultados.isEmpty()) {
                throw new IllegalArgumentException(
                        "No se encontraron registros válidos.");
            }

        } catch (IllegalArgumentException ex) {
            throw ex;

        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "No fue posible procesar el archivo Excel. "
                            + "Revisa su estructura y contenido.", ex);
        }

        return resultados;
    }

    /**
     * Lee la hoja "Stock General". Si el archivo tiene una sola hoja, usa esa.
     */
    private Sheet buscarHoja(Workbook workbook) {

        for (Sheet hoja : workbook) {
            if (hoja.getSheetName().trim().equalsIgnoreCase(HOJA_STOCK)) {
                return hoja;
            }
        }

        if (workbook.getNumberOfSheets() == 1) {
            return workbook.getSheetAt(0);
        }

        throw new IllegalArgumentException(
                "El Excel debe tener una hoja llamada \"" + HOJA_STOCK + "\".");
    }

    /**
     * Las celdas numéricas se leen por su valor, no por el texto visible,
     * para que el resultado no dependa del idioma del equipo.
     */
    private BigDecimal leerCantidad(
            Row fila,
            int columna,
            DataFormatter formatter,
            int numeroFila) {

        Cell celda = fila.getCell(
                columna, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);

        if (celda == null) {
            return null;
        }

        CellType tipo = celda.getCellType() == CellType.FORMULA
                ? celda.getCachedFormulaResultType()
                : celda.getCellType();

        if (tipo == CellType.NUMERIC) {
            return BigDecimal.valueOf(celda.getNumericCellValue())
                    .setScale(3, RoundingMode.HALF_UP);
        }

        if (tipo == CellType.STRING) {
            return convertirCantidad(
                    celda.getStringCellValue(), numeroFila);
        }

        return convertirCantidad(
                formatter.formatCellValue(celda), numeroFila);
    }

    private int buscarColumna(
            Row encabezado,
            DataFormatter formatter,
            String nombre) {

        if (encabezado == null) {
            return -1;
        }

        for (Cell celda : encabezado) {

            String valor = formatter.formatCellValue(celda)
                    .trim()
                    .toUpperCase()
                    .replace("Ó", "O");

            if (valor.equals(
                    nombre.toUpperCase().replace("Ó", "O"))) {

                return celda.getColumnIndex();
            }
        }

        return -1;
    }

    private String leerTexto(
            Row fila,
            int columna,
            DataFormatter formatter) {

        Cell celda = fila.getCell(
                columna, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);

        if (celda == null) {
            return "";
        }

        return formatter.formatCellValue(celda).trim();
    }

    private Formato convertirFormato(
            String unidad,
            int numeroFila) {

        if (unidad == null || unidad.isBlank()) {
            return Formato.UN;
        }

        try {
            return Formato.valueOf(
                    unidad.trim().toUpperCase());

        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                    "Unidad de medida no válida en la fila "
                            + numeroFila + ": " + unidad);
        }
    }

    private BigDecimal convertirCantidad(
            String valor,
            int numeroFila) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {
            String normalizado = valor.trim()
                    .replace(" ", "")
                    .replace(".", "")
                    .replace(",", ".");

            return new BigDecimal(normalizado);

        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Cantidad no válida en la fila "
                            + numeroFila + ": " + valor);
        }
    }
}

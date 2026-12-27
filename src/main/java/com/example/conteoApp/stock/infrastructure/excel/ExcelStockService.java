
package com.example.conteoApp.stock.infrastructure.excel;

import com.example.conteoApp.producto.domain.Formato;
import com.example.conteoApp.stock.domain.StockItem;

import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExcelStockService {

    public List<StockItem> importar(MultipartFile archivo)
            throws IOException {

        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException(
                    "Debes seleccionar un archivo Excel.");
        }

        List<StockItem> resultados = new ArrayList<>();

        try (Workbook workbook =
                     WorkbookFactory.create(archivo.getInputStream())) {

            Sheet hoja = workbook.getSheetAt(0);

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

                String cantidadTexto = leerTexto(
                        fila, colStock, formatter);

                if (codigo.isBlank() || descripcion.isBlank() || cantidadTexto.isBlank()) {
                    continue;
                }

                String unidad = leerTexto(
                        fila, colUnidad, formatter);

                Formato formato = convertirFormato(
                        unidad, i + 1);

                BigDecimal cantidad = convertirCantidad(
                        cantidadTexto, i + 1);

                if (cantidad == null) {
                    continue;
                }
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


package com.example.conteoApp.service;

import com.example.conteoApp.model.Formato;
import com.example.conteoApp.model.Producto;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;

@Service
public class ExcelProductoService {

    // Lee el Excel, valida todas las filas y devuelve los productos.
    public List<Producto> importar(MultipartFile archivo) throws IOException {
        if (archivo == null || archivo.isEmpty()) {
            throw new IllegalArgumentException("Selecciona un archivo Excel.");
        }

        String nombre = archivo.getOriginalFilename();
        if (nombre == null || !nombre.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new IllegalArgumentException("El archivo debe tener formato .xlsx.");
        }

        List<Producto> productos = new ArrayList<>();
        Set<String> codigos = new HashSet<>();

        try (Workbook workbook = WorkbookFactory.create(archivo.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);

            if (sheet == null || sheet.getPhysicalNumberOfRows() < 2) {
                throw new IllegalArgumentException(
                        "El Excel no contiene filas de productos.");
            }

            DataFormatter formatter = new DataFormatter(Locale.ROOT);
            FormulaEvaluator evaluator =
                    workbook.getCreationHelper().createFormulaEvaluator();

            Row encabezado = sheet.getRow(0);
            Map<String, Integer> columnas =
                    obtenerColumnas(encabezado, formatter, evaluator);

            int colCodigo = columnaRequerida(columnas, "codigo");
            int colNombre = columnaRequerida(columnas, "descripcion", "nombre");
            int colFormato = columnaRequerida(columnas, "formato");
            int colStock = columnaRequerida(
                    columnas, "stockactual", "cantidad", "stock");

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row fila = sheet.getRow(i);

                if (fila == null || filaVacia(fila, formatter, evaluator)) {
                    continue;
                }

                int numeroFila = i + 1;

                String codigo = valor(fila, colCodigo, formatter, evaluator).trim();
                String nombreProducto =
                        valor(fila, colNombre, formatter, evaluator).trim();
                String formatoTexto =
                        valor(fila, colFormato, formatter, evaluator).trim();
                String stockTexto =
                        valor(fila, colStock, formatter, evaluator).trim();

                if (codigo.isBlank() || nombreProducto.isBlank()
                        || formatoTexto.isBlank() || stockTexto.isBlank()) {
                    throw new IllegalArgumentException(
                            "Hay campos vacíos en la fila " + numeroFila + ".");
                }

                if (!codigos.add(codigo)) {
                    throw new IllegalArgumentException(
                            "Código duplicado en la fila " + numeroFila
                                    + ": " + codigo);
                }

                Formato formato;
                try {
                    formato = Formato.valueOf(
                            formatoTexto.toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException(
                            "Formato inválido en la fila " + numeroFila
                                    + ": " + formatoTexto
                                    + ". Valores permitidos: KG, GR, LT, CJ, UNI.");
                }

                BigDecimal cantidad;
                try {
                    String normalizado = stockTexto.replace(",", ".");
                    cantidad = new BigDecimal(normalizado);

                    if (cantidad.signum() < 0) {
                        throw new NumberFormatException();
                    }
                } catch (NumberFormatException ex) {
                    throw new IllegalArgumentException(
                            "Stock inválido en la fila " + numeroFila
                                    + ": " + stockTexto);
                }

                productos.add(new Producto(
                        codigo, nombreProducto, formato, cantidad));
            }

            if (productos.isEmpty()) {
                throw new IllegalArgumentException(
                        "No se encontraron productos válidos en el Excel.");
            }

        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException(
                    "No se pudo leer el Excel. Revisa su estructura.", ex);
        }

        return productos;
    }

    // Genera un archivo Excel con el stock actual.
    public byte[] exportar(List<Producto> productos) throws IOException {
        try (Workbook workbook = new XSSFWorkbook();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            Sheet sheet = workbook.createSheet("Stock actual");

            String[] encabezados = {
                    "Código", "Descripción", "Formato", "Stock actual"
            };

            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            Row encabezado = sheet.createRow(0);

            for (int i = 0; i < encabezados.length; i++) {
                Cell cell = encabezado.createCell(i);
                cell.setCellValue(encabezados[i]);
                cell.setCellStyle(headerStyle);
            }

            int fila = 1;

            for (Producto producto : productos) {
                Row row = sheet.createRow(fila++);

                // El código se escribe como texto para conservar ceros iniciales.
                row.createCell(0).setCellValue(producto.getCodigo());
                row.createCell(1).setCellValue(producto.getNombre());
                row.createCell(2).setCellValue(producto.getFormato().name());
                row.createCell(3).setCellValue(
                        producto.getCantidad().doubleValue());
            }

            for (int i = 0; i < encabezados.length; i++) {
                sheet.autoSizeColumn(i);
            }

            workbook.write(output);
            return output.toByteArray();
        }
    }

    private Map<String, Integer> obtenerColumnas(
            Row encabezado,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        if (encabezado == null) {
            throw new IllegalArgumentException("Falta la fila de encabezados.");
        }

        Map<String, Integer> columnas = new HashMap<>();

        for (Cell cell : encabezado) {
            String nombre = normalizar(
                    formatter.formatCellValue(cell, evaluator));

            columnas.put(nombre, cell.getColumnIndex());
        }

        return columnas;
    }

    private int columnaRequerida(
            Map<String, Integer> columnas, String... alternativas) {

        for (String alternativa : alternativas) {
            Integer indice = columnas.get(alternativa);

            if (indice != null) {
                return indice;
            }
        }

        throw new IllegalArgumentException(
                "Falta una columna requerida: "
                        + String.join(" / ", alternativas));
    }

    private String valor(
            Row fila,
            int columna,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        Cell cell = fila.getCell(
                columna, Row.MissingCellPolicy.RETURN_BLANK_AS_NULL);

        return cell == null ? "" : formatter.formatCellValue(cell, evaluator);
    }

    private boolean filaVacia(
            Row fila,
            DataFormatter formatter,
            FormulaEvaluator evaluator) {

        for (Cell cell : fila) {
            if (!formatter.formatCellValue(cell, evaluator).isBlank()) {
                return false;
            }
        }

        return true;
    }

    private String normalizar(String texto) {
        return texto == null
                ? ""
                : texto.toLowerCase(Locale.ROOT)
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replaceAll("[^a-z0-9]", "");
    }
}

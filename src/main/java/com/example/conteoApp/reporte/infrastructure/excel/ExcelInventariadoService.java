package com.example.conteoApp.reporte.infrastructure.excel;

import com.example.conteoApp.reporte.domain.LineaInventariada;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Excel con todo lo contado en un inventario: detalle por ubicación y resumen por lote. */
@Service
public class ExcelInventariadoService {

    public byte[] exportar(String nombreInventario, List<LineaInventariada> lineas) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle encabezado = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            encabezado.setFont(bold);
            detalle(workbook, encabezado, nombreInventario, lineas);
            resumen(workbook, encabezado, nombreInventario, lineas);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    private void detalle(XSSFWorkbook workbook, CellStyle encabezado, String nombre, List<LineaInventariada> lineas) {
        String[] columnas = {"Bodega", "Rack", "ROW", "Posición", "Código", "Producto", "Lote", "Cantidad", "Formato",
                "Vencimiento", "Observaciones", "Contado por", "Fecha y hora"};
        int[] anchos = {24, 10, 10, 12, 14, 48, 20, 14, 10, 14, 32, 20, 18};
        Sheet sheet = crearHoja(workbook, "Detalle", encabezado, nombre, columnas, anchos);
        CellStyle fecha = estilo(workbook, "dd-mm-yyyy");
        CellStyle fechaHora = estilo(workbook, "dd-mm-yyyy hh:mm");
        int fila = 2;
        for (LineaInventariada linea : lineas) {
            Row row = sheet.createRow(fila++);
            texto(row, 0, linea.bodega());
            texto(row, 1, linea.rack());
            texto(row, 2, linea.row());
            texto(row, 3, linea.posicion());
            texto(row, 4, linea.codigo());
            texto(row, 5, linea.producto());
            texto(row, 6, linea.lote());
            row.createCell(7).setCellValue(linea.cantidad().doubleValue());
            texto(row, 8, linea.formato() == null ? null : linea.formato().name());
            if (linea.vencimiento() != null) {
                Cell cell = row.createCell(9);
                cell.setCellValue(linea.vencimiento());
                cell.setCellStyle(fecha);
            }
            texto(row, 10, linea.observaciones());
            texto(row, 11, linea.usuario());
            if (linea.fecha() != null) {
                Cell cell = row.createCell(12);
                cell.setCellValue(linea.fecha());
                cell.setCellStyle(fechaHora);
            }
        }
        filtros(sheet, fila, columnas.length);
    }

    private void resumen(XSSFWorkbook workbook, CellStyle encabezado, String nombre, List<LineaInventariada> lineas) {
        String[] columnas = {"Código", "Producto", "Lote", "Cantidad total", "Formato", "N° de registros"};
        int[] anchos = {14, 48, 20, 16, 10, 16};
        Sheet sheet = crearHoja(workbook, "Resumen por lote", encabezado, nombre, columnas, anchos);
        Map<String, List<LineaInventariada>> grupos = new TreeMap<>();
        for (LineaInventariada linea : lineas) {
            grupos.computeIfAbsent(linea.codigo() + "\n" + (linea.lote() == null ? "" : linea.lote()),
                    clave -> new ArrayList<>()).add(linea);
        }
        int fila = 2;
        for (List<LineaInventariada> grupo : grupos.values()) {
            LineaInventariada primera = grupo.get(0);
            Row row = sheet.createRow(fila++);
            texto(row, 0, primera.codigo());
            texto(row, 1, primera.producto());
            texto(row, 2, primera.lote() == null ? "Sin lote" : primera.lote());
            row.createCell(3).setCellValue(grupo.stream().map(LineaInventariada::cantidad)
                    .reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            texto(row, 4, primera.formato() == null ? null : primera.formato().name());
            row.createCell(5).setCellValue(grupo.size());
        }
        filtros(sheet, fila, columnas.length);
    }

    private Sheet crearHoja(XSSFWorkbook workbook, String hoja, CellStyle encabezado, String nombre,
                            String[] columnas, int[] anchos) {
        Sheet sheet = workbook.createSheet(hoja);
        sheet.createRow(0).createCell(0).setCellValue("Inventario: " + nombre);
        Row header = sheet.createRow(1);
        for (int i = 0; i < columnas.length; i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(columnas[i]);
            cell.setCellStyle(encabezado);
            sheet.setColumnWidth(i, anchos[i] * 256);
        }
        sheet.createFreezePane(0, 2);
        return sheet;
    }

    private CellStyle estilo(XSSFWorkbook workbook, String formato) {
        CellStyle style = workbook.createCellStyle();
        style.setDataFormat(workbook.createDataFormat().getFormat(formato));
        return style;
    }

    private void filtros(Sheet sheet, int siguienteFila, int columnas) {
        sheet.setAutoFilter(new CellRangeAddress(1, Math.max(1, siguienteFila - 1), 0, columnas - 1));
    }

    private void texto(Row row, int columna, String valor) {
        if (valor != null) row.createCell(columna).setCellValue(valor);
    }
}

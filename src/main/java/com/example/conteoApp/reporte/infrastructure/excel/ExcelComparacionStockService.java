package com.example.conteoApp.reporte.infrastructure.excel;

import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import com.example.conteoApp.reporte.domain.ConteoProducto;
import com.example.conteoApp.reporte.domain.FiltroComparacion;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
public class ExcelComparacionStockService {

    public byte[] exportar(String nombreInventario, FiltroComparacion filtro,
                           List<ComparacionStockItem> items) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            CellStyle encabezado = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            encabezado.setFont(bold);

            hojaProductos(workbook, encabezado, nombreInventario, filtro, items);
            hojaConteos(workbook, encabezado, nombreInventario, filtro, items);
            workbook.write(output);
            return output.toByteArray();
        }
    }

    /** Una fila por producto, con el total contado en todas las ubicaciones. */
    private void hojaProductos(XSSFWorkbook workbook, CellStyle encabezado, String nombreInventario,
                               FiltroComparacion filtro, List<ComparacionStockItem> items) {
        List<String> columnas = new ArrayList<>(List.of("Código", "Producto", "Formato", "Lote",
                "Stock inicial", "Cantidad inventariada", "Diferencia", "Estado", "N° de conteos"));
        if (filtro.filtraConteos()) columnas.add("Contado según filtro");
        Sheet sheet = crearHoja(workbook, "Stock vs inventario", encabezado, nombreInventario, filtro, columnas);
        int rowNumber = 3;
        for (ComparacionStockItem item : items) {
            Row row = sheet.createRow(rowNumber++);
            producto(row, item);
            row.createCell(4).setCellValue(item.getStockInicial().doubleValue());
            row.createCell(5).setCellValue(item.getCantidadInventariada().doubleValue());
            row.createCell(6).setCellValue(item.getDiferencia().doubleValue());
            row.createCell(7).setCellValue(item.getEstado());
            row.createCell(8).setCellValue(item.getConteos().size());
            if (filtro.filtraConteos()) {
                row.createCell(9).setCellValue(filtro.conteos(item).stream()
                        .map(ConteoProducto::cantidad).reduce(BigDecimal.ZERO, BigDecimal::add).doubleValue());
            }
        }
        terminarHoja(sheet, rowNumber, columnas.size());
    }

    /** Una fila por conteo: quién contó, cuánto y en qué ubicación. */
    private void hojaConteos(XSSFWorkbook workbook, CellStyle encabezado, String nombreInventario,
                             FiltroComparacion filtro, List<ComparacionStockItem> items) {
        List<String> columnas = List.of("Código", "Producto", "Formato", "Lote",
                "Cantidad contada", "Contado por", "Bodega", "Ubicación");
        Sheet sheet = crearHoja(workbook, "Detalle de conteos", encabezado, nombreInventario, filtro, columnas);
        int rowNumber = 3;
        for (ComparacionStockItem item : items) {
            for (ConteoProducto conteo : filtro.conteos(item)) {
                Row row = sheet.createRow(rowNumber++);
                producto(row, item);
                row.createCell(3).setCellValue(conteo.lote() == null ? "Sin lote" : conteo.lote());
                row.createCell(4).setCellValue(conteo.cantidad().doubleValue());
                row.createCell(5).setCellValue(conteo.usuario());
                row.createCell(6).setCellValue(conteo.bodega());
                row.createCell(7).setCellValue(conteo.ubicacion() == null ? "" : conteo.ubicacion());
            }
        }
        terminarHoja(sheet, rowNumber, columnas.size());
    }

    private Sheet crearHoja(XSSFWorkbook workbook, String nombre, CellStyle encabezado,
                            String nombreInventario, FiltroComparacion filtro, List<String> columnas) {
        Sheet sheet = workbook.createSheet(nombre);
        sheet.createRow(0).createCell(0).setCellValue("Stock inicial vs conteo: " + nombreInventario);
        String filtros = filtro.descripcion();
        sheet.createRow(1).createCell(0).setCellValue(
                filtros.isEmpty() ? "Todos los registros" : "Filtros: " + filtros);
        Row header = sheet.createRow(2);
        for (int i = 0; i < columnas.size(); i++) {
            Cell cell = header.createCell(i);
            cell.setCellValue(columnas.get(i));
            cell.setCellStyle(encabezado);
        }
        return sheet;
    }

    private void producto(Row row, ComparacionStockItem item) {
        row.createCell(0).setCellValue(item.getCodigo());
        row.createCell(1).setCellValue(item.getNombre() == null ? "" : item.getNombre());
        row.createCell(2).setCellValue(item.getFormato() == null ? "" : item.getFormato().name());
        row.createCell(3).setCellValue(item.getLoteVisible());
    }

    private void terminarHoja(Sheet sheet, int rowNumber, int columnas) {
        sheet.createFreezePane(0, 3);
        sheet.setAutoFilter(new CellRangeAddress(2, Math.max(2, rowNumber - 1), 0, columnas - 1));
        // Ancho fijo: calcularlo exige fuentes que un servidor puede no tener.
        for (int i = 0; i < columnas; i++) sheet.setColumnWidth(i, (i == 1 ? 48 : 20) * 256);
    }
}

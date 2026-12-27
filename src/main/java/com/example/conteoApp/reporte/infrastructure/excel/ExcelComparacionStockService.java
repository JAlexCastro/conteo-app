package com.example.conteoApp.reporte.infrastructure.excel;
import com.example.conteoApp.producto.domain.Formato;

import com.example.conteoApp.reporte.domain.ComparacionStockItem;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

@Service
public class ExcelComparacionStockService {

    public byte[] exportar(String nombreInventario,
                           List<ComparacionStockItem> items) throws IOException {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Stock vs inventario");
            Row title = sheet.createRow(0);
            title.createCell(0).setCellValue("Stock actual vs " + nombreInventario);
            Row header = sheet.createRow(2);
            String[] columns = {"Código", "Producto", "Formato", "Lote", "Stock actual", "Cantidad inventariada", "Diferencia", "Estado"};
            CellStyle headerStyle = workbook.createCellStyle();
            Font bold = workbook.createFont();
            bold.setBold(true);
            headerStyle.setFont(bold);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = header.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }
            int rowNumber = 3;
            for (ComparacionStockItem item : items) {
                Row row = sheet.createRow(rowNumber++);
                row.createCell(0).setCellValue(item.getCodigo());
                row.createCell(1).setCellValue(item.getNombre() == null ? "" : item.getNombre());
                row.createCell(2).setCellValue(item.getFormato() == null ? "" : item.getFormato().name());
                row.createCell(3).setCellValue(item.getLoteVisible());
                row.createCell(4).setCellValue(item.getStockActual().doubleValue());
                row.createCell(5).setCellValue(item.getCantidadInventariada().doubleValue());
                row.createCell(6).setCellValue(item.getDiferencia().doubleValue());
                row.createCell(7).setCellValue(item.getEstado());
            }
            sheet.createFreezePane(0, 3);
            sheet.setAutoFilter(new org.apache.poi.ss.util.CellRangeAddress(2, Math.max(2, rowNumber - 1), 0, columns.length - 1));
            for (int i = 0; i < columns.length; i++) sheet.autoSizeColumn(i);
            workbook.write(output);
            return output.toByteArray();
        }
    }
}

package com.example.conteoApp.stock.infrastructure.excel;

import com.example.conteoApp.stock.domain.StockItem;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class ExcelStockServiceTest {

    private final ExcelStockService service = new ExcelStockService();

    @Test
    void importaStockGeneralYNoLaHojaFalsa() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            hoja(workbook, "Stock General - FALSO", 500);
            hoja(workbook, "Stock General", 1000);
            assertCantidad("1000", service.importar(archivo(workbook)));
        }
    }

    @Test
    void lasCantidadesNoDependenDelIdiomaDelEquipo() throws Exception {
        Locale original = Locale.getDefault();
        try {
            for (Locale idioma : List.of(Locale.US, Locale.forLanguageTag("es-CL"))) {
                Locale.setDefault(idioma);
                for (double cantidad : new double[]{396.9, 1000}) {
                    try (XSSFWorkbook workbook = new XSSFWorkbook()) {
                        hoja(workbook, "Stock General", cantidad);
                        assertCantidad(String.valueOf(cantidad), service.importar(archivo(workbook)));
                    }
                }
            }
        } finally {
            Locale.setDefault(original);
        }
    }

    @Test
    void rechazaVariasHojasSinStockGeneral() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            hoja(workbook, "Stock General - FALSO", 500);
            hoja(workbook, "Otra", 500);
            MockMultipartFile archivo = archivo(workbook);
            assertThrows(IllegalArgumentException.class, () -> service.importar(archivo));
        }
    }

    private void assertCantidad(String esperada, List<StockItem> items) {
        assertEquals(1, items.size());
        assertEquals(0, new BigDecimal(esperada).compareTo(items.get(0).getCantidad()));
    }

    private void hoja(XSSFWorkbook workbook, String nombre, double cantidad) {
        Sheet sheet = workbook.createSheet(nombre);
        Row encabezado = sheet.createRow(0);
        String[] columnas = {"CODIGO", "ARTICULO DESCRIPCION", "UNIDAD MEDIDA", "STOCK GRAL."};
        for (int i = 0; i < columnas.length; i++) encabezado.createCell(i).setCellValue(columnas[i]);
        CellStyle miles = workbook.createCellStyle();
        miles.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        Row fila = sheet.createRow(1);
        fila.createCell(0).setCellValue("1709006");
        fila.createCell(1).setCellValue("GIRASOL PEP. 25KG");
        fila.createCell(2).setCellValue("KG");
        fila.createCell(3).setCellValue(cantidad);
        fila.getCell(3).setCellStyle(miles);
    }

    private MockMultipartFile archivo(XSSFWorkbook workbook) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        workbook.write(salida);
        return new MockMultipartFile("archivo", "stock.xlsx", null, salida.toByteArray());
    }
}

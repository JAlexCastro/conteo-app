package com.example.conteoApp.bodega.infrastructure.excel;

import com.example.conteoApp.bodega.application.BodegaService;
import com.example.conteoApp.bodega.domain.Bodega;
import com.example.conteoApp.bodega.domain.Ubicacion;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ExcelRackServiceTest {

    private static final String LISTA = "POSICIONES Y RACK - BODEGA";
    private final BodegaService bodegas = mock(BodegaService.class);
    private final ExcelRackService service = new ExcelRackService(bodegas);

    @Test
    @SuppressWarnings("unchecked")
    void importaLaListaCompletaConRowYPosicionCorrectas() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            fila(workbook.createSheet("Hoja1"), 0, "BODEGA", "RACK", "POSICION", "ROW");
            fila(workbook.getSheet("Hoja1"), 1, "BODEGA CENTRAL", "27", "R3", "06");
            Sheet lista = lista(workbook);
            fila(lista, 2, "BODEGA CENTRAL", "27", "006", "R3");

            assertEquals(1, service.importar(archivo(workbook)));
        }
        ArgumentCaptor<List<Bodega>> captor = ArgumentCaptor.forClass(List.class);
        verify(bodegas).reemplazarTodasLasBodegas(captor.capture());
        Bodega bodega = captor.getValue().get(0);
        Ubicacion ubicacion = bodega.getRacks().get(0).getUbicaciones().get(0);
        assertEquals("BODEGA CENTRAL", bodega.getNombre());
        assertEquals("R3", ubicacion.getFila());
        assertEquals("006", ubicacion.getPosicion());
    }

    @Test
    void indicaLaFilaDuplicadaYNoReemplazaNada() throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook()) {
            Sheet lista = lista(workbook);
            fila(lista, 2, "BODEGA CENTRAL", "28", "003", "P1");
            fila(lista, 3, "BODEGA CENTRAL", "28", "003", "P1");
            MockMultipartFile archivo = archivo(workbook);

            IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                    () -> service.importar(archivo));
            assertTrue(error.getMessage().contains("fila 4"));
        }
        verify(bodegas, never()).reemplazarTodasLasBodegas(any());
    }

    private Sheet lista(XSSFWorkbook workbook) {
        Sheet lista = workbook.createSheet(LISTA);
        fila(lista, 0, "", "BODEGA", "BODEGA CENTRAL");
        fila(lista, 1, "UBICACIÓN", "RACK", "POSICION", "ROW", "¿ETIQUETA?");
        return lista;
    }

    private void fila(Sheet sheet, int numero, String... valores) {
        Row fila = sheet.createRow(numero);
        for (int i = 0; i < valores.length; i++) fila.createCell(i).setCellValue(valores[i]);
    }

    private MockMultipartFile archivo(XSSFWorkbook workbook) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        workbook.write(salida);
        return new MockMultipartFile("archivo", "racks.xlsx", null, salida.toByteArray());
    }
}

package ec.akira.akira_negocios.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

import ec.akira.akira_negocios.error.BusinessException;
import ec.akira.akira_negocios.util.TabularFileReader.Table;

class TabularFileReaderTest {

    @Test
    void readsSemicolonCsvWithQuotesAndAccentedHeaders() {
        String csv = "﻿Código de barras;Nombre;Precio Venta\r\n"
                + "786100;\"Galletas; surtidas \"\"grandes\"\"\";1,50\r\n"
                + ";;\r\n"
                + "786200;Agua;0.40";
        Table table = TabularFileReader.read("productos.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertThat(table.headers()).containsExactly("codigodebarras", "nombre", "precioventa");
        assertThat(table.rows()).hasSize(2);
        assertThat(table.rows().get(0).get("nombre")).isEqualTo("Galletas; surtidas \"grandes\"");
        assertThat(table.rows().get(0).get("precioventa")).isEqualTo("1,50");
        assertThat(table.rows().get(1).number()).isEqualTo(4);
    }

    @Test
    void detectsSemicolonWhenHeaderIsNotOnFirstLine() {
        String csv = "\r\n\r\nnombre;categoria;precio_venta\r\nLeche, entera;Lacteos;1.05\r\n";
        Table table = TabularFileReader.read("productos.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertThat(table.headers()).containsExactly("nombre", "categoria", "precioventa");
        assertThat(table.rows().get(0).get("nombre")).isEqualTo("Leche, entera");
        assertThat(table.rows().get(0).number()).isEqualTo(4);
    }

    @Test
    void fallsBackToWindows1252() {
        byte[] bytes = "nombre,categoria\nCafé,Bebidas\n".getBytes(Charset.forName("windows-1252"));
        Table table = TabularFileReader.read("p.csv", bytes);
        assertThat(table.rows().get(0).get("nombre")).isEqualTo("Café");
    }

    @Test
    void readsExcelKeepingLongBarcodesAndDates() throws Exception {
        byte[] bytes;
        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet();
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("codigo_barras");
            header.createCell(1).setCellValue("precio_venta");
            header.createCell(2).setCellValue("fecha_vencimiento");
            Row row = sheet.createRow(1);
            row.createCell(0).setCellValue(7861234500011d);
            row.createCell(1).setCellValue(1.15);
            CellStyle dateStyle = wb.createCellStyle();
            dateStyle.setDataFormat(wb.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));
            row.createCell(2).setCellValue(java.time.LocalDate.of(2027, 3, 31));
            row.getCell(2).setCellStyle(dateStyle);
            wb.write(out);
            bytes = out.toByteArray();
        }
        Table table = TabularFileReader.read("productos.xlsx", bytes);
        assertThat(table.rows().get(0).get("codigobarras")).isEqualTo("7861234500011");
        assertThat(table.rows().get(0).get("precioventa")).isEqualTo("1.15");
        assertThat(table.rows().get(0).get("fechavencimiento")).isEqualTo("2027-03-31");
    }

    @Test
    void rejectsUnsupportedAndEmptyFiles() {
        assertThatThrownBy(() -> TabularFileReader.read("x.pdf", new byte[] { 1, 2 }))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> TabularFileReader.read("x.csv", new byte[0]))
                .isInstanceOf(BusinessException.class);
    }
}

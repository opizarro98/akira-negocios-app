package ec.akira.akira_negocios.util;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.CellValue;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.FormulaEvaluator;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import ec.akira.akira_negocios.error.BusinessException;

/**
 * Lee una tabla desde un archivo CSV o Excel (.xlsx o .xls). La primera fila con datos es
 * la cabecera. Cada fila se devuelve como un mapa cabecera normalizada -> texto.
 *
 * <p>CSV: separador "," o ";" (Excel en espanol guarda con ";"), detectado en la cabecera;
 * codificacion UTF-8 o, si no lo es, Windows-1252 (la de Excel en Windows).
 * Excel: se lee la primera hoja; las fechas salen como yyyy-MM-dd y los numeros sin notacion
 * cientifica, para que los codigos de barras numericos no se deformen.
 */
public final class TabularFileReader {

    public static final int MAX_ROWS = 5000;

    /** Una fila de datos. number es el numero de fila que ve el usuario en su hoja. */
    public record SheetRow(int number, Map<String, String> values) {

        public String get(String header) {
            String v = values.get(header);
            return v == null || v.isBlank() ? null : v.trim();
        }
    }

    /** headers: cabeceras normalizadas en el orden del archivo. */
    public record Table(List<String> headers, List<SheetRow> rows) {
    }

    private TabularFileReader() {
    }

    public static Table read(String filename, byte[] content) {
        if (content == null || content.length == 0) {
            throw new BusinessException("El archivo esta vacio");
        }
        String name = filename == null ? "" : filename.toLowerCase(Locale.ROOT);
        boolean excel = name.endsWith(".xlsx") || name.endsWith(".xls") || isOfficeFile(content);
        if (!excel && !(name.endsWith(".csv") || name.endsWith(".txt") || name.isEmpty())) {
            throw new BusinessException("Formato no soportado. Use un archivo .csv, .xlsx o .xls");
        }
        List<List<String>> cells = excel ? readExcel(content) : readCsv(content);
        return toTable(cells);
    }

    /** Minusculas, sin tildes, sin espacios ni signos: "Código de barras" -> "codigodebarras". */
    public static String normalizeHeader(String header) {
        if (header == null) {
            return "";
        }
        String plain = Normalizer.normalize(header, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return plain.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
    }

    private static Table toTable(List<List<String>> cells) {
        int headerIndex = -1;
        for (int i = 0; i < cells.size(); i++) {
            if (!isBlank(cells.get(i))) {
                headerIndex = i;
                break;
            }
        }
        if (headerIndex < 0) {
            throw new BusinessException("El archivo no tiene datos");
        }
        List<String> headers = cells.get(headerIndex).stream().map(TabularFileReader::normalizeHeader).toList();

        List<SheetRow> rows = new ArrayList<>();
        for (int i = headerIndex + 1; i < cells.size(); i++) {
            List<String> line = cells.get(i);
            if (isBlank(line)) {
                continue;
            }
            if (rows.size() >= MAX_ROWS) {
                throw new BusinessException("El archivo supera el maximo de " + MAX_ROWS
                        + " filas. Dividalo en varios archivos");
            }
            Map<String, String> values = new LinkedHashMap<>();
            for (int c = 0; c < headers.size(); c++) {
                String header = headers.get(c);
                if (!header.isEmpty() && !values.containsKey(header)) {
                    values.put(header, c < line.size() ? line.get(c) : null);
                }
            }
            rows.add(new SheetRow(i + 1, values));
        }
        return new Table(headers, rows);
    }

    private static boolean isBlank(List<String> line) {
        return line.stream().allMatch(v -> v == null || v.isBlank());
    }

    private static boolean isOfficeFile(byte[] b) {
        boolean zip = b.length > 3 && b[0] == 'P' && b[1] == 'K' && b[2] == 3 && b[3] == 4;
        boolean ole = b.length > 3 && (b[0] & 0xFF) == 0xD0 && (b[1] & 0xFF) == 0xCF && (b[2] & 0xFF) == 0x11
                && (b[3] & 0xFF) == 0xE0;
        return zip || ole;
    }

    // ---- Excel ----

    private static List<List<String>> readExcel(byte[] content) {
        try (Workbook workbook = WorkbookFactory.create(new ByteArrayInputStream(content))) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new BusinessException("El archivo no tiene hojas");
            }
            Sheet sheet = workbook.getSheetAt(0);
            FormulaEvaluator evaluator = workbook.getCreationHelper().createFormulaEvaluator();
            List<List<String>> result = new ArrayList<>();
            int last = sheet.getLastRowNum();
            if (last > MAX_ROWS + 50) {
                // Evita recorrer hojas enormes; la cuenta exacta se hace en toTable.
                last = MAX_ROWS + 50;
            }
            for (int r = 0; r <= last; r++) {
                Row row = sheet.getRow(r);
                List<String> line = new ArrayList<>();
                if (row != null) {
                    for (int c = 0; c < Math.max(row.getLastCellNum(), 0); c++) {
                        line.add(cellText(row.getCell(c), evaluator));
                    }
                }
                result.add(line);
            }
            return result;
        } catch (IOException | RuntimeException e) {
            if (e instanceof BusinessException be) {
                throw be;
            }
            throw new BusinessException("No se pudo leer el archivo de Excel. Verifique que no este danado "
                    + "ni protegido con contrasena");
        }
    }

    private static String cellText(Cell cell, FormulaEvaluator evaluator) {
        if (cell == null) {
            return null;
        }
        CellType type = cell.getCellType();
        if (type == CellType.FORMULA) {
            CellValue value = evaluator.evaluate(cell);
            return switch (value.getCellType()) {
                case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                        ? DateUtil.getLocalDateTime(value.getNumberValue()).toLocalDate().toString()
                        : plainNumber(value.getNumberValue());
                case STRING -> value.getStringValue();
                case BOOLEAN -> String.valueOf(value.getBooleanValue());
                default -> null;
            };
        }
        return switch (type) {
            case STRING -> cell.getStringCellValue();
            case NUMERIC -> DateUtil.isCellDateFormatted(cell)
                    ? cell.getLocalDateTimeCellValue().toLocalDate().toString()
                    : plainNumber(cell.getNumericCellValue());
            case BOOLEAN -> String.valueOf(cell.getBooleanCellValue());
            default -> null;
        };
    }

    private static String plainNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // ---- CSV ----

    private static List<List<String>> readCsv(byte[] content) {
        String text = decode(content);
        if (!text.isEmpty() && text.charAt(0) == '﻿') {
            text = text.substring(1);
        }
        char delimiter = detectDelimiter(text);
        List<List<String>> result = new ArrayList<>();
        List<String> line = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (quoted) {
                if (ch == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        quoted = false;
                    }
                } else {
                    field.append(ch);
                }
            } else if (ch == '"' && field.isEmpty()) {
                quoted = true;
            } else if (ch == delimiter) {
                line.add(field.toString());
                field.setLength(0);
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') {
                    i++;
                }
                line.add(field.toString());
                field.setLength(0);
                result.add(line);
                line = new ArrayList<>();
                if (result.size() > MAX_ROWS + 50) {
                    break;
                }
            } else {
                field.append(ch);
            }
        }
        if (!field.isEmpty() || !line.isEmpty()) {
            line.add(field.toString());
            result.add(line);
        }
        return result;
    }

    private static String decode(byte[] content) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(content)).toString();
        } catch (CharacterCodingException e) {
            return new String(content, Charset.forName("windows-1252"));
        }
    }

    /**
     * El separador mas frecuente en la primera linea con contenido (la cabecera), fuera de
     * comillas. Se saltan las lineas en blanco iniciales, igual que en toTable.
     */
    private static char detectDelimiter(String text) {
        int semicolons = 0;
        int commas = 0;
        int tabs = 0;
        boolean quoted = false;
        boolean content = false;
        for (int i = 0; i < text.length(); i++) {
            char ch = text.charAt(i);
            if (ch == '"') {
                quoted = !quoted;
                content = true;
            } else if (!quoted) {
                if (ch == '\n' || ch == '\r') {
                    if (content) {
                        break;
                    }
                    continue;
                }
                if (!Character.isWhitespace(ch) || ch == '\t') {
                    content = true;
                }
                switch (ch) {
                    case ';' -> semicolons++;
                    case ',' -> commas++;
                    case '\t' -> tabs++;
                    default -> {
                    }
                }
            }
        }
        if (tabs > semicolons && tabs > commas) {
            return '\t';
        }
        return semicolons >= commas && semicolons > 0 ? ';' : ',';
    }
}

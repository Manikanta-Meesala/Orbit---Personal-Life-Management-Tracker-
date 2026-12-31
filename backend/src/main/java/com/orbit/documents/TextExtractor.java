package com.orbit.documents;

import com.orbit.common.exception.ApiException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Extracts plain text or tabular rows from PDF, DOCX, XLSX, CSV, Markdown, and TXT files.
 * Works completely offline with zero paid AI APIs.
 */
@Component
public class TextExtractor {

    public record ExtractedContent(String text, List<List<String>> rows, boolean tabular) {}

    public ExtractedContent extract(String filename, byte[] bytes) {
        String ext = extensionOf(filename);
        return switch (ext) {
            case "pdf" -> new ExtractedContent(extractPdf(bytes), List.of(), false);
            case "docx" -> new ExtractedContent(extractDocx(bytes), List.of(), false);
            case "xlsx", "xls" -> new ExtractedContent("", extractSpreadsheet(bytes), true);
            case "csv" -> new ExtractedContent("", extractCsv(bytes), true);
            case "md", "markdown", "txt" -> new ExtractedContent(new String(bytes, StandardCharsets.UTF_8), List.of(), false);
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_FILE_TYPE",
                    "Supported formats: PDF, DOCX, XLSX, CSV, Markdown (.md), and TXT.");
        };
    }

    private String extractPdf(byte[] bytes) {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "PDF_PARSE_ERROR", "Could not read text from PDF file.");
        }
    }

    private String extractDocx(byte[] bytes) {
        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes))) {
            StringBuilder sb = new StringBuilder();
            for (XWPFParagraph p : doc.getParagraphs()) {
                String text = p.getText();
                if (text != null && !text.isBlank()) {
                    String style = p.getStyle() != null ? p.getStyle().toLowerCase(Locale.ROOT) : "";
                    if (style.contains("heading1") || style.equals("title")) {
                        sb.append("# ").append(text.trim()).append('\n');
                    } else if (style.contains("heading2")) {
                        sb.append("## ").append(text.trim()).append('\n');
                    } else if (style.contains("heading3")) {
                        sb.append("### ").append(text.trim()).append('\n');
                    } else {
                        sb.append(text.trim()).append('\n');
                    }
                }
            }
            return sb.toString();
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "DOCX_PARSE_ERROR", "Could not read text from DOCX file.");
        }
    }

    private List<List<String>> extractSpreadsheet(byte[] bytes) {
        try (Workbook wb = WorkbookFactory.create(new ByteArrayInputStream(bytes))) {
            DataFormatter formatter = new DataFormatter();
            List<List<String>> result = new ArrayList<>();
            if (wb.getNumberOfSheets() == 0) return result;
            Sheet sheet = wb.getSheetAt(0);
            for (Row row : sheet) {
                List<String> cells = new ArrayList<>();
                boolean hasValue = false;
                for (int i = 0; i < row.getLastCellNum(); i++) {
                    Cell cell = row.getCell(i);
                    String val = cell != null ? formatter.formatCellValue(cell).trim() : "";
                    if (!val.isEmpty()) hasValue = true;
                    cells.add(val);
                }
                if (hasValue) result.add(cells);
            }
            return result;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "XLSX_PARSE_ERROR", "Could not read rows from spreadsheet.");
        }
    }

    private List<List<String>> extractCsv(byte[] bytes) {
        String content = new String(bytes, StandardCharsets.UTF_8);
        try (com.opencsv.CSVReader reader = new com.opencsv.CSVReader(new java.io.StringReader(content))) {
            List<List<String>> rows = new ArrayList<>();
            String[] line;
            while ((line = reader.readNext()) != null) {
                List<String> row = new ArrayList<>();
                boolean hasValue = false;
                for (String cell : line) {
                    String trimmed = cell != null ? cell.trim() : "";
                    if (!trimmed.isEmpty()) hasValue = true;
                    row.add(trimmed);
                }
                if (hasValue) rows.add(row);
            }
            return rows;
        } catch (Exception ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "CSV_PARSE_ERROR", "Could not parse CSV file.");
        }
    }

    public static String extensionOf(String filename) {
        if (filename == null) return "";
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return "";
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}


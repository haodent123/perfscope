package org.jeecg.modules.loadcalc.service;

import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.enums.CargoType;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

@Slf4j
@Service
public class CargoImportService {

    public List<Cargo> parseExcel(MultipartFile file) throws Exception {
        List<Cargo> cargos = new ArrayList<>();
        try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;
                Cargo cargo = parseRow(row);
                if (cargo != null) cargos.add(cargo);
            }
        }
        return cargos;
    }

    public List<Cargo> parseCsv(MultipartFile file) throws Exception {
        List<Cargo> cargos = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                if (first) { first = false; continue; }
                String[] cols = line.split(",");
                Cargo cargo = parseCsvRow(cols);
                if (cargo != null) cargos.add(cargo);
            }
        }
        return cargos;
    }

    private Cargo parseRow(Row row) {
        try {
            String name = getStringCellValue(row.getCell(0));
            String typeStr = getStringCellValue(row.getCell(1));
            Double length = getNumericCellValue(row.getCell(2));
            Double width = getNumericCellValue(row.getCell(3));
            Double height = getNumericCellValue(row.getCell(4));
            Double diameter = getNumericCellValue(row.getCell(5));
            Double qty = getNumericCellValue(row.getCell(6));
            Double weight = getNumericCellValue(row.getCell(7));
            String color = getStringCellValue(row.getCell(8));

            if (name == null || name.isBlank()) return null;

            CargoType type = "cylinder".equalsIgnoreCase(typeStr) ? CargoType.CYLINDRIC : CargoType.BOX;

            return Cargo.builder()
                    .name(name)
                    .cargoType(type)
                    .length(length)
                    .width(width)
                    .height(height)
                    .diameter(diameter)
                    .quantity(qty != null ? qty.intValue() : 1)
                    .weightPerPiece(weight)
                    .color(color != null ? color : "#4A90D9")
                    .build();
        } catch (Exception e) {
            log.warn("Failed to parse row {}: {}", row.getRowNum(), e.getMessage());
            return null;
        }
    }

    private Cargo parseCsvRow(String[] cols) {
        try {
            if (cols.length < 6) return null;
            String name = cols[0].trim();
            String typeStr = cols.length > 1 ? cols[1].trim() : "box";
            Double length = parseDouble(cols.length > 2 ? cols[2] : null);
            Double width = parseDouble(cols.length > 3 ? cols[3] : null);
            Double height = parseDouble(cols.length > 4 ? cols[4] : null);
            Double diameter = parseDouble(cols.length > 5 ? cols[5] : null);
            Double qty = parseDouble(cols.length > 6 ? cols[6] : null);
            Double weight = parseDouble(cols.length > 7 ? cols[7] : null);
            String color = cols.length > 8 ? cols[8].trim() : "#4A90D9";

            if (name.isBlank()) return null;
            CargoType type = "cylinder".equalsIgnoreCase(typeStr) ? CargoType.CYLINDRIC : CargoType.BOX;

            return Cargo.builder()
                    .name(name)
                    .cargoType(type)
                    .length(length)
                    .width(width)
                    .height(height)
                    .diameter(diameter)
                    .quantity(qty != null ? qty.intValue() : 1)
                    .weightPerPiece(weight)
                    .color(color)
                    .build();
        } catch (Exception e) {
            return null;
        }
    }

    private String getStringCellValue(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue().trim();
            case NUMERIC: return String.valueOf((int) cell.getNumericCellValue());
            default: return null;
        }
    }

    private Double getNumericCellValue(Cell cell) {
        if (cell == null) return null;
        switch (cell.getCellType()) {
            case NUMERIC: return cell.getNumericCellValue();
            case STRING: return parseDouble(cell.getStringCellValue());
            default: return null;
        }
    }

    private Double parseDouble(String val) {
        if (val == null || val.trim().isEmpty()) return null;
        try {
            return Double.parseDouble(val.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}

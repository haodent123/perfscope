package org.jeecg.modules.loadcalc.util;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class PdfCargoExtractor {

    private static final Pattern DIMENSION_PATTERN = Pattern.compile(
        "(\\d+)\\s*[xX]\\s*(\\d+)\\s*[xX]\\s*(\\d+)"
    );
    private static final Pattern WEIGHT_PATTERN = Pattern.compile(
        "([\\d,]+\\.\\d+)\\s+([\\d,]+\\.\\d+)\\s*$"
    );
    private static final Pattern HS_CODE_PATTERN = Pattern.compile("(\\d{8,10})");
    private static final Pattern QTY_PATTERN = Pattern.compile(
        "^(\\d+)\\s*(EA|SET|PCS)\\s+(\\w+)"
    );

    public List<ImportItem> extract(MultipartFile file) throws IOException {
        List<ImportItem> items = new ArrayList<>();
        try (RandomAccessReadBuffer buffer = new RandomAccessReadBuffer(file.getInputStream());
             PDDocument doc = Loader.loadPDF(buffer)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(doc);
            items = parseText(text);
        }
        return items;
    }

    private List<ImportItem> parseText(String text) {
        List<ImportItem> items = new ArrayList<>();
        String[] lines = text.split("\\r?\\n");

        for (String line : lines) {
            line = line.trim();
            // Each data row starts with "X OF Y"
            if (line.matches("\\d+\\s+OF\\s+\\d+.*")) {
                ImportItem item = parseSingleLine(line);
                if (item != null && item.name != null) {
                    items.add(item);
                }
            }
        }
        return items;
    }

    private ImportItem parseSingleLine(String line) {
        ImportItem item = new ImportItem();

        // 1. Find dimensions: "227 x 227 x 176" (reliable anchor)
        Matcher dimMatcher = DIMENSION_PATTERN.matcher(line);
        if (!dimMatcher.find()) {
            return item;
        }
        item.length = parseDimension(dimMatcher.group(1));
        item.width = parseDimension(dimMatcher.group(2));
        item.height = parseDimension(dimMatcher.group(3));

        // 2. Text before dimensions
        String beforeDim = line.substring(0, dimMatcher.start()).trim();

        // 3. Extract two weights (net + gross) immediately before dimensions
        Matcher weightMatcher = WEIGHT_PATTERN.matcher(beforeDim);
        if (weightMatcher.find()) {
            item.netWeight = parseDimension(weightMatcher.group(1));
            item.grossWeight = parseDimension(weightMatcher.group(2));
            beforeDim = beforeDim.substring(0, weightMatcher.start()).trim();
        }

        // 4. Remove the leading "X OF Y" prefix from beforeDim
        String afterPkgNo = beforeDim.replaceFirst("^\\d+\\s+OF\\s+\\d+\\s*", "").trim();

        // 5. Extract HS Code (8-10 digits)
        Matcher hsMatcher = HS_CODE_PATTERN.matcher(afterPkgNo);
        if (!hsMatcher.find()) {
            // Fallback: use everything as name if no HS code found
            String[] parts = afterPkgNo.split("\\s+", 2);
            if (parts.length >= 1) item.code = parts[0];
            if (parts.length >= 2) item.name = parts[1];
            else item.name = item.code;
            return item;
        }
        item.hsCode = hsMatcher.group(1);

        String beforeHS = afterPkgNo.substring(0, hsMatcher.start()).trim();
        String afterHS = afterPkgNo.substring(hsMatcher.end()).trim();

        // 6. Parse quantity + packing type from afterHS
        // e.g. "1EA CRATE" or "1 EA CRATE"
        Matcher qtyMatcher = QTY_PATTERN.matcher(afterHS);
        if (qtyMatcher.find()) {
            item.quantity = Integer.parseInt(qtyMatcher.group(1));
        }

        // 7. Parse item code + description from beforeHS
        // Item code is the first token, rest is description
        String[] parts = beforeHS.split("\\s+", 2);
        if (parts.length >= 1) {
            item.code = parts[0];
        }
        if (parts.length >= 2) {
            item.name = parts[1];
        } else {
            item.name = item.code;
        }

        return item;
    }

    private Double parseDimension(String val) {
        String clean = val.replace(",", "");
        return Double.parseDouble(clean);
    }

    public static class ImportItem {
        public String code;
        public String name;
        public Integer quantity;
        public Double netWeight;    // kg
        public Double grossWeight;  // kg
        public Double length;       // cm
        public Double width;        // cm
        public Double height;       // cm
        public String hsCode;
    }
}

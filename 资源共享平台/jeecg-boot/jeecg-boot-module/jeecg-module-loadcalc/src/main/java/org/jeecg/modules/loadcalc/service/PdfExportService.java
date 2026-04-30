package org.jeecg.modules.loadcalc.service;

import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import org.jeecg.modules.loadcalc.dto.LoadingResultResponse;
import org.jeecg.modules.loadcalc.dto.PlacedCargoResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PdfExportService {

    public byte[] generateLoadingReport(LoadingResultResponse result) {
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            PdfWriter writer = new PdfWriter(baos);
            PdfDocument pdf = new PdfDocument(writer);
            Document document = new Document(pdf);

            document.add(new Paragraph("Pier2Pier 3D Load Calculator Report")
                    .setFontSize(20)
                    .setBold()
                    .setTextAlignment(TextAlignment.CENTER));

            document.add(new Paragraph("Reference: " + (result.getReferenceNo() != null ? result.getReferenceNo() : "N/A"))
                    .setFontSize(12));

            document.add(new Paragraph("\nLoading Summary").setBold().setFontSize(14));

            Table summaryTable = new Table(2);
            summaryTable.addCell(new Cell().add(new Paragraph("Total Pieces")));
            summaryTable.addCell(new Cell().add(new Paragraph(String.valueOf(result.getTotalPieces()))));
            summaryTable.addCell(new Cell().add(new Paragraph("Total Weight (kg)")));
            summaryTable.addCell(new Cell().add(new Paragraph(String.format("%.2f", result.getTotalWeightKg() != null ? result.getTotalWeightKg() : 0))));
            summaryTable.addCell(new Cell().add(new Paragraph("Total Volume (CBM)")));
            summaryTable.addCell(new Cell().add(new Paragraph(String.format("%.4f", result.getTotalVolumeCbm() != null ? result.getTotalVolumeCbm() : 0))));
            summaryTable.addCell(new Cell().add(new Paragraph("Space Utilization")));
            summaryTable.addCell(new Cell().add(new Paragraph(String.format("%.3f%%", result.getSpaceUtilizationPct() != null ? result.getSpaceUtilizationPct() : 0))));
            summaryTable.addCell(new Cell().add(new Paragraph("Weight Utilization")));
            summaryTable.addCell(new Cell().add(new Paragraph(String.format("%.3f%%", result.getWeightUtilizationPct() != null ? result.getWeightUtilizationPct() : 0))));
            document.add(summaryTable);

            document.add(new Paragraph("\nCargo Placement List").setBold().setFontSize(14));

            List<PlacedCargoResponse> placed = result.getPlacedCargos();
            if (placed != null && !placed.isEmpty()) {
                Table cargoTable = new Table(7);
                cargoTable.addCell(new Cell().add(new Paragraph("No.").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("Cargo").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("Piece").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("X (cm)").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("Y (cm)").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("Z (cm)").setBold()));
                cargoTable.addCell(new Cell().add(new Paragraph("Weight (kg)").setBold()));

                int no = 1;
                for (PlacedCargoResponse p : placed) {
                    cargoTable.addCell(new Cell().add(new Paragraph(String.valueOf(no++))));
                    cargoTable.addCell(new Cell().add(new Paragraph(p.getCargoName() != null ? p.getCargoName() : "")));
                    cargoTable.addCell(new Cell().add(new Paragraph(String.valueOf(p.getPieceNo() != null ? p.getPieceNo() : ""))));
                    cargoTable.addCell(new Cell().add(new Paragraph(String.format("%.1f", p.getPosX() != null ? p.getPosX() : 0))));
                    cargoTable.addCell(new Cell().add(new Paragraph(String.format("%.1f", p.getPosY() != null ? p.getPosY() : 0))));
                    cargoTable.addCell(new Cell().add(new Paragraph(String.format("%.1f", p.getPosZ() != null ? p.getPosZ() : 0))));
                    cargoTable.addCell(new Cell().add(new Paragraph(String.format("%.2f", p.getWeight() != null ? p.getWeight() : 0))));
                }
                document.add(cargoTable);
            } else {
                document.add(new Paragraph("No cargo placement data available."));
            }

            document.close();
            return baos.toByteArray();
        } catch (Exception e) {
            log.error("PDF generation failed", e);
            throw new RuntimeException("Failed to generate PDF", e);
        }
    }
}

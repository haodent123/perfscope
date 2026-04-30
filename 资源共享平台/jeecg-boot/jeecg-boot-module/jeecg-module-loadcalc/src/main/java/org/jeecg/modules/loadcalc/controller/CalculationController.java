package org.jeecg.modules.loadcalc.controller;

import org.jeecg.modules.loadcalc.dto.*;
import org.jeecg.modules.loadcalc.entity.Cargo;
import org.jeecg.modules.loadcalc.enums.CargoType;
import org.jeecg.modules.loadcalc.service.CalculationService;
import org.jeecg.modules.loadcalc.service.CargoImportService;
import org.jeecg.modules.loadcalc.service.PdfExportService;
import org.jeecg.modules.loadcalc.util.PdfCargoExtractor;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/loadcalc/calculations")
@RequiredArgsConstructor
public class CalculationController {

    private final CalculationService calculationService;
    private final PdfExportService pdfExportService;
    private final CargoImportService cargoImportService;
    private final PdfCargoExtractor pdfCargoExtractor;

    // =================== Calculation ===================

    @PostMapping
    public ResponseEntity<ApiResponse<CalculationResponse>> createCalculation(
            @Valid @RequestBody CreateCalculationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.createCalculation(request)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CalculationResponse>> getCalculation(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getCalculation(id)));
    }

    @GetMapping("/reference/{referenceNo}")
    public ResponseEntity<ApiResponse<CalculationResponse>> getByReference(@PathVariable String referenceNo) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getCalculationByReference(referenceNo)));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CalculationResponse>>> listCalculations() {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.listCalculations()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCalculation(@PathVariable String id) {
        calculationService.deleteCalculation(id);
        return ResponseEntity.ok(ApiResponse.ok("Deleted", null));
    }

    // =================== Cargo ===================

    @GetMapping("/{id}/cargos")
    public ResponseEntity<ApiResponse<List<CargoResponse>>> getCargos(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getCargos(id)));
    }

    @PostMapping("/{id}/cargos")
    public ResponseEntity<ApiResponse<CargoResponse>> addCargo(
            @PathVariable String id, @Valid @RequestBody CargoRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.addCargo(id, request)));
    }

    @PutMapping("/{id}/cargos/{cargoId}")
    public ResponseEntity<ApiResponse<CargoResponse>> updateCargo(
            @PathVariable String id, @PathVariable String cargoId, @Valid @RequestBody CargoRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.updateCargo(id, cargoId, request)));
    }

    @DeleteMapping("/{id}/cargos/{cargoId}")
    public ResponseEntity<ApiResponse<Void>> deleteCargo(@PathVariable String id, @PathVariable String cargoId) {
        calculationService.deleteCargo(id, cargoId);
        return ResponseEntity.ok(ApiResponse.ok("Deleted", null));
    }

    @PostMapping("/{id}/cargos/bulk-delete")
    public ResponseEntity<ApiResponse<Void>> bulkDeleteCargos(
            @PathVariable String id, @RequestBody List<String> cargoIds) {
        calculationService.bulkDeleteCargos(id, cargoIds);
        return ResponseEntity.ok(ApiResponse.ok("Deleted", null));
    }

    @PostMapping("/{id}/cargos/import")
    public ResponseEntity<ApiResponse<List<CargoResponse>>> importCargos(
            @PathVariable String id, @RequestBody ImportDataRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.importCargos(id, request)));
    }

    @PostMapping(value = "/{id}/cargos/import-file", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<List<CargoResponse>>> importCargosFromFile(
            @PathVariable String id,
            @RequestParam("file") MultipartFile file) throws Exception {
        ImportDataRequest request = new ImportDataRequest();
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename() : "";
        if (filename.endsWith(".pdf")) {
            List<PdfCargoExtractor.ImportItem> pdfItems = pdfCargoExtractor.extract(file);
            request.setItems(pdfItems.stream().map(pdfItem -> {
                ImportDataRequest.ImportCargoItem item = new ImportDataRequest.ImportCargoItem();
                item.setName(pdfItem.name);
                item.setCargoType(CargoType.BOX);
                item.setLength(pdfItem.length);
                item.setWidth(pdfItem.width);
                item.setHeight(pdfItem.height);
                item.setQuantity(pdfItem.quantity);
                item.setWeightPerPiece(pdfItem.netWeight);
                return item;
            }).toList());
        } else {
            List<Cargo> cargos;
            if (filename.endsWith(".csv")) {
                cargos = cargoImportService.parseCsv(file);
            } else {
                cargos = cargoImportService.parseExcel(file);
            }
            request.setItems(cargos.stream().map(c -> {
                ImportDataRequest.ImportCargoItem item = new ImportDataRequest.ImportCargoItem();
                item.setName(c.getName());
                item.setCargoType(c.getCargoType());
                item.setLength(c.getLength());
                item.setWidth(c.getWidth());
                item.setHeight(c.getHeight());
                item.setDiameter(c.getDiameter());
                item.setQuantity(c.getQuantity());
                item.setWeightPerPiece(c.getWeightPerPiece());
                item.setColor(c.getColor());
                return item;
            }).toList());
        }
        return ResponseEntity.ok(ApiResponse.ok(calculationService.importCargos(id, request)));
    }

    @PostMapping("/{id}/cargos/convert-units")
    public ResponseEntity<ApiResponse<List<CargoResponse>>> convertUnits(
            @PathVariable String id, @Valid @RequestBody UnitConvertRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.convertUnits(id, request)));
    }

    @PostMapping("/{id}/cargos/sort-by-name")
    public ResponseEntity<ApiResponse<List<CargoResponse>>> sortByName(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.sortCargosByName(id)));
    }

    // =================== Loading Mode ===================

    @PostMapping("/{id}/loading-mode")
    public ResponseEntity<ApiResponse<CalculationResponse>> setLoadingMode(
            @PathVariable String id, @Valid @RequestBody LoadingModeRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.setLoadingMode(id, request)));
    }

    // =================== Pallet Config ===================

    @GetMapping("/{id}/pallet-config")
    public ResponseEntity<ApiResponse<PalletConfigResponse>> getPalletConfig(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getPalletConfig(id)));
    }

    @PostMapping("/{id}/pallet-config")
    public ResponseEntity<ApiResponse<PalletConfigResponse>> savePalletConfig(
            @PathVariable String id, @Valid @RequestBody PalletConfigRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.savePalletConfig(id, request)));
    }

    // =================== Equipment ===================

    @GetMapping("/{id}/equipments")
    public ResponseEntity<ApiResponse<List<EquipmentResponse>>> getEquipments(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getEquipments(id)));
    }

    @PostMapping("/{id}/equipments")
    public ResponseEntity<ApiResponse<EquipmentResponse>> addEquipment(
            @PathVariable String id, @Valid @RequestBody EquipmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.addEquipment(id, request)));
    }

    @PutMapping("/{id}/equipments/{equipmentId}")
    public ResponseEntity<ApiResponse<EquipmentResponse>> updateEquipment(
            @PathVariable String id, @PathVariable String equipmentId, @Valid @RequestBody EquipmentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.updateEquipment(id, equipmentId, request)));
    }

    @DeleteMapping("/{id}/equipments/{equipmentId}")
    public ResponseEntity<ApiResponse<Void>> deleteEquipment(@PathVariable String id, @PathVariable String equipmentId) {
        calculationService.deleteEquipment(id, equipmentId);
        return ResponseEntity.ok(ApiResponse.ok("Deleted", null));
    }

    // =================== Packing Rules ===================

    @GetMapping("/{id}/packing-rules")
    public ResponseEntity<ApiResponse<List<PackingRuleResponse>>> getPackingRules(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getPackingRules(id)));
    }

    @PostMapping("/{id}/packing-rules")
    public ResponseEntity<ApiResponse<PackingRuleResponse>> savePackingRule(
            @PathVariable String id, @Valid @RequestBody PackingRuleRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.savePackingRule(id, request)));
    }

    @PostMapping("/{id}/packing-rules/bulk")
    public ResponseEntity<ApiResponse<List<PackingRuleResponse>>> bulkSetPackingRules(
            @PathVariable String id, @Valid @RequestBody List<PackingRuleRequest> requests) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.bulkSetPackingRules(id, requests)));
    }

    // =================== Loading Calculation ===================

    @PostMapping("/{id}/calculate-loading")
    public ResponseEntity<ApiResponse<List<LoadingResultResponse>>> calculateLoading(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.calculateLoading(id)));
    }

    @GetMapping("/{id}/loading-result")
    public ResponseEntity<ApiResponse<LoadingResultResponse>> getLoadingResult(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getLoadingResult(id)));
    }

    @GetMapping("/{id}/loading-results")
    public ResponseEntity<ApiResponse<List<LoadingResultResponse>>> getAllLoadingResults(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getAllLoadingResults(id)));
    }

    @GetMapping("/share/{token}")
    public ResponseEntity<ApiResponse<LoadingResultResponse>> getSharedResult(@PathVariable String token) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getLoadingResultByShareToken(token)));
    }

    @GetMapping("/{id}/share-url")
    public ResponseEntity<ApiResponse<java.util.Map<String, String>>> getShareUrl(@PathVariable String id) {
        LoadingResultResponse result = calculationService.getLoadingResult(id);
        String shareUrl = result.getShareUrl();
        if (shareUrl == null) {
            shareUrl = "/api/calculations/share/" + result.getShareToken();
        }
        java.util.Map<String, String> map = new java.util.HashMap<>();
        map.put("shareUrl", shareUrl);
        map.put("shareToken", result.getShareToken());
        return ResponseEntity.ok(ApiResponse.ok(map));
    }

    @GetMapping("/{id}/loading-result/pdf")
    public ResponseEntity<byte[]> exportPdf(@PathVariable String id) {
        LoadingResultResponse result = calculationService.getLoadingResult(id);
        byte[] pdf = pdfExportService.generateLoadingReport(result);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=loading-report-" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    // =================== Price Calculation ===================

    @PostMapping("/{id}/calculate-price")
    public ResponseEntity<ApiResponse<PriceCalculationResponse>> calculatePrice(
            @PathVariable String id, @Valid @RequestBody PriceCalculationRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.calculatePrice(id, request)));
    }

    @GetMapping("/{id}/price-calculation")
    public ResponseEntity<ApiResponse<PriceCalculationResponse>> getPriceCalculation(@PathVariable String id) {
        return ResponseEntity.ok(ApiResponse.ok(calculationService.getPriceCalculation(id)));
    }
}

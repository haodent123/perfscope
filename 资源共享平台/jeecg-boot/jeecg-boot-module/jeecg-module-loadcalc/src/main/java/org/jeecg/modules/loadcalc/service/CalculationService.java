package org.jeecg.modules.loadcalc.service;

import org.jeecg.modules.loadcalc.algorithm.ThreeDLoadingAlgorithm;
import org.jeecg.modules.loadcalc.algorithm.ExactPackingAlgorithm;
import org.jeecg.modules.loadcalc.algorithm.ProgressiveFilteringAlgorithm;
import org.jeecg.modules.loadcalc.algorithm.PalletBuildingAlgorithm;
import org.jeecg.modules.loadcalc.algorithm.PalletUnit;
import org.jeecg.modules.loadcalc.algorithm.PalletBuildResult;
import org.jeecg.modules.loadcalc.dto.*;
import org.jeecg.modules.loadcalc.entity.*;
import org.jeecg.modules.loadcalc.enums.*;
import org.jeecg.modules.loadcalc.exception.BusinessException;
import org.jeecg.modules.loadcalc.exception.NotFoundException;
import org.jeecg.modules.loadcalc.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class CalculationService {

    private final CalculationRepository calculationRepository;
    private final CargoRepository cargoRepository;
    private final PalletConfigRepository palletConfigRepository;
    private final EquipmentRepository equipmentRepository;
    private final PackingRuleRepository packingRuleRepository;

    private static final String[] COLOR_POOL = {
        "#4A90D9", "#E74C3C", "#2ECC71", "#F39C12", "#9B59B6",
        "#1ABC9C", "#E91E63", "#34495E", "#16A085", "#D35400"
    };
    private final LoadingResultRepository loadingResultRepository;
    private final PlacedCargoRepository placedCargoRepository;
    private final PriceCalculationRepository priceCalculationRepository;
    private final ThreeDLoadingAlgorithm loadingAlgorithm;
    private final ExactPackingAlgorithm exactAlgorithm;
    private final ProgressiveFilteringAlgorithm progressiveAlgorithm;
    private final PalletBuildingAlgorithm palletBuildingAlgorithm;

    // =================== Calculation Management ===================

    public CalculationResponse createCalculation(CreateCalculationRequest request) {
        String ref = request.getReferenceNo();
        if (ref == null || ref.isBlank()) {
            ref = "CALC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        while (calculationRepository.existsByReferenceNo(ref)) {
            ref = "CALC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }

        Calculation calc = Calculation.builder()
                .referenceNo(ref)
                .status(CalculationStatus.DRAFT)
                .build();
        calculationRepository.save(calc);
        return mapToCalculationResponse(calc);
    }

    @Transactional(readOnly = true)
    public CalculationResponse getCalculation(String id) {
        return mapToCalculationResponse(findCalculation(id));
    }

    @Transactional(readOnly = true)
    public CalculationResponse getCalculationByReference(String referenceNo) {
        Calculation calc = calculationRepository.findByReferenceNo(referenceNo)
                .orElseThrow(() -> new NotFoundException("Calculation not found: " + referenceNo));
        return mapToCalculationResponse(calc);
    }

    @Transactional(readOnly = true)
    public List<CalculationResponse> listCalculations() {
        return calculationRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::mapToCalculationResponse).collect(Collectors.toList());
    }

    public void deleteCalculation(String id) {
        calculationRepository.deleteById(id);
    }

    // =================== Cargo Management ===================

    public List<CargoResponse> getCargos(String calculationId) {
        findCalculation(calculationId);
        return cargoRepository.findByCalculationIdOrderBySortOrderAsc(calculationId)
                .stream().map(this::mapToCargoResponse).collect(Collectors.toList());
    }

    public CargoResponse addCargo(String calculationId, CargoRequest request) {
        Calculation calc = findCalculation(calculationId);
        Cargo cargo = Cargo.builder()
                .name(request.getName())
                .cargoType(request.getCargoType())
                .length(request.getLength())
                .width(request.getWidth())
                .height(request.getHeight())
                .diameter(request.getDiameter())
                .quantity(request.getQuantity())
                .weightPerPiece(request.getWeightPerPiece())
                .color(request.getColor())
                .rotationAllowed(request.getRotationAllowed() != null ? request.getRotationAllowed() : true)
                .stackingAllowed(request.getStackingAllowed() != null ? request.getStackingAllowed() : true)
                .stackOnTop(request.getStackOnTop() != null ? request.getStackOnTop() : true)
                .stackUnder(request.getStackUnder() != null ? request.getStackUnder() : true)
                .includeInLoading(request.getIncludeInLoading() != null ? request.getIncludeInLoading() : true)
                .lengthUnit(request.getLengthUnit())
                .sortOrder(request.getSortOrder())
                .build();
        calc.addCargo(cargo);
        calculationRepository.save(calc);
        return mapToCargoResponse(cargo);
    }

    public CargoResponse updateCargo(String calculationId, String cargoId, CargoRequest request) {
        findCalculation(calculationId);
        Cargo cargo = cargoRepository.findById(cargoId)
                .orElseThrow(() -> new NotFoundException("Cargo not found: " + cargoId));
        cargo.setName(request.getName());
        cargo.setCargoType(request.getCargoType());
        cargo.setLength(request.getLength());
        cargo.setWidth(request.getWidth());
        cargo.setHeight(request.getHeight());
        cargo.setDiameter(request.getDiameter());
        cargo.setQuantity(request.getQuantity());
        cargo.setWeightPerPiece(request.getWeightPerPiece());
        cargo.setColor(request.getColor());
        if (request.getRotationAllowed() != null) cargo.setRotationAllowed(request.getRotationAllowed());
        if (request.getStackingAllowed() != null) cargo.setStackingAllowed(request.getStackingAllowed());
        if (request.getStackOnTop() != null) cargo.setStackOnTop(request.getStackOnTop());
        if (request.getStackUnder() != null) cargo.setStackUnder(request.getStackUnder());
        if (request.getIncludeInLoading() != null) cargo.setIncludeInLoading(request.getIncludeInLoading());
        cargo.setLengthUnit(request.getLengthUnit());
        cargo.setSortOrder(request.getSortOrder());
        cargo.preCalculate();
        cargoRepository.save(cargo);
        return mapToCargoResponse(cargo);
    }

    public void deleteCargo(String calculationId, String cargoId) {
        findCalculation(calculationId);
        cargoRepository.deleteById(cargoId);
    }

    public void bulkDeleteCargos(String calculationId, List<String> cargoIds) {
        findCalculation(calculationId);
        cargoRepository.deleteAllById(cargoIds);
    }

    private String pickUnusedColor(Set<String> usedColors) {
        for (String color : COLOR_POOL) {
            if (!usedColors.contains(color)) {
                return color;
            }
        }
        return COLOR_POOL[0];
    }

    public List<CargoResponse> importCargos(String calculationId, ImportDataRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BusinessException("No items to import");
        }
        List<CargoResponse> results = new ArrayList<>();
        int order = getCargos(calculationId).size();
        Set<String> usedColors = getCargos(calculationId).stream()
                .map(CargoResponse::getColor)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        for (ImportDataRequest.ImportCargoItem item : request.getItems()) {
            CargoRequest cr = new CargoRequest();
            cr.setName(item.getName());
            cr.setCargoType(item.getCargoType() != null ? item.getCargoType() : CargoType.BOX);
            cr.setLength(item.getLength());
            cr.setWidth(item.getWidth());
            cr.setHeight(item.getHeight());
            cr.setDiameter(item.getDiameter());
            cr.setQuantity(item.getQuantity());
            cr.setWeightPerPiece(item.getWeightPerPiece());
            String color = item.getColor();
            if (color == null || color.isBlank()) {
                color = pickUnusedColor(usedColors);
                usedColors.add(color);
            }
            cr.setColor(color);
            cr.setSortOrder(order++);
            results.add(addCargo(calculationId, cr));
        }
        return results;
    }

    public List<CargoResponse> convertUnits(String calculationId, UnitConvertRequest request) {
        findCalculation(calculationId);
        List<Cargo> cargos = cargoRepository.findByCalculationIdOrderBySortOrderAsc(calculationId);
        double factor = 1.0;
        for (Cargo c : cargos) {
            LengthUnit current = c.getLengthUnit() != null ? c.getLengthUnit() : LengthUnit.CM;
            switch (current) {
                case CM -> {
                    if (request.getTargetUnit() == LengthUnit.MM) factor = 10.0;
                    else if (request.getTargetUnit() == LengthUnit.INCH) factor = 0.393701;
                }
                case MM -> {
                    if (request.getTargetUnit() == LengthUnit.CM) factor = 0.1;
                    else if (request.getTargetUnit() == LengthUnit.INCH) factor = 0.0393701;
                }
                case INCH -> {
                    if (request.getTargetUnit() == LengthUnit.CM) factor = 2.54;
                    else if (request.getTargetUnit() == LengthUnit.MM) factor = 25.4;
                }
            }
            if (c.getLength() != null) c.setLength(c.getLength() * factor);
            if (c.getWidth() != null) c.setWidth(c.getWidth() * factor);
            if (c.getHeight() != null) c.setHeight(c.getHeight() * factor);
            if (c.getDiameter() != null) c.setDiameter(c.getDiameter() * factor);
            c.setLengthUnit(request.getTargetUnit());
            c.preCalculate();
        }
        cargoRepository.saveAll(cargos);
        return cargos.stream().map(this::mapToCargoResponse).collect(Collectors.toList());
    }

    public List<CargoResponse> sortCargosByName(String calculationId) {
        findCalculation(calculationId);
        List<Cargo> cargos = cargoRepository.findByCalculationIdOrderBySortOrderAsc(calculationId);
        cargos.sort(Comparator.comparing(Cargo::getName, Comparator.nullsLast(String::compareTo)));
        for (int i = 0; i < cargos.size(); i++) {
            cargos.get(i).setSortOrder(i);
        }
        cargoRepository.saveAll(cargos);
        return cargos.stream().map(this::mapToCargoResponse).collect(Collectors.toList());
    }

    // =================== Loading Mode ===================

    public CalculationResponse setLoadingMode(String calculationId, LoadingModeRequest request) {
        Calculation calc = findCalculation(calculationId);
        calc.setLoadingMode(request.getLoadingMode());
        calc.setStatus(CalculationStatus.LOADING_MODE_SELECTED);
        calculationRepository.save(calc);
        return mapToCalculationResponse(calc);
    }

    // =================== Pallet Config ===================

    public PalletConfigResponse getPalletConfig(String calculationId) {
        findCalculation(calculationId);
        return palletConfigRepository.findByCalculationId(calculationId)
                .map(this::mapToPalletConfigResponse)
                .orElse(null);
    }

    public PalletConfigResponse savePalletConfig(String calculationId, PalletConfigRequest request) {
        Calculation calc = findCalculation(calculationId);
        PalletConfig config = palletConfigRepository.findByCalculationId(calculationId)
                .orElse(new PalletConfig());
        config.setPalletType(request.getPalletType());
        config.setLength(request.getLength());
        config.setWidth(request.getWidth());
        config.setHeight(request.getHeight());
        config.setMaxLoadingHeight(request.getMaxLoadingHeight());
        config.setPayload(request.getPayload());
        config.setPalletWeight(request.getPalletWeight());
        config.setCalculation(calc);
        palletConfigRepository.save(config);
        calc.setPalletConfig(config);
        calc.setStatus(CalculationStatus.PALLET_CONFIGURED);
        calculationRepository.save(calc);
        return mapToPalletConfigResponse(config);
    }

    // =================== Equipment ===================

    public List<EquipmentResponse> getEquipments(String calculationId) {
        findCalculation(calculationId);
        return equipmentRepository.findByCalculationIdOrderBySortOrderAsc(calculationId)
                .stream().map(this::mapToEquipmentResponse).collect(Collectors.toList());
    }

    public EquipmentResponse addEquipment(String calculationId, EquipmentRequest request) {
        Calculation calc = findCalculation(calculationId);
        Equipment eq = Equipment.builder()
                .name(request.getName())
                .isStandard(request.getIsStandard())
                .standardCode(request.getStandardCode())
                .doorPlacement(request.getDoorPlacement())
                .length(request.getLength())
                .width(request.getWidth())
                .height(request.getHeight())
                .doorWidth(request.getDoorWidth())
                .doorHeight(request.getDoorHeight())
                .maxPayload(request.getMaxPayload())
                .taraWeight(request.getTaraWeight())
                .lengthScalePct(request.getLengthScalePct())
                .widthScalePct(request.getWidthScalePct())
                .heightScalePct(request.getHeightScalePct())
                .sortOrder(request.getSortOrder())
                .build();
        calc.addEquipment(eq);
        calculationRepository.save(calc);
        return mapToEquipmentResponse(eq);
    }

    public EquipmentResponse updateEquipment(String calculationId, String equipmentId, EquipmentRequest request) {
        findCalculation(calculationId);
        Equipment eq = equipmentRepository.findById(equipmentId)
                .orElseThrow(() -> new NotFoundException("Equipment not found: " + equipmentId));
        eq.setName(request.getName());
        eq.setIsStandard(request.getIsStandard());
        eq.setStandardCode(request.getStandardCode());
        eq.setDoorPlacement(request.getDoorPlacement());
        eq.setLength(request.getLength());
        eq.setWidth(request.getWidth());
        eq.setHeight(request.getHeight());
        eq.setDoorWidth(request.getDoorWidth());
        eq.setDoorHeight(request.getDoorHeight());
        eq.setMaxPayload(request.getMaxPayload());
        eq.setTaraWeight(request.getTaraWeight());
        eq.setLengthScalePct(request.getLengthScalePct());
        eq.setWidthScalePct(request.getWidthScalePct());
        eq.setHeightScalePct(request.getHeightScalePct());
        eq.setSortOrder(request.getSortOrder());
        equipmentRepository.save(eq);
        return mapToEquipmentResponse(eq);
    }

    public void deleteEquipment(String calculationId, String equipmentId) {
        findCalculation(calculationId);
        equipmentRepository.deleteById(equipmentId);
    }

    // =================== Packing Rules ===================

    public List<PackingRuleResponse> getPackingRules(String calculationId) {
        findCalculation(calculationId);
        return packingRuleRepository.findByCalculationId(calculationId)
                .stream().map(this::mapToPackingRuleResponse).collect(Collectors.toList());
    }

    public PackingRuleResponse savePackingRule(String calculationId, PackingRuleRequest request) {
        Calculation calc = findCalculation(calculationId);
        PackingRule rule = packingRuleRepository.findByCalculationIdAndCargoId(calculationId, request.getCargoId())
                .orElse(new PackingRule());
        rule.setCargoId(request.getCargoId());
        Cargo cargo = cargoRepository.findById(request.getCargoId()).orElse(null);
        rule.setCargoName(cargo != null ? cargo.getName() : null);
        rule.setStandard0Allowed(request.getStandard0Allowed());
        rule.setStandard90Allowed(request.getStandard90Allowed());
        rule.setTurnUp0Allowed(request.getTurnUp0Allowed());
        rule.setTurnUp90Allowed(request.getTurnUp90Allowed());
        rule.setTurnSide0Allowed(request.getTurnSide0Allowed());
        rule.setTurnSide90Allowed(request.getTurnSide90Allowed());
        rule.setNoOverstack(request.getNoOverstack());
        rule.setNoUnderstack(request.getNoUnderstack());
        rule.setLoadingOrder(request.getLoadingOrder());
        rule.setIncludeInLoading(request.getIncludeInLoading());
        rule.setCalculation(calc);
        packingRuleRepository.save(rule);
        return mapToPackingRuleResponse(rule);
    }

    public List<PackingRuleResponse> bulkSetPackingRules(String calculationId, List<PackingRuleRequest> requests) {
        List<PackingRuleResponse> results = new ArrayList<>();
        for (PackingRuleRequest req : requests) {
            results.add(savePackingRule(calculationId, req));
        }
        return results;
    }

    // =================== Loading Calculation ===================

    public List<LoadingResultResponse> calculateLoading(String calculationId) {
        Calculation calc = findCalculation(calculationId);
        List<Cargo> cargos = cargoRepository.findByCalculationIdAndIncludeInLoadingTrue(calculationId);
        List<Equipment> equipments = equipmentRepository.findByCalculationIdOrderBySortOrderAsc(calculationId);
        List<PackingRule> rules = packingRuleRepository.findByCalculationId(calculationId);

        if (equipments.isEmpty()) {
            throw new BusinessException("No equipment defined");
        }
        if (cargos.isEmpty()) {
            throw new BusinessException("No cargo to load");
        }

        // Clear old results
        calc.clearLoadingResults();

        List<LoadingResult> results;
        if (calc.getLoadingMode() == LoadingMode.ON_PALLETS) {
            results = calculateOnPallets(calc, cargos, equipments, rules);
        } else {
            results = calculateBulkCargo(calc, cargos, equipments, rules);
        }

        if (results.isEmpty()) {
            throw new BusinessException("Could not place any cargo in available equipment");
        }

        calc.setStatus(CalculationStatus.CALCULATED);
        calculationRepository.save(calc);

        return results.stream().map(this::mapToLoadingResultResponse).collect(Collectors.toList());
    }

    private List<LoadingResult> calculateBulkCargo(Calculation calc, List<Cargo> cargos,
                                                    List<Equipment> equipments, List<PackingRule> rules) {
        List<MutableCargo> remaining = cargos.stream()
                .map(MutableCargo::new)
                .collect(Collectors.toList());

        List<LoadingResult> results = new ArrayList<>();
        int containerIndex = 0;

        for (Equipment equipment : equipments) {
            if (remaining.stream().allMatch(m -> m.remainingQty <= 0)) {
                break;
            }

            List<Cargo> currentCargos = remaining.stream()
                    .filter(m -> m.remainingQty > 0)
                    .map(m -> m.toCargo())
                    .collect(Collectors.toList());

            ThreeDLoadingAlgorithm.LoadingPlan plan = runAlgorithm(equipment, currentCargos, rules);
            if (plan == null || plan.getPlacedCargos() == null || plan.getPlacedCargos().isEmpty()) {
                continue;
            }

            // Deduct placed quantities
            for (PlacedCargo pc : plan.getPlacedCargos()) {
                MutableCargo mc = remaining.stream()
                        .filter(m -> m.id.equals(pc.getCargoId()))
                        .findFirst()
                        .orElse(null);
                if (mc != null) {
                    mc.remainingQty--;
                }
            }

            LoadingResult result = buildLoadingResult(plan, equipment, containerIndex++);
            result.setCalculation(calc);
            loadingResultRepository.save(result);
            calc.addLoadingResult(result);
            results.add(result);
        }

        return results;
    }

    private List<LoadingResult> calculateOnPallets(Calculation calc, List<Cargo> cargos,
                                                    List<Equipment> equipments, List<PackingRule> rules) {
        PalletConfig palletConfig = palletConfigRepository.findByCalculationId(calc.getId()).orElse(null);
        if (palletConfig == null) {
            throw new BusinessException("Pallet configuration not defined for pallet loading mode");
        }

        // Stage 1: Build pallets + identify oversized cargos
        PalletBuildResult buildResult = palletBuildingAlgorithm.buildPallets(cargos, palletConfig, rules);
        List<PalletUnit> palletUnits = buildResult.getPallets();
        List<Cargo> oversizedCargos = buildResult.getOversizedCargos();

        if (palletUnits.isEmpty() && oversizedCargos.isEmpty()) {
            throw new BusinessException("Could not build any pallet units and no cargos to load");
        }

        // Tracking
        List<MutablePallet> remainingPallets = palletUnits.stream()
                .map(MutablePallet::new)
                .collect(Collectors.toList());
        List<MutableCargo> remainingOversized = oversizedCargos.stream()
                .map(MutableCargo::new)
                .collect(Collectors.toList());

        // Lookup maps
        Map<String, PalletUnit> palletUnitMap = palletUnits.stream()
                .collect(Collectors.toMap(PalletUnit::getId, u -> u));
        Set<String> oversizedIds = oversizedCargos.stream()
                .map(Cargo::getId)
                .collect(Collectors.toSet());

        List<LoadingResult> results = new ArrayList<>();
        int containerIndex = 0;

        for (Equipment equipment : equipments) {
            boolean noRemainingPallets = remainingPallets.stream().allMatch(p -> !p.remaining);
            boolean noRemainingOversized = remainingOversized.stream().allMatch(m -> m.remainingQty <= 0);
            if (noRemainingPallets && noRemainingOversized) {
                break;
            }

            // Build mixed cargo list: pallet units + oversized cargos
            List<Cargo> mixedCargos = new ArrayList<>();
            mixedCargos.addAll(remainingPallets.stream()
                    .filter(p -> p.remaining)
                    .map(MutablePallet::toCargo)
                    .toList());
            mixedCargos.addAll(remainingOversized.stream()
                    .filter(m -> m.remainingQty > 0)
                    .map(MutableCargo::toCargo)
                    .toList());

            if (mixedCargos.isEmpty()) continue;

            ThreeDLoadingAlgorithm.LoadingPlan plan = runAlgorithm(equipment, mixedCargos, rules);
            if (plan == null || plan.getPlacedCargos() == null || plan.getPlacedCargos().isEmpty()) {
                continue;
            }

            // Parse results: distinguish pallet units from oversized cargos
            List<PlacedCargo> transformedCargos = new ArrayList<>();
            double totalWeight = 0;
            double totalVolume = 0;
            int totalPiecesCount = 0;
            int palletsInContainer = 0;

            for (PlacedCargo pc : plan.getPlacedCargos()) {
                String cargoId = pc.getCargoId();

                if (palletUnitMap.containsKey(cargoId)) {
                    // Pallet unit: expand inner cargos and transform coordinates
                    PalletUnit unit = palletUnitMap.get(cargoId);
                    MutablePallet mp = remainingPallets.stream()
                            .filter(p -> p.unit.getId().equals(cargoId) && p.remaining)
                            .findFirst().orElse(null);
                    if (mp != null) {
                        mp.remaining = false;
                        palletsInContainer++;
                    }

                    for (PlacedCargo innerPc : unit.getInnerCargos()) {
                        transformedCargos.add(PlacedCargo.builder()
                                .cargoId(innerPc.getCargoId())
                                .cargoName(innerPc.getCargoName())
                                .pieceNo(innerPc.getPieceNo())
                                .posX(innerPc.getPosX() + pc.getPosX())
                                .posY(innerPc.getPosY() + pc.getPosY())
                                .posZ(innerPc.getPosZ() + pc.getPosZ())
                                .length(innerPc.getLength())
                                .width(innerPc.getWidth())
                                .height(innerPc.getHeight())
                                .rotationX(innerPc.getRotationX())
                                .rotationY(innerPc.getRotationY())
                                .rotationZ(innerPc.getRotationZ())
                                .color(innerPc.getColor())
                                .weight(innerPc.getWeight())
                                .build());
                        totalWeight += innerPc.getWeight() != null ? innerPc.getWeight() : 0;
                        totalVolume += innerPc.getLength() * innerPc.getWidth() * innerPc.getHeight();
                        totalPiecesCount++;
                    }
                } else if (oversizedIds.contains(cargoId)) {
                    // Oversized cargo piece: use directly
                    MutableCargo mc = remainingOversized.stream()
                            .filter(m -> m.id.equals(cargoId) && m.remainingQty > 0)
                            .findFirst().orElse(null);
                    if (mc != null) {
                        mc.remainingQty--;
                    }
                    transformedCargos.add(pc);
                    totalWeight += pc.getWeight() != null ? pc.getWeight() : 0;
                    totalVolume += pc.getLength() * pc.getWidth() * pc.getHeight();
                    totalPiecesCount++;
                }
            }

            double equipmentVolumeCbm = equipment.getVolumeCbm() != null ? equipment.getVolumeCbm() : 0.0;
            double equipmentMaxPayloadKg = equipment.getMaxPayload() != null ? equipment.getMaxPayload() : 0.0;
            double spaceUtil = equipmentVolumeCbm > 0 ? (totalVolume / 1_000_000.0 / equipmentVolumeCbm) * 100 : 0;
            double weightUtil = equipmentMaxPayloadKg > 0 ? (totalWeight / equipmentMaxPayloadKg) * 100 : 0;

            StringBuilder msg = new StringBuilder("Pallet loading: ");
            msg.append(totalPiecesCount).append(" pieces");
            if (palletsInContainer > 0) {
                msg.append(" (").append(palletsInContainer).append(" pallets)");
            }
            if (!oversizedCargos.isEmpty()) {
                long oversizedPlaced = plan.getPlacedCargos().stream()
                        .filter(p -> oversizedIds.contains(p.getCargoId())).count();
                if (oversizedPlaced > 0) {
                    msg.append(", ").append(oversizedPlaced).append(" oversized pieces");
                }
            }

            LoadingResult result = LoadingResult.builder()
                    .totalPieces(totalPiecesCount)
                    .totalWeightKg(totalWeight)
                    .totalVolumeCbm(totalVolume / 1_000_000.0)
                    .spaceUtilizationPct(spaceUtil)
                    .weightUtilizationPct(weightUtil)
                    .equipmentVolumeCbm(equipmentVolumeCbm)
                    .equipmentMaxPayloadKg(equipmentMaxPayloadKg)
                    .isSuccess(totalPiecesCount > 0)
                    .message(msg.toString())
                    .equipmentId(equipment.getId())
                    .equipmentName(equipment.getName())
                    .containerIndex(containerIndex++)
                    .build();

            for (PlacedCargo pc : transformedCargos) {
                result.addPlacedCargo(pc);
            }

            result.setShareToken(UUID.randomUUID().toString());
            result.setCalculation(calc);
            loadingResultRepository.save(result);
            calc.addLoadingResult(result);
            results.add(result);
        }

        return results;
    }

    private ThreeDLoadingAlgorithm.LoadingPlan runAlgorithm(Equipment equipment, List<Cargo> cargos, List<PackingRule> rules) {
        int totalPieces = cargos.stream()
                .mapToInt(c -> c.getQuantity() != null ? c.getQuantity() : 1)
                .sum();

        ThreeDLoadingAlgorithm.LoadingPlan plan = null;

        if (totalPieces <= 8) {
            try {
                plan = exactAlgorithm.calculateLoading(equipment, cargos, rules);
            } catch (Exception e) {
                log.warn("Exact algorithm failed for {}: {}", equipment.getName(), e.getMessage());
            }
        } else {
            try {
                plan = progressiveAlgorithm.calculateLoading(equipment, cargos, rules);
            } catch (Exception e) {
                log.warn("Progressive algorithm failed for {}: {}", equipment.getName(), e.getMessage());
            }
        }

        if (plan == null || plan.getPlacedCargos() == null || plan.getPlacedCargos().isEmpty()) {
            plan = loadingAlgorithm.calculateLoading(equipment, cargos, rules);
        }

        return plan;
    }

    private LoadingResult buildLoadingResult(ThreeDLoadingAlgorithm.LoadingPlan plan, Equipment equipment, int containerIndex) {
        double equipmentVolumeCbm = equipment.getVolumeCbm() != null ? equipment.getVolumeCbm() : 0.0;
        double equipmentMaxPayloadKg = equipment.getMaxPayload() != null ? equipment.getMaxPayload() : 0.0;

        LoadingResult result = LoadingResult.builder()
                .totalPieces(plan.getTotalPieces())
                .totalWeightKg(plan.getTotalWeight())
                .totalVolumeCbm(plan.getTotalVolume())
                .spaceUtilizationPct(plan.getSpaceUtilization())
                .weightUtilizationPct(plan.getWeightUtilization())
                .equipmentVolumeCbm(equipmentVolumeCbm)
                .equipmentMaxPayloadKg(equipmentMaxPayloadKg)
                .isSuccess(plan.isSuccess())
                .message(plan.getMessage())
                .equipmentId(equipment.getId())
                .equipmentName(equipment.getName())
                .containerIndex(containerIndex)
                .build();

        for (PlacedCargo pc : plan.getPlacedCargos()) {
            result.addPlacedCargo(pc);
        }

        result.setShareToken(UUID.randomUUID().toString());
        return result;
    }

    private PalletUnit findPalletUnitByCargoId(List<PalletUnit> palletUnits, String cargoId) {
        for (PalletUnit unit : palletUnits) {
            if (unit.getId().equals(cargoId)) {
                return unit;
            }
        }
        return null;
    }

    @Transactional(readOnly = true)
    public LoadingResultResponse getLoadingResult(String calculationId) {
        Calculation calc = findCalculation(calculationId);
        if (calc.getLoadingResults() == null || calc.getLoadingResults().isEmpty()) {
            throw new NotFoundException("Loading result not found");
        }
        return mapToLoadingResultResponse(calc.getLoadingResults().get(0));
    }

    @Transactional(readOnly = true)
    public List<LoadingResultResponse> getAllLoadingResults(String calculationId) {
        Calculation calc = findCalculation(calculationId);
        if (calc.getLoadingResults() == null || calc.getLoadingResults().isEmpty()) {
            throw new NotFoundException("Loading results not found");
        }
        return calc.getLoadingResults().stream()
                .map(this::mapToLoadingResultResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public LoadingResultResponse getLoadingResultByShareToken(String token) {
        LoadingResult result = loadingResultRepository.findByShareToken(token)
                .orElseThrow(() -> new NotFoundException("Shared result not found"));
        return mapToLoadingResultResponse(result);
    }

    // =================== Price Calculation ===================

    public PriceCalculationResponse calculatePrice(String calculationId, PriceCalculationRequest request) {
        Calculation calc = findCalculation(calculationId);
        LoadingResult result = calc.getLoadingResults() != null && !calc.getLoadingResults().isEmpty()
                ? calc.getLoadingResults().get(0)
                : null;

        double teuCount = 0;
        int eqCount = 0;
        double totalWeight = 0;
        double totalVolume = 0;

        if (result != null) {
            totalWeight = result.getTotalWeightKg() != null ? result.getTotalWeightKg() : 0;
            totalVolume = result.getTotalVolumeCbm() != null ? result.getTotalVolumeCbm() : 0;
        }

        List<Equipment> eqs = equipmentRepository.findByCalculationIdOrderBySortOrderAsc(calculationId);
        eqCount = eqs.size();
        log.info("DEBUG calculatePrice: calcId={}, eqCount={}", calculationId, eqCount);
        for (Equipment e : eqs) {
            Double volCbm = e.getVolumeCbm();
            log.info("DEBUG equipment: id={}, name={}, l={}, w={}, h={}, scaleL={}, scaleW={}, scaleH={}, volCbm={}",
                    e.getId(), e.getName(), e.getLength(), e.getWidth(), e.getHeight(),
                    e.getLengthScalePct(), e.getWidthScalePct(), e.getHeightScalePct(), volCbm);
            double vol = volCbm != null ? volCbm : 0;
            teuCount += vol / 33.0; // 1 TEU ~ 33 CBM
        }

        // Remove old price calc
        if (calc.getPriceCalculation() != null) {
            priceCalculationRepository.delete(calc.getPriceCalculation());
        }

        PriceCalculation pc = PriceCalculation.builder()
                .quotedCurrency(request.getQuotedCurrency())
                .freeTextNotes(request.getFreeTextNotes())
                .incoterm(request.getIncoterm())
                .incotermLocation(request.getIncotermLocation())
                .teuCount(teuCount)
                .equipmentCount(eqCount)
                .totalWeightKg(totalWeight)
                .totalVolumeCbm(totalVolume)
                .calculation(calc)
                .build();

        if (request.getPriceRows() != null) {
            for (PriceRowRequest pr : request.getPriceRows()) {
                // Recalculate units based on calculation type
                Double calculatedUnits = pr.getUnits();
                if (pr.getCalculationType() != null) {
                    switch (pr.getCalculationType()) {
                        case PER_SHIPMENT -> calculatedUnits = 1.0;
                        case PER_EQUIPMENT -> calculatedUnits = (double) eqCount;
                        case PER_TEU -> calculatedUnits = teuCount;
                        case PER_TON -> calculatedUnits = totalWeight / 1000.0;
                        case PER_CBM -> calculatedUnits = totalVolume;
                        default -> calculatedUnits = pr.getUnits();
                    }
                }
                PriceRow row = PriceRow.builder()
                        .priceGroup(pr.getPriceGroup())
                        .description(pr.getDescription())
                        .calculationType(pr.getCalculationType())
                        .units(calculatedUnits)
                        .pricePerUnit(pr.getPricePerUnit())
                        .currency(pr.getCurrency())
                        .roe(pr.getRoe())
                        .sortOrder(pr.getSortOrder())
                        .build();
                row.preCalculate();
                pc.addPriceRow(row);
            }
        }

        // Recalculate totals
        double totalEur = pc.getPriceRows().stream()
                .mapToDouble(r -> r.getTotalPriceInEur() != null ? r.getTotalPriceInEur() : 0)
                .sum();
        pc.setTotalInEur(totalEur);
        pc.setTotalInQuotedCurrency(totalEur); // simplified

        priceCalculationRepository.save(pc);
        calc.setPriceCalculation(pc);
        calc.setStatus(CalculationStatus.PRICED);
        calculationRepository.save(calc);

        return mapToPriceCalculationResponse(pc);
    }

    @Transactional(readOnly = true)
    public PriceCalculationResponse getPriceCalculation(String calculationId) {
        findCalculation(calculationId);
        PriceCalculation pc = priceCalculationRepository.findByCalculationId(calculationId)
                .orElseThrow(() -> new NotFoundException("Price calculation not found"));
        return mapToPriceCalculationResponse(pc);
    }

    // =================== Private Helpers ===================

    private Calculation findCalculation(String id) {
        return calculationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Calculation not found: " + id));
    }

    private CalculationResponse mapToCalculationResponse(Calculation c) {
        return CalculationResponse.builder()
                .id(c.getId())
                .referenceNo(c.getReferenceNo())
                .status(c.getStatus())
                .loadingMode(c.getLoadingMode())
                .cargoCount(c.getCargos() != null ? c.getCargos().size() : 0)
                .equipmentCount(c.getEquipments() != null ? c.getEquipments().size() : 0)
                .hasResult(c.getLoadingResults() != null && !c.getLoadingResults().isEmpty())
                .hasPrice(c.getPriceCalculation() != null)
                .createdAt(c.getCreatedAt())
                .updatedAt(c.getUpdatedAt())
                .build();
    }

    private CargoResponse mapToCargoResponse(Cargo c) {
        return CargoResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .cargoType(c.getCargoType())
                .length(c.getLength())
                .width(c.getWidth())
                .height(c.getHeight())
                .diameter(c.getDiameter())
                .quantity(c.getQuantity())
                .weightPerPiece(c.getWeightPerPiece())
                .weightTotal(c.getWeightTotal())
                .volume(c.getVolume())
                .color(c.getColor())
                .rotationAllowed(c.getRotationAllowed())
                .stackingAllowed(c.getStackingAllowed())
                .stackOnTop(c.getStackOnTop())
                .stackUnder(c.getStackUnder())
                .includeInLoading(c.getIncludeInLoading())
                .lengthUnit(c.getLengthUnit())
                .sortOrder(c.getSortOrder())
                .build();
    }

    private PalletConfigResponse mapToPalletConfigResponse(PalletConfig p) {
        return PalletConfigResponse.builder()
                .id(p.getId())
                .palletType(p.getPalletType())
                .length(p.getLength())
                .width(p.getWidth())
                .height(p.getHeight())
                .maxLoadingHeight(p.getMaxLoadingHeight())
                .payload(p.getPayload())
                .palletWeight(p.getPalletWeight())
                .build();
    }

    private EquipmentResponse mapToEquipmentResponse(Equipment e) {
        return EquipmentResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .isStandard(e.getIsStandard())
                .standardCode(e.getStandardCode())
                .doorPlacement(e.getDoorPlacement())
                .length(e.getLength())
                .width(e.getWidth())
                .height(e.getHeight())
                .doorWidth(e.getDoorWidth())
                .doorHeight(e.getDoorHeight())
                .maxPayload(e.getMaxPayload())
                .taraWeight(e.getTaraWeight())
                .lengthScalePct(e.getLengthScalePct())
                .widthScalePct(e.getWidthScalePct())
                .heightScalePct(e.getHeightScalePct())
                .effectiveLength(e.getEffectiveLength())
                .effectiveWidth(e.getEffectiveWidth())
                .effectiveHeight(e.getEffectiveHeight())
                .effectiveDoorWidth(e.getEffectiveDoorWidth())
                .effectiveDoorHeight(e.getEffectiveDoorHeight())
                .volumeCbm(e.getVolumeCbm())
                .sortOrder(e.getSortOrder())
                .build();
    }

    private PackingRuleResponse mapToPackingRuleResponse(PackingRule r) {
        return PackingRuleResponse.builder()
                .id(r.getId())
                .cargoId(r.getCargoId())
                .cargoName(r.getCargoName())
                .standard0Allowed(r.getStandard0Allowed())
                .standard90Allowed(r.getStandard90Allowed())
                .turnUp0Allowed(r.getTurnUp0Allowed())
                .turnUp90Allowed(r.getTurnUp90Allowed())
                .turnSide0Allowed(r.getTurnSide0Allowed())
                .turnSide90Allowed(r.getTurnSide90Allowed())
                .noOverstack(r.getNoOverstack())
                .noUnderstack(r.getNoUnderstack())
                .loadingOrder(r.getLoadingOrder())
                .includeInLoading(r.getIncludeInLoading())
                .build();
    }

    private LoadingResultResponse mapToLoadingResultResponse(LoadingResult r) {
        Double eqLength = null;
        Double eqWidth = null;
        Double eqHeight = null;
        if (r.getEquipmentId() != null) {
            Equipment eq = equipmentRepository.findById(r.getEquipmentId()).orElse(null);
            if (eq != null) {
                eqLength = eq.getEffectiveLength() != null ? eq.getEffectiveLength() : eq.getLength();
                eqWidth = eq.getEffectiveWidth() != null ? eq.getEffectiveWidth() : eq.getWidth();
                eqHeight = eq.getEffectiveHeight() != null ? eq.getEffectiveHeight() : eq.getHeight();
            }
        }
        return LoadingResultResponse.builder()
                .id(r.getId())
                .calculationId(r.getCalculation() != null ? r.getCalculation().getId() : null)
                .referenceNo(r.getCalculation() != null ? r.getCalculation().getReferenceNo() : null)
                .totalPieces(r.getTotalPieces())
                .totalWeightKg(r.getTotalWeightKg())
                .totalVolumeCbm(r.getTotalVolumeCbm())
                .spaceUtilizationPct(r.getSpaceUtilizationPct())
                .weightUtilizationPct(r.getWeightUtilizationPct())
                .equipmentVolumeCbm(r.getEquipmentVolumeCbm())
                .equipmentMaxPayloadKg(r.getEquipmentMaxPayloadKg())
                .isSuccess(r.getIsSuccess())
                .message(r.getMessage())
                .shareToken(r.getShareToken())
                .shareUrl(r.getShareToken() != null ? "/api/calculations/share/" + r.getShareToken() : null)
                .equipmentId(r.getEquipmentId())
                .equipmentName(r.getEquipmentName())
                .equipmentLength(eqLength)
                .equipmentWidth(eqWidth)
                .equipmentHeight(eqHeight)
                .containerIndex(r.getContainerIndex())
                .placedCargos(r.getPlacedCargos() != null ?
                        r.getPlacedCargos().stream().map(this::mapToPlacedCargoResponse).collect(Collectors.toList()) :
                        new ArrayList<>())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private PlacedCargoResponse mapToPlacedCargoResponse(PlacedCargo p) {
        return PlacedCargoResponse.builder()
                .id(p.getId())
                .cargoId(p.getCargoId())
                .cargoName(p.getCargoName())
                .pieceNo(p.getPieceNo())
                .posX(p.getPosX())
                .posY(p.getPosY())
                .posZ(p.getPosZ())
                .length(p.getLength())
                .width(p.getWidth())
                .height(p.getHeight())
                .rotationX(p.getRotationX())
                .rotationY(p.getRotationY())
                .rotationZ(p.getRotationZ())
                .color(p.getColor())
                .weight(p.getWeight())
                .build();
    }

    private PriceCalculationResponse mapToPriceCalculationResponse(PriceCalculation p) {
        return PriceCalculationResponse.builder()
                .id(p.getId())
                .calculationId(p.getCalculation() != null ? p.getCalculation().getId() : null)
                .quotedCurrency(p.getQuotedCurrency())
                .totalInQuotedCurrency(p.getTotalInQuotedCurrency())
                .totalInEur(p.getTotalInEur())
                .freeTextNotes(p.getFreeTextNotes())
                .incoterm(p.getIncoterm())
                .incotermLocation(p.getIncotermLocation())
                .teuCount(p.getTeuCount())
                .equipmentCount(p.getEquipmentCount())
                .totalWeightKg(p.getTotalWeightKg())
                .totalVolumeCbm(p.getTotalVolumeCbm())
                .priceRows(p.getPriceRows() != null ?
                        p.getPriceRows().stream().map(this::mapToPriceRowResponse).collect(Collectors.toList()) :
                        new ArrayList<>())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }

    private PriceRowResponse mapToPriceRowResponse(PriceRow r) {
        return PriceRowResponse.builder()
                .id(r.getId())
                .priceGroup(r.getPriceGroup())
                .description(r.getDescription())
                .calculationType(r.getCalculationType())
                .units(r.getUnits())
                .pricePerUnit(r.getPricePerUnit())
                .currency(r.getCurrency())
                .roe(r.getRoe())
                .totalLocalCurrency(r.getTotalLocalCurrency())
                .totalPriceInEur(r.getTotalPriceInEur())
                .sortOrder(r.getSortOrder())
                .build();
    }

    /**
     * Mutable wrapper for PalletUnit to track whether it has been placed in a container.
     */
    private static class MutablePallet {
        final PalletUnit unit;
        boolean remaining;

        MutablePallet(PalletUnit unit) {
            this.unit = unit;
            this.remaining = true;
        }

        Cargo toCargo() {
            Cargo cargo = new Cargo();
            cargo.setId(unit.getId());
            cargo.setName("Pallet-" + unit.getId());
            cargo.setLength(unit.getLength());
            cargo.setWidth(unit.getWidth());
            cargo.setHeight(unit.getHeight());
            cargo.setWeightPerPiece(unit.getWeight());
            cargo.setColor("#888888");
            cargo.setRotationAllowed(false);   // pallets cannot rotate
            cargo.setStackOnTop(false);        // pallets cannot be stacked upon
            cargo.setStackUnder(false);        // pallets cannot stack on others
            cargo.setIncludeInLoading(true);
            cargo.setQuantity(1);
            return cargo;
        }
    }

    /**
     * Mutable wrapper for Cargo to track remaining quantity during multi-container allocation.
     */
    private static class MutableCargo {
        final String id;
        final String name;
        final CargoType cargoType;
        final Double length;
        final Double width;
        final Double height;
        final Double weightPerPiece;
        final String color;
        final Boolean rotationAllowed;
        final Boolean stackOnTop;
        final Boolean stackUnder;
        final Boolean includeInLoading;
        int remainingQty;

        MutableCargo(Cargo cargo) {
            this.id = cargo.getId();
            this.name = cargo.getName();
            this.cargoType = cargo.getCargoType();
            this.length = cargo.getLength();
            this.width = cargo.getWidth();
            this.height = cargo.getHeight();
            this.weightPerPiece = cargo.getWeightPerPiece();
            this.color = cargo.getColor();
            this.rotationAllowed = cargo.getRotationAllowed();
            this.stackOnTop = cargo.getStackOnTop();
            this.stackUnder = cargo.getStackUnder();
            this.includeInLoading = cargo.getIncludeInLoading();
            this.remainingQty = cargo.getQuantity() != null ? cargo.getQuantity() : 1;
        }

        Cargo toCargo() {
            Cargo cargo = new Cargo();
            cargo.setId(id);
            cargo.setName(name);
            cargo.setCargoType(cargoType);
            cargo.setLength(length);
            cargo.setWidth(width);
            cargo.setHeight(height);
            cargo.setWeightPerPiece(weightPerPiece);
            cargo.setColor(color);
            cargo.setRotationAllowed(rotationAllowed);
            cargo.setStackOnTop(stackOnTop);
            cargo.setStackUnder(stackUnder);
            cargo.setIncludeInLoading(includeInLoading);
            cargo.setQuantity(remainingQty);
            return cargo;
        }
    }
}

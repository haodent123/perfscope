package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.CalculationStatus;
import org.jeecg.modules.loadcalc.enums.LoadingMode;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "calculations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Calculation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "reference_no", unique = true)
    private String referenceNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    @Builder.Default
    private CalculationStatus status = CalculationStatus.DRAFT;

    @Enumerated(EnumType.STRING)
    @Column(name = "loading_mode")
    private LoadingMode loadingMode;

    @OneToMany(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Cargo> cargos = new ArrayList<>();

    @OneToOne(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private PalletConfig palletConfig;

    @OneToMany(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<Equipment> equipments = new ArrayList<>();

    @OneToMany(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PackingRule> packingRules = new ArrayList<>();

    @OneToMany(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("containerIndex ASC")
    @Builder.Default
    private List<LoadingResult> loadingResults = new ArrayList<>();

    @OneToOne(mappedBy = "calculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private PriceCalculation priceCalculation;

    // Backward compatibility helpers
    public LoadingResult getLoadingResult() {
        return loadingResults != null && !loadingResults.isEmpty() ? loadingResults.get(0) : null;
    }

    public void setLoadingResult(LoadingResult result) {
        if (loadingResults == null) loadingResults = new ArrayList<>();
        loadingResults.clear();
        if (result != null) {
            loadingResults.add(result);
            result.setCalculation(this);
        }
    }

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public void addCargo(Cargo cargo) {
        cargos.add(cargo);
        cargo.setCalculation(this);
    }

    public void removeCargo(Cargo cargo) {
        cargos.remove(cargo);
        cargo.setCalculation(null);
    }

    public void addEquipment(Equipment equipment) {
        equipments.add(equipment);
        equipment.setCalculation(this);
    }

    public void removeEquipment(Equipment equipment) {
        equipments.remove(equipment);
        equipment.setCalculation(null);
    }

    public void addPackingRule(PackingRule rule) {
        packingRules.add(rule);
        rule.setCalculation(this);
    }

    public void addLoadingResult(LoadingResult result) {
        if (loadingResults == null) loadingResults = new ArrayList<>();
        loadingResults.add(result);
        result.setCalculation(this);
    }

    public void clearLoadingResults() {
        if (loadingResults != null) {
            for (LoadingResult lr : new ArrayList<>(loadingResults)) {
                lr.setCalculation(null);
            }
            loadingResults.clear();
        }
    }
}

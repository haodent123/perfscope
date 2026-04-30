package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.Incoterm;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "price_calculations")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceCalculation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "quoted_currency")
    private String quotedCurrency;

    @Column(name = "total_in_quoted_currency")
    private Double totalInQuotedCurrency;

    @Column(name = "total_in_eur")
    private Double totalInEur;

    @Column(name = "free_text_notes")
    private String freeTextNotes;

    @Enumerated(EnumType.STRING)
    @Column(name = "incoterm")
    private Incoterm incoterm;

    @Column(name = "incoterm_location")
    private String incotermLocation;

    @Column(name = "teu_count")
    private Double teuCount;

    @Column(name = "equipment_count")
    private Integer equipmentCount;

    @Column(name = "total_weight_kg")
    private Double totalWeightKg;

    @Column(name = "total_volume_cbm")
    private Double totalVolumeCbm;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;

    @OneToMany(mappedBy = "priceCalculation", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PriceRow> priceRows = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public void addPriceRow(PriceRow priceRow) {
        priceRows.add(priceRow);
        priceRow.setPriceCalculation(this);
    }

    public void removePriceRow(PriceRow priceRow) {
        priceRows.remove(priceRow);
        priceRow.setPriceCalculation(null);
    }
}

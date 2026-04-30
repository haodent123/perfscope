package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.CalculationType;
import org.jeecg.modules.loadcalc.enums.PriceGroup;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "price_rows")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PriceRow {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "price_group")
    private PriceGroup priceGroup;

    @Column(name = "description")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "calculation_type")
    private CalculationType calculationType;

    @Column(name = "units")
    private Double units;

    @Column(name = "price_per_unit")
    private Double pricePerUnit;

    @Column(name = "currency")
    private String currency;

    @Column(name = "roe")
    private Double roe;

    @Column(name = "total_local_currency")
    private Double totalLocalCurrency;

    @Column(name = "total_price_in_eur")
    private Double totalPriceInEur;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "price_calculation_id")
    private PriceCalculation priceCalculation;

    @PrePersist
    @PreUpdate
    public void preCalculate() {
        if (units != null && pricePerUnit != null) {
            this.totalLocalCurrency = units * pricePerUnit;
        }
        if (totalLocalCurrency != null && roe != null && roe > 0) {
            this.totalPriceInEur = totalLocalCurrency / roe;
        }
    }
}

package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.CargoType;
import org.jeecg.modules.loadcalc.enums.LengthUnit;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "cargos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Cargo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "name")
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "cargo_type")
    private CargoType cargoType;

    @Column(name = "length_cm")
    private Double length;

    @Column(name = "width_cm")
    private Double width;

    @Column(name = "height_cm")
    private Double height;

    @Column(name = "diameter_cm")
    private Double diameter;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "weight_per_piece_kg")
    private Double weightPerPiece;

    @Column(name = "weight_total_kg")
    private Double weightTotal;

    @Column(name = "volume_cbm")
    private Double volume;

    @Column(name = "color")
    private String color;

    @Column(name = "rotation_allowed")
    @Builder.Default
    private Boolean rotationAllowed = true;

    @Column(name = "stacking_allowed")
    @Builder.Default
    private Boolean stackingAllowed = true;

    @Column(name = "stack_on_top")
    @Builder.Default
    private Boolean stackOnTop = true;

    @Column(name = "stack_under")
    @Builder.Default
    private Boolean stackUnder = true;

    @Column(name = "include_in_loading")
    @Builder.Default
    private Boolean includeInLoading = true;

    @Enumerated(EnumType.STRING)
    @Column(name = "length_unit")
    @Builder.Default
    private LengthUnit lengthUnit = LengthUnit.CM;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;

    @PrePersist
    @PreUpdate
    public void preCalculate() {
        if (quantity != null && weightPerPiece != null) {
            this.weightTotal = quantity * weightPerPiece;
        }
        if (cargoType == CargoType.BOX && length != null && width != null && height != null && quantity != null) {
            this.volume = (length * width * height * quantity) / 1_000_000.0;
        } else if (cargoType == CargoType.CYLINDRIC && diameter != null && height != null && quantity != null) {
            double radius = diameter / 2.0;
            this.volume = (Math.PI * radius * radius * height * quantity) / 1_000_000.0;
        }
    }
}

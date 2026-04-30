package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.DoorPlacement;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "equipments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Equipment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "name")
    private String name;

    @Column(name = "is_standard")
    @Builder.Default
    private Boolean isStandard = false;

    @Column(name = "standard_code")
    private String standardCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "door_placement")
    @Builder.Default
    private DoorPlacement doorPlacement = DoorPlacement.LEFT;

    @Column(name = "length_cm")
    private Double length;

    @Column(name = "width_cm")
    private Double width;

    @Column(name = "height_cm")
    private Double height;

    @Column(name = "door_width_cm")
    private Double doorWidth;

    @Column(name = "door_height_cm")
    private Double doorHeight;

    @Column(name = "max_payload_kg")
    private Double maxPayload;

    @Column(name = "tara_weight_kg")
    private Double taraWeight;

    @Column(name = "length_scale_pct")
    @Builder.Default
    private Double lengthScalePct = 100.0;

    @Column(name = "width_scale_pct")
    @Builder.Default
    private Double widthScalePct = 100.0;

    @Column(name = "height_scale_pct")
    @Builder.Default
    private Double heightScalePct = 100.0;

    @Column(name = "sort_order")
    private Integer sortOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;

    public Double getEffectiveLength() {
        if (length == null) return null;
        double scale = lengthScalePct != null ? lengthScalePct : 100.0;
        return length * scale / 100.0;
    }

    public Double getEffectiveWidth() {
        if (width == null) return null;
        double scale = widthScalePct != null ? widthScalePct : 100.0;
        return width * scale / 100.0;
    }

    public Double getEffectiveHeight() {
        if (height == null) return null;
        double scale = heightScalePct != null ? heightScalePct : 100.0;
        return height * scale / 100.0;
    }

    public Double getEffectiveDoorWidth() {
        if (doorWidth == null) return null;
        double scale = widthScalePct != null ? widthScalePct : 100.0;
        return doorWidth * scale / 100.0;
    }

    public Double getEffectiveDoorHeight() {
        if (doorHeight == null) return null;
        double scale = heightScalePct != null ? heightScalePct : 100.0;
        return doorHeight * scale / 100.0;
    }

    public Double getVolumeCbm() {
        Double l = getEffectiveLength();
        Double w = getEffectiveWidth();
        Double h = getEffectiveHeight();
        if (l == null || w == null || h == null) return null;
        return (l * w * h) / 1_000_000.0;
    }
}

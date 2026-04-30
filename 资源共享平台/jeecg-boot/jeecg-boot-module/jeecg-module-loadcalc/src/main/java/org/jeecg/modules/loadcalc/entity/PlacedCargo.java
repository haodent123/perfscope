package org.jeecg.modules.loadcalc.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "placed_cargos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PlacedCargo {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "cargo_id")
    private String cargoId;

    @Column(name = "cargo_name")
    private String cargoName;

    @Column(name = "piece_no")
    private Integer pieceNo;

    @Column(name = "pos_x_cm")
    private Double posX;

    @Column(name = "pos_y_cm")
    private Double posY;

    @Column(name = "pos_z_cm")
    private Double posZ;

    @Column(name = "length_cm")
    private Double length;

    @Column(name = "width_cm")
    private Double width;

    @Column(name = "height_cm")
    private Double height;

    @Column(name = "rotation_x_deg")
    @Builder.Default
    private Double rotationX = 0.0;

    @Column(name = "rotation_y_deg")
    @Builder.Default
    private Double rotationY = 0.0;

    @Column(name = "rotation_z_deg")
    @Builder.Default
    private Double rotationZ = 0.0;

    @Column(name = "color")
    private String color;

    @Column(name = "weight_kg")
    private Double weight;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loading_result_id")
    private LoadingResult loadingResult;
}

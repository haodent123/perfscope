package org.jeecg.modules.loadcalc.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "pallet_configs")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PalletConfig {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "pallet_type")
    private String palletType;

    @Column(name = "length_cm")
    private Double length;

    @Column(name = "width_cm")
    private Double width;

    @Column(name = "height_cm")
    private Double height;

    @Column(name = "max_loading_height_cm")
    private Double maxLoadingHeight;

    @Column(name = "payload_kgs")
    private Double payload;

    @Column(name = "pallet_weight_kgs")
    private Double palletWeight;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;
}

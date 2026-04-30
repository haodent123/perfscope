package org.jeecg.modules.loadcalc.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "loading_results")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoadingResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "total_pieces")
    private Integer totalPieces;

    @Column(name = "total_weight_kg")
    private Double totalWeightKg;

    @Column(name = "total_volume_cbm")
    private Double totalVolumeCbm;

    @Column(name = "space_utilization_pct")
    private Double spaceUtilizationPct;

    @Column(name = "weight_utilization_pct")
    private Double weightUtilizationPct;

    @Column(name = "equipment_volume_cbm")
    private Double equipmentVolumeCbm;

    @Column(name = "equipment_max_payload_kg")
    private Double equipmentMaxPayloadKg;

    @Column(name = "is_success")
    @Builder.Default
    private Boolean isSuccess = false;

    @Column(name = "message")
    private String message;

    @Column(name = "share_token")
    private String shareToken;

    @Column(name = "equipment_id")
    private String equipmentId;

    @Column(name = "equipment_name")
    private String equipmentName;

    @Column(name = "container_index")
    @Builder.Default
    private Integer containerIndex = 0;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;

    @OneToMany(mappedBy = "loadingResult", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default
    private List<PlacedCargo> placedCargos = new ArrayList<>();

    @CreationTimestamp
    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    public void addPlacedCargo(PlacedCargo placedCargo) {
        placedCargos.add(placedCargo);
        placedCargo.setLoadingResult(this);
    }
}

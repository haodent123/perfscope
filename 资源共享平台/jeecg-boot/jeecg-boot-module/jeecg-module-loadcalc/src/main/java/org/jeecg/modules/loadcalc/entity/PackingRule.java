package org.jeecg.modules.loadcalc.entity;

import org.jeecg.modules.loadcalc.enums.LoadingOrder;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "packing_rules")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PackingRule {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "cargo_id")
    private String cargoId;

    @Column(name = "cargo_name")
    private String cargoName;

    @Column(name = "standard_0_allowed")
    @Builder.Default
    private Boolean standard0Allowed = true;

    @Column(name = "standard_90_allowed")
    @Builder.Default
    private Boolean standard90Allowed = true;

    @Column(name = "turn_up_0_allowed")
    @Builder.Default
    private Boolean turnUp0Allowed = false;

    @Column(name = "turn_up_90_allowed")
    @Builder.Default
    private Boolean turnUp90Allowed = false;

    @Column(name = "turn_side_0_allowed")
    @Builder.Default
    private Boolean turnSide0Allowed = false;

    @Column(name = "turn_side_90_allowed")
    @Builder.Default
    private Boolean turnSide90Allowed = false;

    @Column(name = "no_overstack")
    @Builder.Default
    private Boolean noOverstack = false;

    @Column(name = "no_understack")
    @Builder.Default
    private Boolean noUnderstack = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "loading_order")
    @Builder.Default
    private LoadingOrder loadingOrder = LoadingOrder.OPTIMIZED;

    @Column(name = "include_in_loading")
    @Builder.Default
    private Boolean includeInLoading = true;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculation_id")
    private Calculation calculation;
}

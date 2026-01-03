package org.elDom.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name="tax")
public class Tax extends BaseEntity{
    @Column(name="baseRatePerSqM", nullable=false)
    private Double baseRatePerSqM;

    @Column(name="extraPerPersonElevator", nullable=false)
    private Double extraPerPersonElevator;

    @Column(name="extraPerPet", nullable=false)
    private Double extraPerPet;

    @Column(name="validFrom", nullable=false)
    private LocalDate validFrom;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "companies_id", nullable = false)
    private Company company;
}

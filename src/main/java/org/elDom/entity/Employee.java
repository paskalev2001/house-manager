package org.elDom.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name="employee")
public class Employee extends BaseEntity {
    @Column(name="firstName")
    private String firstName;

    @Column(name="lastName")
    private String lastName;

    @Column(name="egn")
    private String egn;

    @Column(name="phone")
    private String phone;

    @Column(name="email")
    private String email;

    @Column(name="hireDate")
    private LocalDate hireDate;

    @Column(name="active")
    private Boolean active;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "companies_id", nullable = false)
    private Company company;

    @OneToMany(mappedBy = "employee")
    private List<Building> buildings = new ArrayList<>();

    public void addBuilding(Building b) {
        buildings.add(b);
        b.setEmployee(this);
    }

    public void removeBuilding(Building b) {
        buildings.remove(b);
        b.setEmployee(null);
    }

    @OneToMany(mappedBy = "employee")
    private List<Payment> payments = new ArrayList<>();
}

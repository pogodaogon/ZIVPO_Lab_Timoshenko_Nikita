package ru.mfa.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import java.util.Date;

@Entity
@Table(name = "license")
@Getter
@Setter
public class License {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @ManyToOne(optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(optional = false)
    @JoinColumn(name = "type_id", nullable = false)
    private LicenseType type;

    @ManyToOne(optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @Column(name = "first_activation_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date firstActivationDate;

    @Column(name = "ending_date")
    @Temporal(TemporalType.TIMESTAMP)
    private Date endingDate;

    @Column(nullable = false)
    private boolean blocked;

    @Column(name = "device_count", nullable = false)
    private Integer deviceCount;

    @Column
    private String description;
}

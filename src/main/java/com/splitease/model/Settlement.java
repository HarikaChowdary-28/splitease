package com.splitease.model;

import java.math.BigDecimal;
import java.time.Instant;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "settlements")
@Getter
@Setter
@NoArgsConstructor
public class Settlement {
    @Id
    @GeneratedValue(strategy=GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="group_id")
    private Group group;

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="from_user_id")
    private User fromUser; //who paid

    @ManyToOne(fetch=FetchType.LAZY, optional=false)
    @JoinColumn(name="to_user_id")
    private User toUser; //who received

    @Column(nullable=false, precision=12, scale=2)
    private BigDecimal amount;

    @Column(nullable=false, updatable=false)
    private Instant createdAt;
    
    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();  
    }
}

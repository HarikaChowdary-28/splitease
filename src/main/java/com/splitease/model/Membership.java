package com.splitease.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.math.BigDecimal;

@Entity
@Table(
        name="memberships",
        uniqueConstraints = @UniqueConstraint(columnNames={"group_id", "user_id"})
)
@Getter
@Setter
@NoArgsConstructor
public class Membership {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch=FetchType.LAZY, optional = false)
    @JoinColumn(name="group_id")
    private Group group;

    @ManyToOne(fetch=FetchType.LAZY, optional = false)
    @JoinColumn(name="user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @Column(nullable = false, precision = 12, scale = 2, columnDefinition = "numeric(12,2) default 0 not null")
    private BigDecimal balance =BigDecimal.ZERO;

    @Version
    @Column(nullable = false, columnDefinition = "bigint default 0 not null")
    private Long version;

    @Column(nullable = false, updatable = false)
    private Instant joinedAt;

    @PrePersist
    void onCreate(){
        this.joinedAt=Instant.now();
    }

    public void credit(BigDecimal amount){
        this.balance= this.balance.add(amount);
    }

    public void debit(BigDecimal amount){
        this.balance= this.balance.subtract(amount);
    }
}

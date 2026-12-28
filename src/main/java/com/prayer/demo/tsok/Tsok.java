package com.prayer.demo.tsok;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.prayer.demo.user.User;

@Entity
@Table(name = "tsoks", indexes = {
        @Index(name = "idx_tsok_share_token_hash", columnList = "share_token_hash", unique = true),
        @Index(name = "idx_tsok_manage_token_hash", columnList = "manage_token_hash", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
public class Tsok {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private TsokType type = TsokType.PRAYER;

    private String shareTokenHash;

    @Column(name = "owner_share_token", length = 64, unique = true)
    private String ownerShareToken;

    private String manageTokenHash;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private User owner;

    @OneToMany(mappedBy = "tsok", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position ASC")
    private List<TsokEntry> entries = new ArrayList<>();

    @OneToMany(mappedBy = "tsok", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TsokParticipant> participants = new ArrayList<>();

    public void replaceEntries(List<TsokEntry> newEntries) {
        entries.clear();
        for (TsokEntry entry : newEntries) {
            entry.setTsok(this);
            entries.add(entry);
        }
    }
}

package com.prayer.demo.tsok;

import com.prayer.demo.prayers.Prayer;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tsok_entries",
        uniqueConstraints = @UniqueConstraint(columnNames = {"tsok_id", "position"}),
        indexes = @Index(name = "idx_tsok_entry_tsok_position", columnList = "tsok_id, position"))
@Getter
@Setter
@NoArgsConstructor
public class TsokEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tsok_id", nullable = false)
    private Tsok tsok;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prayer_id", nullable = false)
    private Prayer prayer;

    private int position;

    public TsokEntry(Prayer prayer, int position) {
        this.prayer = prayer;
        this.position = position;
    }
}

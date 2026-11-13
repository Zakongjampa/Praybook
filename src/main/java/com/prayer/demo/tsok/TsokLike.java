package com.prayer.demo.tsok;

import com.prayer.demo.prayers.Prayer;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "tsok_likes", uniqueConstraints = @UniqueConstraint(
        columnNames = {"participant_id", "prayer_id"}))
@Getter
@Setter
@NoArgsConstructor
public class TsokLike {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participant_id", nullable = false)
    private TsokParticipant participant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prayer_id", nullable = false)
    private Prayer prayer;

    public TsokLike(TsokParticipant participant, Prayer prayer) {
        this.participant = participant;
        this.prayer = prayer;
    }
}

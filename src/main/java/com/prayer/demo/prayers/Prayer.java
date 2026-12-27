package com.prayer.demo.prayers;

import java.util.ArrayList;

import com.fasterxml.jackson.annotation.JsonManagedReference;

import java.util.List;

import jakarta.persistence.Column;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor

@Entity
public class Prayer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long number;
    private String name;
    @Column(columnDefinition = "LONGTEXT")
    private String content;
    @Column(name = "source_book", length = 255)
    private String sourceBook;

    @JsonManagedReference
    @OneToMany(mappedBy = "prayer", cascade = CascadeType.REMOVE, orphanRemoval = true)
    private List<LikedPrayer> likedByUsers = new ArrayList<>();

}

package com.prayer.demo.prayers;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class PrayerPopularityDTO {
    private Long number;
    private String name;
    private String content;
    private Long likeCount;
}

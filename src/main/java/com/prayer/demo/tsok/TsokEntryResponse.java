package com.prayer.demo.tsok;

import com.prayer.demo.prayers.PrayerDTO;

public record TsokEntryResponse(int position, PrayerDTO prayer) {
}

package com.prayer.demo.tsok;

public record TsokSummaryResponse(
        Long id,
        String name,
        TsokType type,
        String shareToken,
        int entryCount) {
}

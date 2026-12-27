package com.prayer.demo.tsok;

import java.util.List;

public record TsokResponse(
        String name,
        String shareUrl,
        TsokType type,
        List<TsokEntryResponse> prayers,
        List<TsokBookEntryResponse> books) {
}

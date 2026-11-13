package com.prayer.demo.tsok;

import java.util.List;

public record TsokCreatedResponse(
        String name,
        String shareUrl,
        String manageToken,
        List<TsokEntryResponse> prayers) {
}

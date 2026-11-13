package com.prayer.demo.tsok;

import jakarta.validation.constraints.Min;

public record TsokProgressRequest(@Min(0) int position) {
}

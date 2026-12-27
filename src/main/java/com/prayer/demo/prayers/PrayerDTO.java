package com.prayer.demo.prayers;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PrayerDTO {
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private Long number;

    @NotBlank(message = "Prayer name is required")
    @Size(max = 255, message = "Prayer name must be at most 255 characters")
    private String name;

    @NotBlank(message = "Prayer content is required")
    private String content;

    @Size(max = 255, message = "Source book must be at most 255 characters")
    private String sourceBook;
}

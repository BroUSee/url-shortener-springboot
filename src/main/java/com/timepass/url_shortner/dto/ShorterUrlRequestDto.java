package com.timepass.url_shortner.dto;


import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ShorterUrlRequestDto {

    @NotBlank(message = "URL must not be blank")
    @Size(max = 2048, message = "URL is too long")
    @Pattern(regexp = "^(https?://)([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?(/.*)?$", message = "Please provide a valid HTTP or HTTPS URL, e.g. https://google.com")
    private String url;

    @Pattern(regexp = "^[a-zA-Z0-9_-]{3,30}$", message = "Alias must be 3-30 characters: letters, digits, '-' or '_'")
    private String cusAlias; // null means "generate for me"

    @Min(value = 1, message = "Expiry must be at least 1 minute")
    @Max(value = 525600, message = "Expiry cannot exceed 1 year")
    private Integer expiryMinutes; // null means default (7 days)
}
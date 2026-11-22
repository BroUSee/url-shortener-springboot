package com.timepass.url_shortner.dto;

import java.time.Instant;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter 
@Setter 
@NoArgsConstructor 
public class ShorterUrlResponseDto {
    private String shortUrl;
    private int count ;
    private Instant createdAt ;
    private Instant expiredIn ;
}
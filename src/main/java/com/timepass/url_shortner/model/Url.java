package com.timepass.url_shortner.model;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter 
@NoArgsConstructor 
@AllArgsConstructor 
@Document ("url_shortener")
public class Url {
    private String url ;

    @Id 
    private String urlCode ;

    private int count ;

    private  Instant createdAt ;

    @Indexed(expireAfter="0s")
    private Instant expire ;
}

package com.timepass.url_shortner.controller;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.timepass.url_shortner.dto.ShorterUrlRequestDto;
import com.timepass.url_shortner.dto.ShorterUrlResponseDto;
import com.timepass.url_shortner.service.UrlService;

import jakarta.validation.Valid;

@RestController 
@RequestMapping ("/url")
public class UrlController {

    
    UrlService urlService ;

    public UrlController(UrlService urlService){
        this.urlService = urlService ;
    }

    /**
     * This controller short the url and give shorter url
     */
    
    @GetMapping("/{urlCode}")
    public ResponseEntity<Void> getActualUrl(@PathVariable String urlCode){
        String url = urlService.getActualUrl(urlCode);
        System.out.println(url);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(url)).build();
    }
    
    /**
     * This controller short the url and give shorter url
     */
    @PostMapping
    public ResponseEntity<ShorterUrlResponseDto> getShorterUrl(@Valid @RequestBody ShorterUrlRequestDto shorterUrlRequestDto){
        return new ResponseEntity<>(urlService.getShorterUrl(shorterUrlRequestDto) , HttpStatus.CREATED);
    }

    @GetMapping ("/count/{urlCode}")
    public ResponseEntity<ShorterUrlResponseDto> getCount(@PathVariable String urlCode){
        return ResponseEntity.ok(urlService.getCount(urlCode));
    }
}
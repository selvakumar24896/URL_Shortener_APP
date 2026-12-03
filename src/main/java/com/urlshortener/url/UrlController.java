package com.urlshortener.url;

import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/urls")
public class UrlController {

    private final UrlService service;

    public UrlController(UrlService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<CreateUrlResponse> create(@RequestBody CreateUrlRequest request) {
        CreateUrlResponse response = service.create(request.url());
        // Location is the relative redirect path, as in docs/LLD/openapi.yaml.
        return ResponseEntity.created(URI.create("/" + response.code())).body(response);
    }
}

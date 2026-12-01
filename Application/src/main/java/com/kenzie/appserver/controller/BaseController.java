package com.kenzie.appserver.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Root path, used by load balancer health checks. */
@RestController
public class BaseController {
    @GetMapping("/")
    public ResponseEntity<Void> getServiceName() {
        return ResponseEntity.ok().build();
    }
}

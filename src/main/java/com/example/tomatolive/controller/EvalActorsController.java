package com.example.tomatolive.controller;

import com.example.tomatolive.dto.EvalActorsRequest;
import com.example.tomatolive.dto.EvalActorsResponse;
import com.example.tomatolive.exception.ApiException;
import com.example.tomatolive.service.EvalActorsService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/eval")
public class EvalActorsController {

    private final EvalActorsService evalActorsService;

    @Value("${eval.enabled:false}")
    private boolean evalEnabled;

    public EvalActorsController(EvalActorsService evalActorsService) {
        this.evalActorsService = evalActorsService;
    }

    @PostMapping("/actors")
    public EvalActorsResponse createActors(
            @Valid @RequestBody EvalActorsRequest request) {

        if (!evalEnabled) {
            throw ApiException.forbidden("Admin registration is not allowed");
        }

        return evalActorsService.createActors(request);
    }
}

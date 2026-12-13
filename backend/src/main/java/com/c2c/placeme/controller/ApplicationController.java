package com.c2c.placeme.controller;

import com.c2c.placeme.dto.Dtos.ApplicationDto;
import com.c2c.placeme.dto.Dtos.ApplyRequest;
import com.c2c.placeme.model.User;
import com.c2c.placeme.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService apps;
    public ApplicationController(ApplicationService apps) { this.apps = apps; }

    @PostMapping
    @PreAuthorize("hasRole('STUDENT')")
    public ApplicationDto apply(@AuthenticationPrincipal User me, @Valid @RequestBody ApplyRequest r) {
        return ApplicationDto.from(apps.apply(me, r.jobId()));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('STUDENT')")
    public List<ApplicationDto> mine(@AuthenticationPrincipal User me) {
        return apps.mine(me).stream().map(ApplicationDto::from).toList();
    }

    @GetMapping("/job/{jobId}")
    @PreAuthorize("hasAnyRole('RECRUITER','ADMIN')")
    public List<ApplicationDto> forJob(@PathVariable Long jobId) {
        return apps.forJob(jobId).stream().map(ApplicationDto::from).toList();
    }
}

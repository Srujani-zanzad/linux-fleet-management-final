package com.fleetmanager.controller;

import com.fleetmanager.dto.NodeOnboardingRequest;
import com.fleetmanager.dto.OnboardingResult;
import com.fleetmanager.service.NodeOnboardingService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/nodes")
public class NodeOnboardingController {

    private final NodeOnboardingService onboardingService;

    public NodeOnboardingController(NodeOnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @PostMapping("/onboard")
    public ResponseEntity<OnboardingResult> onboard(@Valid @RequestBody NodeOnboardingRequest request) {
        return ResponseEntity.ok(onboardingService.onboard(request));
    }
}

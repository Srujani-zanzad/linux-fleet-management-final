package com.fleetmanager.controller;

import com.fleetmanager.dto.TimelineEventResponse;
import com.fleetmanager.service.TimelineService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/timeline")
@Slf4j
@RequiredArgsConstructor
public class TimelineController {

    private final TimelineService timelineService;

    @GetMapping
    public ResponseEntity<List<TimelineEventResponse>> getTimeline(
            @RequestParam(defaultValue = "24") int hours) {
        if (hours < 1) {
            hours = 1;
        } else if (hours > 168) {
            hours = 168;
        }

        log.info("Fetching timeline for last {} hours", hours);
        List<TimelineEventResponse> timeline = timelineService.getTimeline(hours);
        return ResponseEntity.ok(timeline);
    }
}

package com.fleetmanager.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TimelineEventResponse {

    private String eventId;
    private String nodeId;
    private String hostname;
    private String eventType;
    private Instant timestamp;
    private String details;

}

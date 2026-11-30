package com.fleetmanager.controller;

import com.fleetmanager.dto.CommandRequest;
import com.fleetmanager.model.NodeAction;
import com.fleetmanager.service.NodeActionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/nodes/{id}/actions")
public class NodeActionController {

    private final NodeActionService nodeActionService;

    public NodeActionController(NodeActionService nodeActionService) {
        this.nodeActionService = nodeActionService;
    }

    @GetMapping
    public ResponseEntity<List<NodeAction>> getActions(@PathVariable("id") String nodeId) {
        return ResponseEntity.ok(nodeActionService.getActionHistory(nodeId));
    }

    @PostMapping("/restart-agent")
    public ResponseEntity<NodeAction> restartAgent(@PathVariable("id") String nodeId, 
                                                   @RequestHeader(value = "X-User-Id", defaultValue = "system") String requestedBy) {
        return ResponseEntity.ok(nodeActionService.restartAgent(nodeId, requestedBy));
    }

    @PostMapping("/reboot")
    public ResponseEntity<NodeAction> rebootNode(@PathVariable("id") String nodeId, 
                                                 @RequestHeader(value = "X-User-Id", defaultValue = "system") String requestedBy) {
        return ResponseEntity.ok(nodeActionService.rebootNode(nodeId, requestedBy));
    }

    @PostMapping("/run-command")
    public ResponseEntity<?> runCommand(@PathVariable("id") String nodeId, 
                                        @Valid @RequestBody CommandRequest request,
                                        @RequestHeader(value = "X-User-Id", defaultValue = "system") String requestedBy) {
        try {
            NodeAction action = nodeActionService.runCommand(nodeId, request.getCommand(), requestedBy);
            return ResponseEntity.ok(action);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }
}

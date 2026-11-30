package com.fleetmanager.model;

/**
 * NodeStatus enum represents the operational status of a node in the fleet.
 * 
 * This enum is used to track whether a Linux machine is actively connected
 * and responding to heartbeat requests, or if it has gone offline.
 */
public enum NodeStatus {
    /**
     * ONLINE indicates the node is actively connected and responding to heartbeats.
     */
    ONLINE,

    /**
     * OFFLINE indicates the node is not responding to heartbeat requests.
     */
    OFFLINE
}

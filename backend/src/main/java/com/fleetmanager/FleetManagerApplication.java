package com.fleetmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * FleetManagerApplication is the main entry point for the Distributed Linux Fleet Management System.
 * 
 * This application serves as the REST API backend for managing distributed Linux fleet operations,
 * including vehicle tracking, resource monitoring, and distributed system coordination.
 * 
 * Key features:
 * - REST API endpoints for fleet operations
 * - JPA-based data access layer for PostgreSQL
 * - Health and metrics monitoring via Spring Boot Actuator
 * - Prometheus metrics exposure for monitoring and observability
 * - Input validation for all API requests
 * 
 * @author Fleet Management Team
 * @version 1.0.0
 */
@SpringBootApplication
@EnableScheduling
public class FleetManagerApplication {

    /**
     * Main method to bootstrap the Spring Boot application.
     * 
     * @param args Command-line arguments passed to the application
     */
    public static void main(String[] args) {
        SpringApplication.run(FleetManagerApplication.class, args);
    }

}

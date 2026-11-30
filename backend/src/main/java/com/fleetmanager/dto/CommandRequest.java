package com.fleetmanager.dto;

import jakarta.validation.constraints.NotBlank;

public class CommandRequest {
    @NotBlank(message = "Command cannot be blank")
    private String command;

    public String getCommand() {
        return command;
    }

    public void setCommand(String command) {
        this.command = command;
    }
}

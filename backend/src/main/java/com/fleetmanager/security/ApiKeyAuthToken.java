package com.fleetmanager.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;

import java.util.Collection;

/**
 * Simple API Key Authentication Token
 * 
 * Represents an authenticated request using an API key.
 * Used internally by Spring Security to indicate a request has been authenticated.
 */
public class ApiKeyAuthToken implements Authentication {

    private final String apiKey;
    private boolean authenticated = true;

    public ApiKeyAuthToken(String apiKey) {
        this.apiKey = apiKey;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return null;
    }

    @Override
    public Object getCredentials() {
        return apiKey;
    }

    @Override
    public Object getDetails() {
        return null;
    }

    @Override
    public Object getPrincipal() {
        return "api-key";
    }

    @Override
    public boolean isAuthenticated() {
        return authenticated;
    }

    @Override
    public void setAuthenticated(boolean isAuthenticated) throws IllegalArgumentException {
        this.authenticated = isAuthenticated;
    }

    @Override
    public String getName() {
        return "api-key";
    }
}

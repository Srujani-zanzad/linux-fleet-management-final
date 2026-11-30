# ==============================================================================
# Fleet Agent Configuration
# ==============================================================================
# This file contains all configurable parameters for the fleet agent.
# All values are read from environment variables with sensible defaults.
# ==============================================================================

import os

# Node ID file path
NODE_ID_FILE: str = os.environ.get(
    "NODE_ID_FILE",
    "/var/lib/fleet-agent/node_id.txt")

# Backend server URL - the address of the Spring Boot Fleet Management backend
# Default: http://localhost:8080
SERVER_URL: str = os.environ.get("SERVER_URL", "http://localhost:8080")

# API Key for authentication with the backend
# Default: "default-dev-key"
API_KEY: str = os.environ.get("FLEET_API_KEY", "default-dev-key")

# Heartbeat interval in seconds
# How often the agent sends a "I'm alive" signal to the backend
# Shorter intervals = faster detection of new nodes, but more network traffic
# Typical range: 10-60 seconds
# Default: 30 seconds
HEARTBEAT_INTERVAL_SECONDS: int = int(
    os.environ.get("HEARTBEAT_INTERVAL_SECONDS", "30"))

# Metrics interval in seconds
# How often the agent collects and sends system metrics (CPU, memory, disk)
# Shorter intervals = more granular performance data, but more overhead
# Typical range: 30-300 seconds
# Default: 30 seconds
METRICS_INTERVAL_SECONDS: int = int(
    os.environ.get("METRICS_INTERVAL_SECONDS", "30"))

# Heartbeat API endpoint - derived from SERVER_URL
HEARTBEAT_ENDPOINT: str = f"{SERVER_URL}/api/nodes/heartbeat"

# Metrics API endpoint - derived from SERVER_URL
METRICS_ENDPOINT: str = f"{SERVER_URL}/api/metrics"

# Logging level
# Options: DEBUG, INFO, WARNING, ERROR, CRITICAL
# DEBUG: verbose output for troubleshooting
# INFO: standard operational logging
# WARNING: only warnings and errors
# Default: INFO
LOG_LEVEL: str = os.environ.get("LOG_LEVEL", "INFO")

# Log file path
# Where agent logs are written
# Default: /var/log/fleet-agent/agent.log
LOG_FILE: str = os.environ.get("LOG_FILE", "/var/log/fleet-agent/agent.log")

# Maximum number of retries for failed API requests
# Default: 3
MAX_RETRIES: int = int(os.environ.get("MAX_RETRIES", "3"))

# Retry backoff interval in seconds (base value for exponential backoff)
# Actual backoff = backoff * (2 ^ attempt_number)
# Default: 5 seconds
RETRY_BACKOFF_SECONDS: int = int(os.environ.get("RETRY_BACKOFF_SECONDS", "5"))

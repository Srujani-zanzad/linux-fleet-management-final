# ==============================================================================
# Dockerfile for Fleet Management Agent
# ==============================================================================
# This Dockerfile packages the fleet agent for Docker deployment.
# In production, the agent would be installed directly on each managed node.
#
# Build: docker build -t fleet-agent:latest .
# Run:   docker run --env SERVER_URL=http://backend:8080 fleet-agent:latest
# ==============================================================================

# Base image: lightweight Python 3.11 runtime
FROM python:3.11-slim

# Set working directory inside the container
# All subsequent commands (COPY, RUN, CMD) will be relative to this directory
WORKDIR /var/lib/fleet-agent
VOLUME ["/var/lib/fleet-agent"]

# Copy requirements.txt first (leverages Docker layer caching)
# Docker will only rebuild this layer if requirements.txt changes
# This is more efficient than copying all files, since requirements rarely change
COPY requirements.txt .

# Install Python dependencies
# --no-cache-dir: reduces image size by not storing pip cache
# This ensures we have all required packages: requests, psutil, schedule
RUN pip install --no-cache-dir -r requirements.txt

# Copy all agent source code files into the container
# These are the main application modules
COPY agent.py .
COPY heartbeat.py .
COPY metrics_collector.py .
COPY config.py .

# Set environment variable for backend server URL
# In Docker Compose, the backend service is named "backend" and accessible at http://backend:8080
# This overrides the default localhost value in config.py
ENV SERVER_URL=http://backend:8080

# Start the fleet agent
# The agent runs indefinitely, sending heartbeats and metrics to the backend
CMD ["python", "agent.py"]

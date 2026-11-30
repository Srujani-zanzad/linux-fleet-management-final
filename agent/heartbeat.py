"""
Heartbeat and Communication Module

This module handles communication between the fleet agent and the Fleet
Management backend. It sends periodic heartbeat signals to indicate the
agent is alive, and sends system metrics for performance monitoring.

The module maintains a persistent NODE_ID that survives agent restarts,
ensuring the backend recognizes the same node across multiple sessions.

Features:
    - Automatic retry with exponential backoff for failed requests
    - Persistent requests.Session() for connection pooling
    - Proper headers including API key authentication and content type
    - Comprehensive logging of all communication

Functions:
    - send_heartbeat(): Send a heartbeat signal to the backend
    - send_metrics(): Collect and send system metrics to the backend
"""

import requests
import logging
import uuid
import os
import time

from config import (
    HEARTBEAT_ENDPOINT,
    METRICS_ENDPOINT,
    API_KEY,
    MAX_RETRIES,
    RETRY_BACKOFF_SECONDS,
    NODE_ID_FILE,
)
import metrics_collector

logger = logging.getLogger(__name__)

# Initialize a persistent requests Session at module level for connection pooling
# This session is reused across all requests, improving performance
session = requests.Session()


# ==============================================================================
# Retry Wrapper
# ==============================================================================

def _post_with_retry(
        url: str,
        payload: dict,
        headers: dict,
        max_retries: int = MAX_RETRIES,
        backoff: int = RETRY_BACKOFF_SECONDS) -> requests.Response:
    """
    Post to a URL with automatic retry and exponential backoff.

    On failure (ConnectionError or Timeout), retries with exponential backoff:
    - Attempt 1: wait 0 seconds, then try
    - Attempt 2: wait backoff * 2^0 = backoff seconds
    - Attempt 3: wait backoff * 2^1 = backoff * 2 seconds
    - Attempt 4: wait backoff * 2^2 = backoff * 4 seconds
    etc.

    Args:
        url: The URL to POST to
        payload: JSON payload (dict)
        headers: HTTP headers (dict)
        max_retries: Maximum number of retry attempts
        backoff: Base backoff interval in seconds

    Returns:
        requests.Response: The response object (even if status is error)

    Raises:
        requests.exceptions.RequestException: If all retries fail
    """
    attempt = 0
    last_exception = None

    while attempt <= max_retries:
        try:
            logger.debug(
                f"POST attempt {attempt + 1}/{max_retries + 1} to {url}"
            )

            response = session.post(
                url,
                json=payload,
                headers=headers,
                timeout=10
            )

            # Return response regardless of status code
            return response

        except (requests.exceptions.ConnectionError,
                requests.exceptions.Timeout) as e:
            last_exception = e
            attempt += 1

            if attempt <= max_retries:
                # Calculate exponential backoff: backoff * 2^(attempt-1)
                wait_time = backoff * (2 ** (attempt - 1))
                logger.warning(
                    f"Request failed (attempt {attempt}/{max_retries + 1}): {e}. "
                    f"Retrying in {wait_time} seconds..."
                )
                time.sleep(wait_time)
            else:
                logger.error(
                    f"Request failed after {max_retries + 1} attempts. "
                    f"Last error: {e}"
                )

    # All retries exhausted, raise the last exception
    raise last_exception


# ==============================================================================
# Persistent Node ID Generation
# ==============================================================================
# Generate a unique NODE_ID that persists across agent restarts.
# Format: hostname_<uuid>
# The UUID is saved to "node_id.txt" to ensure stability.

def _get_or_create_node_id() -> str:
    """
    Get or create a persistent node ID for this agent.

    The node ID is stored in "node_id.txt" in the current working directory.
    If the file doesn't exist, a new UUID is generated and saved.
    This ensures the same node ID is used across agent restarts.

    Returns:
        str: A stable node ID in format "hostname_<uuid>"
    """
    node_id_file = NODE_ID_FILE

    # Try to read from a local file "node_id.txt"
    if os.path.exists(node_id_file):
        try:
            with open(node_id_file, 'r') as f:
                stored_id = f.read().strip()
                if stored_id:
                    logger.debug(
                        f"Loaded persistent NODE_ID from {node_id_file}:"
                        f" {stored_id}"
                    )
                    return stored_id
        except Exception as e:
            logger.warning(f"Could not read NODE_ID from {node_id_file}: {e}")

    # If file doesn't exist, generate uuid4(), save it to "node_id.txt", use
    # that
    try:
        hostname = metrics_collector.get_hostname()
        unique_uuid = str(uuid.uuid4())
        node_id = f"{hostname}_{unique_uuid}"

        # Save to file for persistence
        with open(node_id_file, 'w') as f:
            f.write(node_id)

        logger.info(
            f"Generated new NODE_ID and saved to {node_id_file}: {node_id}"
        )
        return node_id
    except Exception as e:
        logger.error(f"Could not generate NODE_ID: {e}")
        # Fallback: use uuid if hostname fails
        return f"agent_{uuid.uuid4()}"


# Generate NODE_ID at module initialization
NODE_ID = _get_or_create_node_id()
logger.info(f"Fleet agent initialized with NODE_ID: {NODE_ID}")


# ==============================================================================
# HTTP Headers
# ==============================================================================

def _get_headers() -> dict:
    """
    Get HTTP headers for API requests.

    Returns:
        dict: Headers including API key and content type
    """
    return {
        "X-API-KEY": API_KEY,
        "Content-Type": "application/json"
    }


# ==============================================================================
# Communication Functions
# ==============================================================================

def send_heartbeat() -> bool:
    """
    Send a heartbeat signal to the Fleet Management backend.

    The heartbeat signal indicates that this agent is alive and operational.
    It includes the node ID, hostname, IP address, and OS information.

    The backend uses heartbeats to detect node availability and mark nodes
    as OFFLINE if no heartbeat is received within a timeout period (typically 60 seconds).

    Uses automatic retry with exponential backoff on connection failures.

    Returns:
        bool: True if heartbeat sent successfully (HTTP 200)
              False if connection failed or any error occurred

    Example:
        >>> success = send_heartbeat()
        >>> if success:
        ...     print("Agent is registered and alive")
    """
    try:
        # Build payload
        payload = {
            "nodeId": NODE_ID,
            "hostname": metrics_collector.get_hostname(),
            "ipAddress": metrics_collector.get_ip_address(),
            "osInfo": metrics_collector.get_os_info()
        }

        logger.debug(f"Sending heartbeat to {HEARTBEAT_ENDPOINT}: {payload}")

        # POST with retry wrapper
        response = _post_with_retry(
            HEARTBEAT_ENDPOINT,
            payload,
            _get_headers()
        )

        # On success (status 200)
        if response.status_code == 200:
            logger.info("Heartbeat sent successfully")
            return True
        else:
            logger.warning(
                f"Heartbeat returned status {response.status_code}:"
                f" {response.text}"
            )
            return False

    # On other exceptions
    except Exception as e:
        logger.error(f"Error sending heartbeat: {e}", exc_info=True)
        return False


def send_metrics() -> bool:
    """
    Collect and send system metrics to the Fleet Management backend.

    Gathers current CPU, memory, disk, uptime, and network information,
    then sends it to the backend for storage and analysis.

    The backend stores metrics for performance monitoring and alerting.
    Metrics are typically sent every 30 seconds.

    Uses automatic retry with exponential backoff on connection failures.

    Returns:
        bool: True if metrics sent successfully (HTTP 200 or 201)
              False if collection failed, connection failed, or any error occurred

    Example:
        >>> success = send_metrics()
        >>> if success:
        ...     print("Metrics recorded on server")
    """
    try:
        # Call metrics_collector.collect_all_metrics() to get data
        metrics = metrics_collector.collect_all_metrics()

        # If None, log error and return False
        if metrics is None:
            logger.error("Failed to collect metrics")
            return False

        # Build payload by adding "nodeId": NODE_ID to the metrics dict
        payload = {
            "nodeId": NODE_ID,
            **metrics  # Unpack all metrics into the payload
        }

        logger.debug(f"Sending metrics to {METRICS_ENDPOINT}: "
                     f"CPU={metrics.get('cpuUsagePercent')}%, "
                     f"Memory={metrics.get('memoryUsedMb')}MB, "
                     f"Disk={metrics.get('diskUsedGb')}GB")

        # POST with retry wrapper
        response = _post_with_retry(
            METRICS_ENDPOINT,
            payload,
            _get_headers()
        )

        # On success (201 or 200)
        if response.status_code in [200, 201]:
            logger.info(
                f"Metrics sent: CPU={metrics.get('cpuUsagePercent')}%, "
                f"Memory={metrics.get('memoryUsedMb')}MB"
            )
            return True
        else:
            logger.warning(
                f"Metrics POST returned status {response.status_code}:"
                f" {response.text}"
            )
            return False

    # On other exception
    except Exception as e:
        logger.error(f"Error sending metrics: {e}", exc_info=True)
        return False

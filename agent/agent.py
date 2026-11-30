"""
Fleet Management Agent - Main Entry Point

This is the main entry point for the Fleet Management Agent.
Run this on each Linux node you want to monitor.
It sends heartbeats and metrics to the central Fleet Management Backend.

The agent runs as a background service that:
- Sends periodic heartbeats to register the node and indicate it's alive
- Collects and sends system metrics (CPU, memory, disk, uptime)
- Runs heartbeat and metrics collection concurrently using ThreadPoolExecutor
- Handles connection failures gracefully with automatic retry and backoff
- Logs all activity for troubleshooting

Usage:
    python agent.py

The agent will run indefinitely until interrupted (Ctrl+C).
All activity is logged to both console and the log file specified in
config.LOG_FILE.
"""

import logging
import sys
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

from config import (
    HEARTBEAT_INTERVAL_SECONDS,
    METRICS_INTERVAL_SECONDS,
    SERVER_URL,
    LOG_LEVEL,
    LOG_FILE
)
import heartbeat


# ==============================================================================
# Logging Configuration
# ==============================================================================

def setup_logging():
    """
    Configure logging for the fleet agent.

    Logs are written to both:
    - Console (StreamHandler) for real-time visibility
    - Log file (FileHandler) for persistent records

    Format: "%(asctime)s [%(levelname)s] %(name)s: %(message)s"
    """
    logger = logging.getLogger()
    logger.setLevel(LOG_LEVEL)

    # Create formatters
    formatter = logging.Formatter(
        "%(asctime)s [%(levelname)s] %(name)s: %(message)s",
        datefmt="%Y-%m-%d %H:%M:%S"
    )

    # StreamHandler: Console output
    console_handler = logging.StreamHandler(sys.stdout)
    console_handler.setLevel(LOG_LEVEL)
    console_handler.setFormatter(formatter)
    logger.addHandler(console_handler)

    # FileHandler: Log file output
    # Create log directory if it doesn't exist
    log_path = Path(LOG_FILE)
    log_path.parent.mkdir(parents=True, exist_ok=True)

    file_handler = logging.FileHandler(LOG_FILE)
    file_handler.setLevel(LOG_LEVEL)
    file_handler.setFormatter(formatter)
    logger.addHandler(file_handler)


# Initialize logger after setup
setup_logging()
logger = logging.getLogger(__name__)


# ==============================================================================
# Task Functions for ThreadPoolExecutor
# ==============================================================================

def _heartbeat_task():
    """
    Task function for sending heartbeat.
    Executed by ThreadPoolExecutor.
    """
    try:
        heartbeat.send_heartbeat()
    except Exception as e:
        logger.error(f"Heartbeat task error: {e}", exc_info=True)


def _metrics_task():
    """
    Task function for collecting and sending metrics.
    Executed by ThreadPoolExecutor.
    """
    try:
        heartbeat.send_metrics()
    except Exception as e:
        logger.error(f"Metrics task error: {e}", exc_info=True)


# ==============================================================================
# Main Agent Loop with ThreadPoolExecutor
# ==============================================================================

def main():
    """
    Main entry point for the Fleet Management Agent.

    Uses ThreadPoolExecutor with 2 workers to run heartbeat and metrics
    collection concurrently. This ensures that slow metrics collection
    (CPU sampling with 1-second interval) doesn't block heartbeat sending.

    The agent runs indefinitely until interrupted by the user (Ctrl+C).
    """
    try:
        # Log startup messages
        logger.info("=" * 80)
        logger.info("Fleet Agent starting up...")
        logger.info(f"Node ID: {heartbeat.NODE_ID}")
        logger.info(f"Reporting to server: {SERVER_URL}")
        logger.info(f"Heartbeat interval: {HEARTBEAT_INTERVAL_SECONDS}s")
        logger.info(f"Metrics interval: {METRICS_INTERVAL_SECONDS}s")
        logger.info("=" * 80)

        # Send an immediate heartbeat on startup (don't wait for first
        # interval)
        logger.info("Sending initial heartbeat...")
        heartbeat.send_heartbeat()

        # Send an immediate metrics report on startup
        logger.info("Sending initial metrics...")
        heartbeat.send_metrics()

        logger.info("Agent is now running. Press Ctrl+C to stop.")
        logger.info("=" * 80)

        # Create ThreadPoolExecutor with 2 workers
        # One for heartbeat, one for metrics collection
        # This allows them to run independently without blocking each other
        with ThreadPoolExecutor(max_workers=2) as executor:
            # Track the next scheduled times for each task
            next_heartbeat_time = time.time() + HEARTBEAT_INTERVAL_SECONDS
            next_metrics_time = time.time() + METRICS_INTERVAL_SECONDS

            # Main loop
            while True:
                current_time = time.time()

                # Check if it's time to send heartbeat
                if current_time >= next_heartbeat_time:
                    logger.debug("Scheduling heartbeat task")
                    executor.submit(_heartbeat_task)
                    next_heartbeat_time = current_time + HEARTBEAT_INTERVAL_SECONDS

                # Check if it's time to collect metrics
                if current_time >= next_metrics_time:
                    logger.debug("Scheduling metrics task")
                    executor.submit(_metrics_task)
                    next_metrics_time = current_time + METRICS_INTERVAL_SECONDS

                # Sleep for a short interval to avoid busy-waiting
                # Check time every 1 second
                time.sleep(1)

    # Wrap in try-except KeyboardInterrupt
    except KeyboardInterrupt:
        logger.info("=" * 80)
        logger.info("Agent shutting down...")
        logger.info("=" * 80)
        sys.exit(0)

    # Wrap in except Exception
    except Exception as e:
        logger.error(
            f"Unexpected error in agent main loop: {e}",
            exc_info=True,
        )
        raise


# ==============================================================================
# Script Entry Point
# ==============================================================================

if __name__ == "__main__":
    # Call main()
    main()

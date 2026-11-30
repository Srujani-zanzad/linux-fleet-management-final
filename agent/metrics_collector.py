"""
Metrics Collector Module

This module provides functions to collect system metrics from the Linux
machine running the fleet agent. It gathers CPU usage, memory information,
disk usage, uptime, hostname, IP address, and OS information.

These metrics are then sent periodically to the Fleet Management backend via
the metrics API endpoint. The module uses psutil for system monitoring,
socket for network information, and platform for OS details.

Functions:
    - get_cpu_usage(): CPU utilization percentage
    - get_memory_info(): Memory usage in MB
    - get_disk_info(): Disk usage in GB
    - get_uptime_seconds(): System uptime in seconds
    - get_hostname(): Machine hostname
    - get_ip_address(): Local IP address
    - get_os_info(): Operating system name and version
    - collect_all_metrics(): Collect all metrics in a single call
"""

import psutil
import platform
import socket
import time
import logging

logger = logging.getLogger(__name__)


def get_cpu_usage() -> float:
    """
    Get the current CPU usage percentage.

    Uses psutil.cpu_percent() with a 1-second interval for accurate measurement.
    This blocks for ~1 second to collect CPU utilization data.

    Returns:
        float: CPU usage as a percentage (0.0 to 100.0)
               Example: 45.2 represents 45.2% CPU utilization

    Raises:
        Exception: If CPU metrics cannot be collected
    """
    try:
        # interval=1 means measure over 1 second for accuracy
        cpu_percent = psutil.cpu_percent(interval=1)
        logger.debug(f"CPU usage collected: {cpu_percent}%")
        return cpu_percent
    except Exception as e:
        logger.error(f"Error collecting CPU usage: {e}")
        raise


def get_memory_info() -> dict:
    """
    Get current memory (RAM) usage information.

    Returns:
        dict: Memory information with keys:
              - "used_mb": Memory used in megabytes (int)
              - "total_mb": Total memory in megabytes (int)

    Raises:
        Exception: If memory metrics cannot be collected
    """
    try:
        mem = psutil.virtual_memory()
        # Convert bytes to MB by dividing by (1024 * 1024)
        used_mb = int(mem.used / (1024 * 1024))
        total_mb = int(mem.total / (1024 * 1024))

        result = {
            "used_mb": used_mb,
            "total_mb": total_mb
        }
        logger.debug(f"Memory info collected: {used_mb}MB / {total_mb}MB")
        return result
    except Exception as e:
        logger.error(f"Error collecting memory info: {e}")
        raise


def get_disk_info() -> dict:
    """
    Get current disk usage information for the root filesystem.

    Returns:
        dict: Disk information with keys:
              - "used_gb": Disk space used in gigabytes (float, rounded to 2 decimals)
              - "total_gb": Total disk space in gigabytes (float, rounded to 2 decimals)

    Raises:
        Exception: If disk metrics cannot be collected
    """
    try:
        disk = psutil.disk_usage('/')
        # Convert bytes to GB by dividing by (1024 * 1024 * 1024)
        used_gb = round(disk.used / (1024 * 1024 * 1024), 2)
        total_gb = round(disk.total / (1024 * 1024 * 1024), 2)

        result = {
            "used_gb": used_gb,
            "total_gb": total_gb
        }
        logger.debug(f"Disk info collected: {used_gb}GB / {total_gb}GB")
        return result
    except Exception as e:
        logger.error(f"Error collecting disk info: {e}")
        raise


def get_uptime_seconds() -> int:
    """
    Get the system uptime in seconds since the last boot.

    Uses psutil.boot_time() to get the boot timestamp and calculates
    the difference from the current time.

    Returns:
        int: System uptime in seconds

    Raises:
        Exception: If uptime cannot be collected
    """
    try:
        boot_time = psutil.boot_time()
        current_time = time.time()
        # Return (current_time - boot_time) as integer seconds
        uptime_seconds = int(current_time - boot_time)
        logger.debug(f"Uptime collected: {uptime_seconds} seconds")
        return uptime_seconds
    except Exception as e:
        logger.error(f"Error collecting uptime: {e}")
        raise


def get_hostname() -> str:
    """
    Get the hostname of the machine.

    Returns:
        str: Machine hostname
             Example: "ubuntu-server-01"

    Raises:
        Exception: If hostname cannot be retrieved
    """
    try:
        hostname = socket.gethostname()
        logger.debug(f"Hostname collected: {hostname}")
        return hostname
    except Exception as e:
        logger.error(f"Error collecting hostname: {e}")
        raise


def get_ip_address() -> str:
    """
    Get the local IP address of the machine on the network.

    Uses a UDP socket trick to determine the outbound network interface IP:
    - Creates a UDP socket (SOCK_DGRAM)
    - Connects to 8.8.8.8:80 (doesn't actually send data)
    - Queries the local address bound to that socket
    - Returns the IP of the network interface that would be used for outbound traffic

    This approach correctly returns the actual NIC IP instead of 127.0.0.1,
    and works even without internet connectivity or DNS resolution.

    Returns:
        str: Local IP address
             Example: "192.168.1.100"
             Fallback: "127.0.0.1" if unable to determine
    """
    try:
        # Create UDP socket
        s = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)

        # Connect to Google DNS (doesn't actually send data for UDP)
        # This determines which NIC would be used for outbound traffic
        s.connect(("8.8.8.8", 80))

        # Get the local address bound to this socket
        ip = s.getsockname()[0]

        # Clean up
        s.close()

        logger.debug(f"IP address collected: {ip}")
        return ip

    except Exception as e:
        logger.warning(
            f"Could not determine IP address: {e}, "
            "using fallback 127.0.0.1"
        )
        # On failure return "127.0.0.1"
        return "127.0.0.1"


def get_os_info() -> str:
    """
    Get operating system information.

    Returns:
        str: OS name and release version
             Example: "Linux 5.15.0-1234-generic"
    """
    try:
        os_name = platform.system()
        os_release = platform.release()
        # Return formatted string like "Linux 5.15.0"
        os_info = f"{os_name} {os_release}"
        logger.debug(f"OS info collected: {os_info}")
        return os_info
    except Exception as e:
        logger.error(f"Error collecting OS info: {e}")
        raise


def collect_all_metrics() -> dict:
    """
    Collect all system metrics in a single call.

    Gathers CPU, memory, disk, uptime, hostname, IP address, and OS information
    and returns them as a single dictionary ready to be sent to the backend API.

    Returns:
        dict: All metrics combined with keys:
              - "hostname": Machine hostname (str)
              - "ipAddress": Local IP address (str)
              - "osInfo": Operating system info (str)
              - "cpuUsagePercent": CPU usage percentage (float, 0-100)
              - "memoryUsedMb": Memory used in MB (int)
              - "memoryTotalMb": Total memory in MB (int)
              - "diskUsedGb": Disk used in GB (float)
              - "diskTotalGb": Total disk in GB (float)
              - "uptimeSeconds": Uptime in seconds (int)

        Returns None if any error occurs during collection.

    Example:
        {
            "hostname": "ubuntu-server",
            "ipAddress": "192.168.1.100",
            "osInfo": "Linux 5.15.0",
            "cpuUsagePercent": 45.2,
            "memoryUsedMb": 8192,
            "memoryTotalMb": 16384,
            "diskUsedGb": 250.5,
            "diskTotalGb": 500.0,
            "uptimeSeconds": 3600
        }
    """
    try:
        logger.info("Starting metrics collection...")

        # Call all above functions
        cpu_usage = get_cpu_usage()
        memory_info = get_memory_info()
        disk_info = get_disk_info()
        uptime = get_uptime_seconds()
        hostname = get_hostname()
        ip_address = get_ip_address()
        os_info = get_os_info()

        # Return a single dict with all metrics combined
        metrics = {
            "hostname": hostname,
            "ipAddress": ip_address,
            "osInfo": os_info,
            "cpuUsagePercent": cpu_usage,
            "memoryUsedMb": memory_info["used_mb"],
            "memoryTotalMb": memory_info["total_mb"],
            "diskUsedGb": disk_info["used_gb"],
            "diskTotalGb": disk_info["total_gb"],
            "uptimeSeconds": uptime
        }

        logger.info(
            f"Metrics collection complete: CPU={cpu_usage}%, "
            f"Memory={memory_info['used_mb']}MB/"
            f"{memory_info['total_mb']}MB, "
            f"Disk={disk_info['used_gb']}GB/"
            f"{disk_info['total_gb']}GB"
        )

        return metrics

    except Exception as e:
        logger.error(f"Error during metrics collection: {e}", exc_info=True)
        # Add try-except, return None on error
        return None

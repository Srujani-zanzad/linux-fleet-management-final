#!/bin/bash
# ==============================================================================
# Fleet Management API Testing Script
# ==============================================================================
# This script tests all REST API endpoints of the Fleet Management Backend.
#
# PREREQUISITES:
#   - Backend running at http://localhost:8080
#   - curl installed
#   - python3 installed (for JSON formatting)
#
# SETUP:
#   Make executable: chmod +x test_api.sh
#
# RUN:
#   ./test_api.sh
#
# The script will:
#   1. Test backend health
#   2. Register a test node via heartbeat
#   3. Submit system metrics for the node
#   4. Query registered nodes
#   5. Get node count statistics
#   6. Retrieve latest metrics
#   7. Get node summary with aggregated metrics
#   8. View Prometheus metrics
# ==============================================================================

set -e  # Exit on error

BACKEND_URL="http://localhost:8080"

echo ""
echo "================================================================================"
echo "Fleet Management Backend - API Testing"
echo "================================================================================"
echo ""

# ==============================================================================
# Test 1: Backend Health Check
# ==============================================================================
echo "=== Test 1: Testing Backend Health ==="
echo "Checking if backend is running and healthy..."
echo ""
curl -s "${BACKEND_URL}/actuator/health" | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 2: Register a Node via Heartbeat
# ==============================================================================
echo "=== Test 2: Registering Node via Heartbeat ==="
echo "Sending heartbeat from test-node-001 to register it in the fleet..."
echo ""
curl -s -X POST "${BACKEND_URL}/api/nodes/heartbeat" \
  -H "Content-Type: application/json" \
  -d '{
    "nodeId": "test-node-001",
    "hostname": "test-machine",
    "ipAddress": "192.168.1.10",
    "osInfo": "Ubuntu 22.04"
  }' | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 3: Submit Metrics for the Node
# ==============================================================================
echo "=== Test 3: Sending System Metrics for Node ==="
echo "Submitting CPU, memory, disk, and uptime metrics..."
echo ""
curl -s -X POST "${BACKEND_URL}/api/metrics" \
  -H "Content-Type: application/json" \
  -d '{
    "nodeId": "test-node-001",
    "hostname": "test-machine",
    "ipAddress": "192.168.1.10",
    "osInfo": "Ubuntu 22.04",
    "cpuUsagePercent": 45.5,
    "memoryUsedMb": 2048,
    "memoryTotalMb": 8192,
    "diskUsedGb": 50.0,
    "diskTotalGb": 200.0,
    "uptimeSeconds": 86400
  }' | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 4: Get All Registered Nodes
# ==============================================================================
echo "=== Test 4: Retrieving All Registered Nodes ==="
echo "Getting list of all nodes in the fleet..."
echo ""
curl -s "${BACKEND_URL}/api/nodes" | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 5: Get Node Count Statistics
# ==============================================================================
echo "=== Test 5: Getting Node Count Statistics ==="
echo "Getting total, online, and offline node counts..."
echo ""
curl -s "${BACKEND_URL}/api/nodes/count" | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 6: Get Latest Metrics for a Node
# ==============================================================================
echo "=== Test 6: Retrieving Latest Metrics for Node ==="
echo "Getting the most recent metrics snapshot for test-node-001..."
echo ""
curl -s "${BACKEND_URL}/api/metrics/test-node-001/latest" | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 7: Get Node Summary with Aggregated Metrics
# ==============================================================================
echo "=== Test 7: Getting Node Summary ==="
echo "Getting aggregated metrics summary for the node..."
echo ""
curl -s "${BACKEND_URL}/api/metrics/test-node-001/summary" | python3 -m json.tool
echo ""
echo ""

# ==============================================================================
# Test 8: View Prometheus Metrics
# ==============================================================================
echo "=== Test 8: Viewing Prometheus Metrics ==="
echo "Retrieving first 20 lines of Prometheus-formatted metrics..."
echo "These metrics are used by Prometheus/Grafana for monitoring..."
echo ""
curl -s "${BACKEND_URL}/actuator/prometheus" | head -20
echo ""
echo "... (additional metrics omitted for brevity)"
echo ""
echo ""

# ==============================================================================
# Test Complete
# ==============================================================================
echo "================================================================================"
echo "API Testing Complete!"
echo "================================================================================"
echo ""
echo "NEXT STEPS:"
echo "  1. View Prometheus metrics at http://localhost:9090"
echo "  2. Create dashboards in Grafana at http://localhost:3000"
echo "  3. Run the fleet agent: docker run fleet-agent:latest"
echo "  4. Submit more metrics from multiple nodes for realistic data"
echo ""

# Distributed Linux Fleet Management System

## Show this project to an evaluator (copy-paste guide)

Use this section on presentation day. You only need the project folder + Docker Desktop.

### Important: which URL is the demo?

| What | URL | Notes |
|------|-----|--------|
| **Fleet demo UI (main project)** | **http://localhost:3001** | Dashboard + Onboard Node — **show this to the evaluator** |
| Grafana (monitoring only) | http://localhost:3000 | Login `admin` / `admin123` — optional |
| Backend health | http://localhost:8080/actuator/health | Should say `"status":"UP"` |
| Prometheus | http://localhost:9090 | Optional |

If the browser opens Grafana first, that is normal. Switch to **http://localhost:3001** for the real demo.

---
## Demo Onboarding (For Project Evaluation)

This project includes pre-configured demo Linux nodes running inside Docker to demonstrate the onboarding workflow.

Use the following values for onboarding:

| Field | Value |
|--------|-------|
| Hostname | demo-node-1 |
| IP Address | demo-node-1 |
| SSH Port | 22 |
| SSH Username | fleetuser |
| SSH Password | demopass |
| SSH Private Key | Leave Empty |

### Demo Explanation

For the project demonstration, these are pre-configured Linux demo nodes included with the project.

The backend connects to the node over SSH, uploads the monitoring agent, installs dependencies, configures it as a systemd service, starts the agent, and waits for the first heartbeat.

In a real deployment, these values would be replaced with the hostname/IP address and SSH credentials of an actual Linux server.

> **Note:** Do not enter random values. The backend performs a real SSH connection. Incorrect hostname, username, password, or port will cause the onboarding process to fail.




### One-time setup (do this once before presentation day)

1. Install **Docker Desktop**: https://www.docker.com/products/docker-desktop  
2. Make sure the project folder has a `.env` file. If missing, copy `.env.example` to `.env` and paste these values:

```env
POSTGRES_DB=fleetdb
POSTGRES_USER=fleetuser
POSTGRES_PASSWORD=fleetpass
GRAFANA_ADMIN_USER=admin
GRAFANA_ADMIN_PASSWORD=admin123
JWT_SECRET=change-me-in-production-use-256bit-secret
FLEET_API_KEY=dev-fleet-api-key
FLEET_DEMO_SSH_PASSWORD=demopass
FLEET_CREDENTIAL_KEY=0123456789abcdef0123456789abcdef
```

---

### Cold start on demo day (Windows)

1. Turn on the PC.
2. Start **Docker Desktop**. Wait until it says Docker is running.
3. Open the `fleet-management` folder.
4. Double-click **`START.bat`** (or in PowerShell from that folder: `.\START.bat`).
5. Wait until the window shows:
   - `Backend is healthy.`
   - `Opening DEMO UI first: http://localhost:3001`
6. Browser should open:
   - **http://localhost:3001** ← Fleet demo (use this)
   - http://localhost:3000 ← Grafana (optional)

If **3001** does not open by itself, paste this in the browser address bar:

```text
http://localhost:3001
```

---

### What to show the evaluator (step by step)

1. Open **http://localhost:3001** — Fleet dashboard.
2. Click **Onboard Node**.
3. Paste these values into the form (copy each cell):

| Field | Paste this |
|-------|------------|
| Hostname | `demo-node-1` |
| IP Address | `demo-node-1` |
| SSH Port | `22` |
| SSH Username | `fleetuser` |
| SSH Password | `demopass` |

4. Click **Start Onboarding**.
5. Wait for **Onboarding Successful**.
6. Click **Dashboard** and show `demo-node-1` online.
7. (Optional) Open Grafana: http://localhost:3000 → login `admin` / `admin123`.

You can repeat onboarding with `demo-node-2` or `demo-node-3` the same way (same username/password).

---

### Stop everything after the demo

In the project folder, run:

```bat
docker compose down
```

---

### If something goes wrong

| Problem | Fix |
|---------|-----|
| Docker not running | Start Docker Desktop, wait, run `START.bat` again |
| Only Grafana opens | Manually go to **http://localhost:3001** |
| Page not loading | Wait 1–2 minutes for first build, then refresh **http://localhost:3001** |
| Port / stuck containers | Run `docker compose down` then `START.bat` again |

---

## Quick Start

Run the launcher for your platform and everything will build, start, wait for the backend health check, seed demo data, and open the UI in your browser:

- Windows: `START.bat`
- macOS/Linux: `./START.sh`

The launcher opens:
- **Demo UI:** http://localhost:3001
- Grafana: http://localhost:3000 (admin/admin123)
- Backend health: http://localhost:8080/actuator/health
- Prometheus: http://localhost:9090

## Overview

A distributed system for monitoring and managing a fleet of Linux machines in real-time. The system enables centralized visibility into node health, system metrics, and performance data across an entire infrastructure. Each managed node runs a lightweight Python agent that periodically sends heartbeat signals and system metrics (CPU, memory, disk, uptime) to a central Spring Boot backend API. The backend detects offline nodes automatically, stores historical metrics in PostgreSQL, and exposes metrics to Prometheus for advanced monitoring and alerting. Grafana dashboards provide real-time visualization of fleet status and performance trends.

## Architecture

*See [ARCHITECTURE.md](ARCHITECTURE.md) for detailed system and sequence diagrams.*

```
┌──────────────────────────────────────────────────────────────────┐
│                   Linux Nodes (with Agent)                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐           │
│  │ Node 1       │  │ Node 2       │  │ Node N       │           │
│  │ (Ubuntu)     │  │ (CentOS)     │  │ (Debian)     │           │
│  │              │  │              │  │              │           │
│  │ Fleet Agent  │  │ Fleet Agent  │  │ Fleet Agent  │           │
│  │ - Heartbeat  │  │ - Heartbeat  │  │ - Heartbeat  │           │
│  │ - Metrics    │  │ - Metrics    │  │ - Metrics    │           │
│  └──────┬───────┘  └──────┬───────┘  └──────┬───────┘           │
└─────────┼──────────────────┼──────────────────┼──────────────────┘
          │                  │                  │
          │    Every 30 seconds (HTTP POST)     │
          ▼                  ▼                  ▼
    ┌─────────────────────────────────────────────────────┐
    │      Spring Boot Backend (Fleet Manager API)        │
    │  - REST API: /api/nodes, /api/metrics              │
    │  - Heartbeat processing & node status tracking     │
    │  - Automatic offline detection (60s threshold)     │
    │  - Spring Data JPA for data access                 │
    │  - Actuator metrics export                         │
    └─────────────────────┬───────────────────────────────┘
                          │
          ┌───────────────┼───────────────┐
          │               │               │
          ▼               ▼               ▼
    ┌──────────────┐  ┌────────────┐  ┌─────────────┐
    │  PostgreSQL  │  │ Prometheus │  │   Grafana   │
    │   Database   │  │ Metrics DB │  │ Dashboards  │
    │              │  │            │  │             │
    │ - Nodes      │  │ Scrapes    │  │ Visualizes  │
    │ - Metrics    │  │ every 15s  │  │ metrics     │
    │ - History    │  │            │  │             │
    └──────────────┘  └────────────┘  └─────────────┘
```

## Tech Stack

| Component | Technology | Purpose |
|-----------|-----------|---------|
| **Backend** | Spring Boot 3.3.0, Java 17, Spring Data JPA | REST API server for fleet management |
| **Database** | PostgreSQL 15 | Persistent storage for nodes and metrics |
| **Agent** | Python 3.11, psutil, requests, schedule | Monitoring client on each managed node |
| **Metrics** | Prometheus 2.x | Time-series metrics collection and storage |
| **Visualization** | Grafana 10.x | Dashboard and alerting UI |
| **Build** | Maven 3.9, Docker, Docker Compose | Containerization and orchestration |
| **Monitoring** | Spring Boot Actuator | Application metrics and health checks |

## Features

- **Real-time Heartbeat Monitoring**: Each agent sends a heartbeat every 30 seconds to indicate it's alive and operational
- **Automatic Online/Offline Detection**: Backend automatically marks nodes as OFFLINE after 60 seconds without a heartbeat, enabling detection of failed or disconnected nodes
- **Comprehensive Metrics Collection**: CPU usage, memory utilization, disk usage, and system uptime collection from each node
- **Historical Metrics Storage**: All metrics are persisted in PostgreSQL for trend analysis and historical reporting
- **RESTful API**: Complete REST API for registering nodes, submitting metrics, and querying fleet status
- **Prometheus Integration**: Native Prometheus metrics export via Spring Boot Actuator for advanced monitoring and alerting
- **Grafana Dashboards**: Pre-configured Grafana datasource and example dashboards for fleet visualization
- **Fully Containerized**: Docker and Docker Compose setup for easy deployment and scaling
- **Production-Ready**: Input validation, error handling, comprehensive logging, and health checks

## Project Structure

```
fleet-management/
├── backend/                          # Spring Boot backend application
│   ├── src/main/java/com/fleetmanager/
│   │   ├── FleetManagerApplication.java
│   │   ├── model/                    # JPA entities
│   │   │   ├── Node.java
│   │   │   ├── NodeStatus.java
│   │   │   └── MetricsSnapshot.java
│   │   ├── dto/                      # Data Transfer Objects
│   │   │   ├── HeartbeatRequest.java
│   │   │   └── MetricsRequest.java
│   │   ├── repository/               # Spring Data JPA repositories
│   │   │   ├── NodeRepository.java
│   │   │   └── MetricsRepository.java
│   │   ├── service/                  # Business logic
│   │   │   ├── NodeService.java
│   │   │   └── MetricsService.java
│   │   ├── controller/               # REST API endpoints
│   │   │   ├── NodeController.java
│   │   │   └── MetricsController.java
│   │   └── scheduler/                # Background tasks
│   │       └── NodeStatusScheduler.java
│   ├── src/main/resources/
│   │   └── application.properties    # Spring Boot configuration
│   ├── pom.xml                       # Maven dependencies
│   └── Dockerfile                    # Multi-stage build for backend
│
├── agent/                            # Python fleet agent
│   ├── agent.py                      # Main agent entry point
│   ├── config.py                     # Configuration constants
│   ├── heartbeat.py                  # Heartbeat and metrics sending
│   ├── metrics_collector.py          # System metrics collection
│   ├── requirements.txt              # Python dependencies
│   └── Dockerfile                    # Python agent container
│
├── monitoring/                       # Monitoring configuration
│   ├── prometheus.yml                # Prometheus scrape configuration
│   └── grafana/
│       └── provisioning/
│           └── datasources/
│               └── prometheus.yml    # Grafana datasource provisioning
│
├── docker-compose.yml                # Orchestrate all services
├── test_api.sh                       # API testing script
└── README.md                         # This file
```

## Prerequisites

- **Docker** (version 20.10+) and **Docker Compose** (version 2.0+)
  - Download from https://www.docker.com/products/docker-desktop
  
- **For running agent natively** (without Docker):
  - Python 3.9 or higher
  - pip package manager

- **For API testing**:
  - curl command-line tool
  - python3 (for JSON formatting)

## Quick Start

### 1. Clone the Repository

```bash
git clone https://github.com/yourorg/fleet-management.git
cd fleet-management
```

Copy .env.example to .env and fill in your values. Never commit .env.


### 2. Start All Services with Docker Compose

```bash
docker-compose up --build
```

This will build and start:
- PostgreSQL database (port 5432)
- Spring Boot backend API (port 8080)
- Prometheus metrics database (port 9090)
- Grafana dashboards (port 3000)
- Fleet agent (monitoring example)

### 3. Verify Backend is Running

```bash
curl http://localhost:8080/actuator/health
```

Expected response:
```json
{
  "status": "UP"
}
```

### 4. Access the Services

| Service | URL | Login |
|---------|-----|-------|
| **Backend API** | http://localhost:8080 | N/A |
| **Backend Health** | http://localhost:8080/actuator/health | N/A |
| **Prometheus** | http://localhost:9090 | N/A |
| **Grafana** | http://localhost:3000 | admin / admin123 |
| **PostgreSQL** | localhost:5432 | fleetuser / fleetpass |

### 5. Test the API

```bash
./test_api.sh
```

This runs all API endpoints and shows the responses.

## Try the onboarding demo

See **[Show this project to an evaluator](#show-this-project-to-an-evaluator-copy-paste-guide)** above for the full cold-start + onboarding steps.

`START.bat` / `docker compose up --build` also starts three simulated Linux SSH nodes (`demo-node-1`, `demo-node-2`, `demo-node-3`). Open **http://localhost:3001/nodes/onboard** and use:

| Field | Value |
|-------|-------|
| Hostname | `demo-node-1` |
| IP Address | `demo-node-1` |
| SSH Port | `22` |
| SSH Username | `fleetuser` |
| SSH Password | `demopass` (from `.env` → `FLEET_DEMO_SSH_PASSWORD`) |

Swapping in a real server’s IP and credentials works the same way.

## API Reference

All endpoints are accessible at `http://localhost:8080/api`

### Node Management Endpoints

| Method | Endpoint | Description | Request Body |
|--------|----------|-------------|---|
| **POST** | `/api/nodes/heartbeat` | Register node or send heartbeat | `{"nodeId":"...", "hostname":"...", "ipAddress":"...", "osInfo":"..."}` |
| **GET** | `/api/nodes` | Get all registered nodes | N/A |
| **GET** | `/api/nodes/{nodeId}` | Get specific node by ID | N/A |
| **GET** | `/api/nodes/status/{status}` | Get nodes by status (ONLINE/OFFLINE) | N/A |
| **GET** | `/api/nodes/count` | Get node count statistics | N/A |

### Metrics Endpoints

| Method | Endpoint | Description | Request Body |
|--------|----------|-------------|---|
| **POST** | `/api/metrics` | Submit system metrics | `{"nodeId":"...", "hostname":"...", "cpuUsagePercent":45.5, "memoryUsedMb":2048, ...}` |
| **GET** | `/api/metrics/{nodeId}` | Get last 10 metrics for node | N/A |
| **GET** | `/api/metrics/{nodeId}/latest` | Get latest metrics snapshot | N/A |
| **GET** | `/api/metrics/{nodeId}/summary` | Get aggregated metrics summary | N/A |

### Example: Register a Node

```bash
curl -X POST http://localhost:8080/api/nodes/heartbeat \
  -H "Content-Type: application/json" \
  -d '{
    "nodeId": "node-001",
    "hostname": "ubuntu-server",
    "ipAddress": "192.168.1.100",
    "osInfo": "Ubuntu 22.04"
  }'
```

### Example: Submit Metrics

```bash
curl -X POST http://localhost:8080/api/metrics \
  -H "Content-Type: application/json" \
  -d '{
    "nodeId": "node-001",
    "hostname": "ubuntu-server",
    "ipAddress": "192.168.1.100",
    "osInfo": "Ubuntu 22.04",
    "cpuUsagePercent": 45.5,
    "memoryUsedMb": 2048,
    "memoryTotalMb": 8192,
    "diskUsedGb": 50.0,
    "diskTotalGb": 200.0,
    "uptimeSeconds": 86400
  }'
```

## Grafana Setup

### Step 1: Access Grafana

1. Open http://localhost:3000 in your browser
2. Login with username `admin` and password `admin123`
3. You'll be prompted to change the password (optional)

### Step 2: Verify Prometheus Datasource

1. Click **Configuration** (gear icon) in the left sidebar
2. Select **Data Sources**
3. You should see "Prometheus" is already configured
4. Click on "Prometheus" to verify the connection
5. Click **Save & Test** button - should show "Data source is working"

### Step 3: Create a Dashboard

1. Click **+ (Create)** in the left sidebar
2. Select **Dashboard**
3. Click **Add Panel**

### Step 4: Add CPU Usage Panel

1. In the query section, select **Prometheus** datasource
2. In the "Metrics browser", search for: `jvm_process_cpu_usage`
3. Set the title to "Backend CPU Usage"
4. Click **Apply**

### Step 5: Add Memory Usage Panel

1. Click **Add Panel** again
2. Search for: `jvm_memory_used_bytes{area="heap"}`
3. Set the title to "JVM Heap Memory"
4. Click **Apply**

### Step 6: Add Node Count Panel

1. Click **Add Panel**
2. Search for: `http_requests_total{endpoint="/api/nodes"}`
3. Set title to "Fleet Node Registrations"
4. Click **Apply**

### Step 7: Save Dashboard

1. Click **Save Dashboard** (top right)
2. Enter name: "Fleet Management Overview"
3. Click **Save**

## Running Agent Natively (without Docker)

To run the fleet agent directly on a Linux machine (not in a container):

### Step 1: Install Python Dependencies

```bash
cd agent
pip install -r requirements.txt
```

### Step 2: Configure Backend URL (if not localhost)

Edit `config.py` and change:
```python
SERVER_URL: str = "http://your-backend-ip:8080"
```

### Step 3: Run the Agent

```bash
python agent.py
```

You should see output like:
```
2026-05-26 14:30:45 [INFO] fleet_agent: Fleet Agent starting up...
2026-05-26 14:30:45 [INFO] fleet_agent: Node ID: ubuntu-01_a3f2c1d8-9e4b-4c67-8f5e-2a1b9c3d4e5f
2026-05-26 14:30:45 [INFO] fleet_agent: Reporting to server: http://localhost:8080
2026-05-26 14:30:45 [INFO] fleet_agent: Setting up schedules...
2026-05-26 14:30:45 [INFO] fleet_agent: Schedules configured successfully
2026-05-26 14:30:46 [INFO] fleet_agent: Heartbeat sent successfully
2026-05-26 14:30:46 [INFO] fleet_agent: Metrics sent: CPU=45.2%, Memory=4096MB
```

### Step 4: Run Multiple Agents

To simulate a fleet of multiple nodes:

```bash
# Terminal 1
SERVER_URL=http://localhost:8080 python agent.py

# Terminal 2 (different node)
SERVER_URL=http://localhost:8080 python agent.py

# Terminal 3 (etc.)
SERVER_URL=http://localhost:8080 python agent.py
```

Each agent will generate a unique Node ID and register independently.

## How Online/Offline Detection Works

The system uses a **heartbeat-based approach** to detect node status:

1. **Heartbeat Interval**: Each agent sends a heartbeat POST request every 30 seconds to `/api/nodes/heartbeat` to indicate it's alive.

2. **Timestamp Tracking**: The backend stores the `lastHeartbeat` timestamp for each node in PostgreSQL when a heartbeat is received.

3. **Automatic Offline Detection**: A scheduled background task (`NodeStatusScheduler`) runs every 30 seconds and checks all nodes:
   - For each ONLINE node, it checks: `now - lastHeartbeat > 60 seconds`?
   - If true, the node is marked as OFFLINE (status changed in database)

4. **Offline Threshold**: The 60-second threshold provides a good balance:
   - Tolerates 1-2 missed heartbeats (accounting for network hiccups)
   - Detects node failures within ~1 minute of occurrence
   - Prevents false positives from temporary network delays

5. **Recovery**: When a node comes back online, it sends a heartbeat, and the backend immediately marks it as ONLINE again.

**Example Timeline**:
```
14:00:00 - Agent sends heartbeat (lastHeartbeat = 14:00:00)
14:00:30 - Agent sends heartbeat (lastHeartbeat = 14:00:30)
14:01:00 - Agent sends heartbeat (lastHeartbeat = 14:01:00)
14:01:30 - Node crashes, no heartbeat sent
14:02:00 - Node still down, no heartbeat sent
14:02:30 - Scheduler checks: now - 14:01:00 = 90 seconds > 60 seconds
          → Mark node as OFFLINE
14:03:00 - Scheduler confirms: node is still OFFLINE
14:03:30 - Node restarts, sends heartbeat
          → Mark node as ONLINE again
```

## Engineering Design Decisions

- **Flyway over ddl-auto**: We use Flyway for database migrations instead of Hibernate's `ddl-auto=update`. This ensures schema changes are version-controlled, deterministic, and safe for production environments, preventing accidental data loss or schema drift.
- **Token Bucket Rate Limiting**: Implemented via Bucket4j, it protects the backend from abusive or malfunctioning agents sending excessive POST requests, ensuring system stability and fair resource allocation across nodes.
- **Persistent NODE_ID**: The agent generates and stores a UUID locally. If the container restarts, it reuses this ID. This ensures the backend recognizes the node as the same entity rather than creating a duplicate record on every restart.
- **Scheduler for Offline Detection (Instead of TTL)**: Using a background `NodeStatusScheduler` rather than database TTL (Time-To-Live) allows us to explicitly track historical state changes, easily broadcast "node offline" events, and maintain a permanent audit trail of nodes in PostgreSQL.

## Stopping Services

To stop all running services:

```bash
docker-compose down
```

To stop and remove volumes (WARNING: deletes database data):

```bash
docker-compose down -v
```

## Troubleshooting

### Backend won't start
```bash
# Check if port 8080 is already in use
lsof -i :8080
# View backend logs
docker-compose logs -f backend
```

### PostgreSQL connection error
```bash
# Verify postgres is healthy
docker-compose logs postgres
# Check if healthcheck passed
docker ps | grep fleet-postgres
```

### Agent can't reach backend
- Ensure backend is running: `curl http://localhost:8080/actuator/health`
- Check agent logs: `docker-compose logs agent`
- Verify network: `docker network ls | grep fleet-network`

### Prometheus not scraping metrics
- Check Prometheus UI: http://localhost:9090/targets
- Verify backend is responding: `curl http://localhost:8080/actuator/prometheus`

## Development

### Building Backend Locally

```bash
cd backend
mvn clean install
java -jar target/fleet-backend-*.jar
```

### Building Agent Locally

```bash
cd agent
python3 -m venv venv
source venv/bin/activate  # On Windows: venv\Scripts\activate
pip install -r requirements.txt
python agent.py
```

## Performance Considerations

- **Heartbeat Interval**: Currently 30 seconds. Decrease for faster detection, increase to reduce load
- **Metrics Interval**: Currently 30 seconds. Lower values = more data but higher overhead
- **Offline Threshold**: Currently 60 seconds. Adjust based on your network reliability
- **Database**: PostgreSQL auto-creates indexes on nodeId for fast queries
- **Prometheus**: Scrapes every 15 seconds; adjust `monitoring/prometheus.yml` if needed

## License

[Your License Here]

## Author

**SETU by Zoho Nagpur** | Fleet Management Team  
Your College Name / Organization

For questions or issues, please contact the development team.

---

**Last Updated**: May 26, 2026  
**Version**: 1.0.0

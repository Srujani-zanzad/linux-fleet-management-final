# System Architecture

## Full System Architecture

```mermaid
flowchart TD
    subgraph Network ["Docker Bridge Network (fleet-network)"]
        subgraph Agents["Fleet Agent Nodes (Python)"]
            A1[Agent 1]
            A2[Agent 2]
            AN[Agent N]
        end

        subgraph BackendSys["Spring Boot Backend"]
            API[REST API Controller]
            SCH[NodeStatusScheduler\n(Runs every 60s)]
            ACT[Actuator Endpoint]
        end

        subgraph DB["Database"]
            PG[(PostgreSQL)]
        end

        subgraph Monitoring["Monitoring Stack"]
            PROM[Prometheus\n(Scrapes every 15s)]
            GRAF[Grafana\n(Queries Prometheus)]
        end

        %% Connections
        A1 & A2 & AN -- "HTTP POST\n(Heartbeats & Metrics)" --> API
        API -- "Read/Write" --> PG
        SCH -- "Mark Offline" --> PG
        
        PROM -- "HTTP GET\n/actuator/prometheus" --> ACT
        GRAF -- "PromQL Queries" --> PROM
    end
```

## Heartbeat Sequence Diagram

```mermaid
sequenceDiagram
    participant Agent
    participant Backend
    participant PostgreSQL
    participant Scheduler

    Agent->>Backend: POST /api/nodes/heartbeat {nodeId, hostname, ip, os}
    Backend->>PostgreSQL: UPSERT node record, set status=ONLINE, lastHeartbeat=now
    Backend-->>Agent: 200 OK {node entity}
    
    loop Every 60s
        Scheduler->>PostgreSQL: UPDATE nodes SET status=OFFLINE WHERE lastHeartbeat < now-300s
    end
```

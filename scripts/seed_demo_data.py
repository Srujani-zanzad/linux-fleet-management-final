import os
import sys
import time
from datetime import datetime, timedelta, timezone
from typing import List, Tuple

import psycopg2
from psycopg2 import sql


DB_HOST = os.environ.get("SPRING_DATASOURCE_URL", "jdbc:postgresql://localhost:5432/fleetdb")
DB_NAME = "fleetdb"
DB_USER = os.environ.get("SPRING_DATASOURCE_USERNAME", "fleetuser")
DB_PASSWORD = os.environ.get("SPRING_DATASOURCE_PASSWORD", "fleetpass")


def parse_db_url(url: str) -> Tuple[str, str, str]:
    if not url.startswith("jdbc:postgresql://"):
        return "localhost", DB_NAME, DB_USER
    without_prefix = url[len("jdbc:postgresql://") :]
    host_port, dbname = without_prefix.split("/", 1) if "/" in without_prefix else (without_prefix, DB_NAME)
    host = host_port.split(":", 1)[0]
    if dbname:
        return host, dbname, DB_USER
    return host, DB_NAME, DB_USER


HOST, DATABASE, USER = parse_db_url(DB_HOST)

NODE_DEFINITIONS = [
    {"node_id": "web-01", "hostname": "web-01", "ip_address": "10.0.0.11", "os_info": "Ubuntu 22.04 LTS", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=15)},
    {"node_id": "web-02", "hostname": "web-02", "ip_address": "10.0.0.12", "os_info": "Ubuntu 22.04 LTS", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=25)},
    {"node_id": "db-primary", "hostname": "db-primary", "ip_address": "10.0.0.21", "os_info": "Debian 12", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=8)},
    {"node_id": "cache-01", "hostname": "cache-01", "ip_address": "10.0.0.31", "os_info": "Rocky Linux 9", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=5)},
    {"node_id": "worker-01", "hostname": "worker-01", "ip_address": "10.0.0.41", "os_info": "Amazon Linux 2023", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=22)},
    {"node_id": "worker-02", "hostname": "worker-02", "ip_address": "10.0.0.42", "os_info": "Amazon Linux 2023", "status": "ONLINE", "last_heartbeat_offset": timedelta(seconds=28)},
    {"node_id": "monitoring-01", "hostname": "monitoring-01", "ip_address": "10.0.0.51", "os_info": "Ubuntu 24.04", "status": "OFFLINE", "last_heartbeat_offset": timedelta(minutes=23)},
    {"node_id": "api-gateway", "hostname": "api-gateway", "ip_address": "10.0.0.61", "os_info": "CentOS Stream 9", "status": "OFFLINE", "last_heartbeat_offset": timedelta(minutes=37)},
]


def connect():
    return psycopg2.connect(
        host=HOST,
        dbname=DATABASE,
        user=USER,
        password=DB_PASSWORD,
        port=5432,
    )


def ensure_schema(conn):
    with conn.cursor() as cur:
        cur.execute("""
            CREATE TABLE IF NOT EXISTS nodes (
                id BIGSERIAL PRIMARY KEY,
                node_id VARCHAR(255) UNIQUE NOT NULL,
                hostname VARCHAR(255),
                ip_address VARCHAR(255),
                os_info VARCHAR(255),
                status VARCHAR(50),
                last_heartbeat TIMESTAMP,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                registered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
            )
        """)
        cur.execute("""
            CREATE TABLE IF NOT EXISTS metrics_snapshots (
                id BIGSERIAL PRIMARY KEY,
                node_id VARCHAR(255) NOT NULL,
                cpu_usage_percent DOUBLE PRECISION,
                memory_used_mb INTEGER,
                memory_total_mb INTEGER,
                disk_used_gb DOUBLE PRECISION,
                disk_total_gb DOUBLE PRECISION,
                uptime_seconds BIGINT,
                collected_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                FOREIGN KEY (node_id) REFERENCES nodes(node_id)
            )
        """)
    conn.commit()


def insert_nodes(conn) -> List[str]:
    inserted_ids: List[str] = []
    skipped_ids: List[str] = []
    now = datetime.now(timezone.utc).replace(microsecond=0)

    with conn.cursor() as cur:
        for definition in NODE_DEFINITIONS:
            cur.execute("SELECT 1 FROM nodes WHERE node_id = %s", (definition["node_id"],))
            if cur.fetchone():
                skipped_ids.append(definition["node_id"])
                continue

            registered_at = now - timedelta(days=7)
            last_heartbeat = now - definition["last_heartbeat_offset"]
            cur.execute(
                """
                INSERT INTO nodes (node_id, hostname, ip_address, os_info, status, last_heartbeat, created_at, registered_at)
                VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
                """,
                (
                    definition["node_id"],
                    definition["hostname"],
                    definition["ip_address"],
                    definition["os_info"],
                    definition["status"],
                    last_heartbeat,
                    last_heartbeat,
                    registered_at,
                ),
            )
            inserted_ids.append(definition["node_id"])

    conn.commit()
    return inserted_ids, skipped_ids


def insert_metrics(conn, inserted_ids: List[str]) -> int:
    count = 0
    now = datetime.now(timezone.utc).replace(microsecond=0)

    for node_id in inserted_ids:
        definition = next(item for item in NODE_DEFINITIONS if item["node_id"] == node_id)
        base_cpu = {"web-01": 22, "web-02": 31, "db-primary": 46, "cache-01": 18, "worker-01": 54, "worker-02": 39, "monitoring-01": 25, "api-gateway": 33}[node_id]
        memory_base = {"web-01": 70, "web-02": 63, "db-primary": 81, "cache-01": 58, "worker-01": 72, "worker-02": 64, "monitoring-01": 48, "api-gateway": 67}[node_id]
        disk_base = {"web-01": 45, "web-02": 40, "db-primary": 62, "cache-01": 35, "worker-01": 55, "worker-02": 48, "monitoring-01": 41, "api-gateway": 38}[node_id]

        with conn.cursor() as cur:
            for minute_index in range(50):
                timestamp = now - timedelta(minutes=49 - minute_index)
                cpu = base_cpu + ((minute_index % 7) - 3) * 3
                if node_id == "db-primary" and minute_index == 20:
                    cpu = 95
                elif node_id == "web-01" and minute_index == 34:
                    cpu = 88
                memory = min(95, max(20, memory_base + ((minute_index % 5) - 2) * 2))
                disk = min(92, max(20, disk_base + ((minute_index % 6) - 3) * 2))
                memory_used_mb = int(memory * 12.8)
                memory_total_mb = 1024
                disk_used_gb = round(disk * 0.8, 2)
                disk_total_gb = 100.0
                uptime_seconds = 3600 + minute_index * 60 + (minute_index % 3) * 15

                cur.execute(
                    """
                    INSERT INTO metrics_snapshots (
                        node_id, cpu_usage_percent, memory_used_mb, memory_total_mb,
                        disk_used_gb, disk_total_gb, uptime_seconds, collected_at
                    ) VALUES (%s, %s, %s, %s, %s, %s, %s, %s)
                    """,
                    (
                        node_id,
                        cpu,
                        memory_used_mb,
                        memory_total_mb,
                        disk_used_gb,
                        disk_total_gb,
                        uptime_seconds,
                        timestamp,
                    ),
                )
                count += 1
    conn.commit()
    return count


def main() -> int:
    try:
        conn = connect()
    except Exception as exc:
        print(f"Unable to connect to PostgreSQL: {exc}", file=sys.stderr)
        return 1

    try:
        ensure_schema(conn)
        inserted_ids, skipped_ids = insert_nodes(conn)
        metrics_count = insert_metrics(conn, inserted_ids)
        print(f"Seed summary: inserted_nodes={len(inserted_ids)}, skipped_nodes={len(skipped_ids)}, inserted_metrics={metrics_count}")
        if inserted_ids:
            print(f"Inserted nodes: {', '.join(inserted_ids)}")
        if skipped_ids:
            print(f"Skipped nodes: {', '.join(skipped_ids)}")
    finally:
        conn.close()

    return 0


if __name__ == "__main__":
    sys.exit(main())

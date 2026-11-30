#!/bin/bash
# Minimal systemctl shim for demo-node containers (no real systemd).
# Supports the onboard flow: daemon-reload + enable --now fleet-agent.service
set -euo pipefail

UNIT_FILE="/etc/systemd/system/fleet-agent.service"
PID_FILE="/var/lib/fleet-agent/fleet-agent.pid"
LOG_FILE="/var/log/fleet-agent/agent.log"

start_fleet_agent() {
  if [[ ! -f "$UNIT_FILE" ]]; then
    echo "Unit file not found: $UNIT_FILE" >&2
    exit 1
  fi

  mkdir -p /var/lib/fleet-agent /var/log/fleet-agent

  # Stop any previous shim-managed agent before restarting
  if [[ -f "$PID_FILE" ]]; then
    kill "$(cat "$PID_FILE")" 2>/dev/null || true
    rm -f "$PID_FILE"
  fi

  local working_dir exec_start
  working_dir="$(grep -E '^WorkingDirectory=' "$UNIT_FILE" | head -n1 | cut -d= -f2-)"
  exec_start="$(grep -E '^ExecStart=' "$UNIT_FILE" | head -n1 | cut -d= -f2-)"

  if [[ -z "$exec_start" ]]; then
    echo "ExecStart missing from $UNIT_FILE" >&2
    exit 1
  fi

  # Export Environment= lines from the unit
  while IFS= read -r line; do
    export "${line#Environment=}"
  done < <(grep -E '^Environment=' "$UNIT_FILE" || true)

  if [[ -n "$working_dir" ]]; then
    cd "$working_dir"
  fi

  nohup bash -c "$exec_start" >>"$LOG_FILE" 2>&1 &
  echo $! >"$PID_FILE"
  echo "Started fleet-agent (pid $(cat "$PID_FILE"))"
}

case "${1:-}" in
  daemon-reload)
    exit 0
    ;;
  enable|start|restart)
    # handle: systemctl enable --now fleet-agent.service
    #         systemctl start fleet-agent.service
    if [[ "$*" == *fleet-agent* ]] || [[ "${2:-}" == *fleet-agent* ]] || [[ "${3:-}" == *fleet-agent* ]]; then
      start_fleet_agent
      exit 0
    fi
    exit 0
    ;;
  status)
    if [[ -f "$PID_FILE" ]] && kill -0 "$(cat "$PID_FILE")" 2>/dev/null; then
      echo "active (running)"
      exit 0
    fi
    echo "inactive (dead)"
    exit 3
    ;;
  *)
    exit 0
    ;;
esac

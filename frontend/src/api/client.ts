export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
}

export interface NodeResponse {
  nodeId: string;
  hostname: string;
  ipAddress: string;
  osInfo: string;
  status: 'ONLINE' | 'OFFLINE' | string;
  lastHeartbeat: string | null;
  registeredAt: string | null;
}

export interface NodeCountResponse {
  total: number;
  online: number;
  offline: number;
}

export interface MetricsSnapshotResponse {
  cpuUsagePercent: number | null;
  memoryUsagePercent: number | null;
  diskUsagePercent: number | null;
  uptimeSeconds: number | null;
  collectedAt: string | null;
}

export interface MetricsSummaryResponse {
  nodeId: string;
  latestCpu: number | null;
  latestMemoryPercent: number | null;
  latestDiskPercent: number | null;
  snapshotCount: number;
}

export interface TimelineEventResponse {
  eventId: string;
  nodeId: string;
  hostname: string;
  eventType: string;
  timestamp: string | null;
  details: string;
}

export interface NodeOnboardingRequest {
  hostname: string;
  ipAddress: string;
  sshPort?: number;
  sshUsername: string;
  sshPassword?: string;
  sshPrivateKey?: string;
}

export interface OnboardingResult {
  status: string;
  nodeId: string;
  log: string[];
}

export interface NodeAction {
  id: number;
  nodeId: string;
  action: string;
  command: string;
  requestedBy: string;
  timestamp: string;
  result: string;
  log: string;
}

export interface CommandRequest {
  command: string;
}

async function request<T>(input: string, init?: RequestInit): Promise<T> {
  const response = await fetch(input, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers || {}),
    },
  });

  if (!response.ok) {
    throw new Error(`Request failed: ${response.status}`);
  }

  return response.json() as Promise<T>;
}

export async function getNodeCounts(): Promise<NodeCountResponse> {
  return request<NodeCountResponse>('/api/nodes/count');
}

export async function getNodes(page = 0, size = 50): Promise<Page<NodeResponse>> {
  return request<Page<NodeResponse>>(`/api/nodes?page=${page}&size=${size}`);
}

export async function getMetrics(nodeId: string, page = 0, size = 20): Promise<Page<MetricsSnapshotResponse>> {
  return request<Page<MetricsSnapshotResponse>>(`/api/metrics/${nodeId}?page=${page}&size=${size}`);
}

export async function getMetricsSummary(nodeId: string): Promise<MetricsSummaryResponse> {
  return request<MetricsSummaryResponse>(`/api/metrics/${nodeId}/summary`);
}

export async function getTimeline(hours = 24): Promise<TimelineEventResponse[]> {
  return request<TimelineEventResponse[]>(`/api/timeline?hours=${hours}`);
}

export async function onboardNode(req: NodeOnboardingRequest): Promise<OnboardingResult> {
  return request<OnboardingResult>('/api/nodes/onboard', {
    method: 'POST',
    body: JSON.stringify(req),
  });
}

export async function getActionHistory(nodeId: string): Promise<NodeAction[]> {
  return request<NodeAction[]>(`/api/nodes/${nodeId}/actions`);
}

export async function restartAgent(nodeId: string): Promise<NodeAction> {
  return request<NodeAction>(`/api/nodes/${nodeId}/actions/restart-agent`, { method: 'POST' });
}

export async function rebootNode(nodeId: string): Promise<NodeAction> {
  return request<NodeAction>(`/api/nodes/${nodeId}/actions/reboot`, { method: 'POST' });
}

export async function runCommand(nodeId: string, req: CommandRequest): Promise<NodeAction> {
  return request<NodeAction>(`/api/nodes/${nodeId}/actions/run-command`, {
    method: 'POST',
    body: JSON.stringify(req),
  });
}

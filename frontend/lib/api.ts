const API_BASE = '/api';

export async function fetchProjects() {
  const res = await fetch(`${API_BASE}/projects`);
  return res.json();
}

export async function fetchProject(id: string) {
  const res = await fetch(`${API_BASE}/projects/${id}`);
  return res.json();
}

export async function createProject(title: string, intent: string) {
  const res = await fetch(`${API_BASE}/projects`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ title, intent }),
  });
  return res.json();
}

export async function runPipeline(projectId: string) {
  const res = await fetch(`${API_BASE}/projects/${projectId}/run`, {
    method: 'POST',
  });
  return res.json();
}

export async function fetchPipelineStatus(projectId: string) {
  const res = await fetch(`${API_BASE}/projects/${projectId}/status`);
  return res.json();
}

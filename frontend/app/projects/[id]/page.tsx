'use client';

import { useEffect, useState, useCallback } from 'react';
import { useParams, useRouter } from 'next/navigation';
import PipelineProgress from '@/components/PipelineProgress';
import ScriptViewer from '@/components/ScriptViewer';
import CharacterCards from '@/components/CharacterCards';
import StoryboardList from '@/components/StoryboardList';

interface ProjectData {
  id: number;
  title: string;
  intent: string;
  status: string;
  createdAt: string;
  script?: {
    id: number;
    content: string;
    synopsis: string;
    version: number;
  };
  characters?: Array<{
    id: number;
    name: string;
    appearance: string;
    personality: string;
    background: string;
  }>;
  scenes?: Array<{
    id: number;
    sceneIndex: number;
    description: string;
    location: string;
    timeOfDay: string;
    storyboards: Array<{
      id: number;
      shotIndex: number;
      cameraAngle: string;
      description: string;
      dialogue: string;
      prompt: string;
    }>;
  }>;
  pipelineStatus?: Record<string, string>;
}

export default function ProjectDetail() {
  const params = useParams();
  const router = useRouter();
  const projectId = params.id as string;

  const [project, setProject] = useState<ProjectData | null>(null);
  const [pipelineStatus, setPipelineStatus] = useState<Record<string, string>>({});
  const [loading, setLoading] = useState(true);
  const [running, setRunning] = useState(false);

  const fetchProject = useCallback(async () => {
    try {
      const res = await fetch(`/api/projects/${projectId}`);
      const data = await res.json();
      setProject(data);
      if (data.pipelineStatus) {
        setPipelineStatus(data.pipelineStatus);
      }
    } catch (err) {
      console.error('Failed to fetch project:', err);
    } finally {
      setLoading(false);
    }
  }, [projectId]);

  useEffect(() => {
    if (projectId) {
      fetchProject();
    }
  }, [fetchProject, projectId]);

  useEffect(() => {
    if (!running || !projectId) return;

    const wsProtocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
    const wsHost = 'localhost:8080';
    const ws = new WebSocket(`${wsProtocol}//${wsHost}/ws/pipeline?projectId=${projectId}`);

    ws.onmessage = (event) => {
      const data = JSON.parse(event.data);
      if (data.type === 'PROGRESS') {
        setPipelineStatus((prev) => ({
          ...prev,
          [data.step]: data.status,
        }));
      } else if (data.type === 'COMPLETE') {
        setRunning(false);
        fetchProject();
      }
    };

    ws.onerror = () => {
      setRunning(false);
    };

    return () => ws.close();
  }, [running, projectId, fetchProject]);

  const handleRun = async () => {
    if (!projectId) return;
    setRunning(true);
    setPipelineStatus({ SCRIPT: 'RUNNING', CHARACTER: 'PENDING', STORYBOARD: 'PENDING', IMAGE: 'PENDING' });
    try {
      await fetch(`/api/projects/${projectId}/run`, { method: 'POST' });
    } catch (err) {
      console.error('Failed to start pipeline:', err);
      setRunning(false);
    }
  };

  if (loading || !projectId) {
    return (
      <main className="min-h-screen p-8">
        <p className="text-gray-500">加载中...</p>
      </main>
    );
  }

  if (!project) {
    return (
      <main className="min-h-screen p-8">
        <p className="text-red-500">项目不存在</p>
      </main>
    );
  }

  const isCompleted = Object.values(pipelineStatus).every((s) => s === 'SUCCESS');
  const hasResults = project.script || (project.characters && project.characters.length > 0);

  return (
    <main className="min-h-screen p-8">
      <div className="max-w-6xl mx-auto">
        <div className="flex items-center justify-between mb-6">
          <div>
            <button
              onClick={() => router.push('/')}
              className="text-gray-500 hover:text-gray-700 mb-2"
            >
              &larr; 返回首页
            </button>
            <h1 className="text-3xl font-bold">{project.title || '未命名项目'}</h1>
          </div>
          <button
            onClick={handleRun}
            disabled={running}
            className="bg-green-600 text-white px-6 py-2 rounded-lg hover:bg-green-700 transition-colors disabled:bg-gray-400"
          >
            {running ? '生成中...' : isCompleted ? '重新生成' : '开始生成'}
          </button>
        </div>

        <div className="bg-gray-50 rounded-lg p-4 mb-6">
          <p className="text-sm text-gray-500">创作意图</p>
          <p className="mt-1">{project.intent}</p>
        </div>

        <PipelineProgress status={pipelineStatus} />

        {hasResults && (
          <div className="mt-8 space-y-8">
            {project.script && <ScriptViewer script={project.script} />}
            {project.characters && project.characters.length > 0 && (
              <CharacterCards characters={project.characters} />
            )}
            {project.scenes && project.scenes.length > 0 && (
              <StoryboardList scenes={project.scenes} />
            )}
          </div>
        )}
      </div>
    </main>
  );
}

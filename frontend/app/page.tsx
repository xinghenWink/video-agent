'use client';

import { useEffect, useState } from 'react';
import Link from 'next/link';

interface Project {
  id: number;
  title: string;
  intent: string;
  status: string;
  createdAt: string;
}

export default function Home() {
  const [projects, setProjects] = useState<Project[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    fetch('/api/projects')
      .then((res) => res.json())
      .then((data) => {
        setProjects(data);
        setLoading(false);
      })
      .catch(() => setLoading(false));
  }, []);

  return (
    <main className="min-h-screen p-8">
      <div className="max-w-4xl mx-auto">
        <div className="flex items-center justify-between mb-8">
          <h1 className="text-3xl font-bold">Video Agent</h1>
          <Link
            href="/projects/new"
            className="bg-blue-600 text-white px-6 py-2 rounded-lg hover:bg-blue-700 transition-colors"
          >
            创建新项目
          </Link>
        </div>

        {loading ? (
          <p className="text-gray-500">加载中...</p>
        ) : projects.length === 0 ? (
          <div className="text-center py-16 text-gray-400">
            <p className="text-lg">还没有项目</p>
            <p className="mt-2">点击上方按钮创建你的第一个AI短剧</p>
          </div>
        ) : (
          <div className="space-y-4">
            {projects.map((project) => (
              <Link
                key={project.id}
                href={`/projects/${project.id}`}
                className="block p-6 bg-white rounded-lg shadow hover:shadow-md transition-shadow"
              >
                <div className="flex items-center justify-between">
                  <h2 className="text-xl font-semibold">{project.title || '未命名项目'}</h2>
                  <span
                    className={`px-3 py-1 rounded text-sm ${
                      project.status === 'COMPLETED'
                        ? 'bg-green-100 text-green-700'
                        : project.status === 'RUNNING'
                        ? 'bg-blue-100 text-blue-700'
                        : project.status === 'FAILED'
                        ? 'bg-red-100 text-red-700'
                        : 'bg-gray-100 text-gray-700'
                    }`}
                  >
                    {project.status}
                  </span>
                </div>
                <p className="text-gray-500 mt-2 line-clamp-2">{project.intent}</p>
                <p className="text-gray-400 text-sm mt-2">
                  {new Date(project.createdAt).toLocaleString('zh-CN')}
                </p>
              </Link>
            ))}
          </div>
        )}
      </div>
    </main>
  );
}

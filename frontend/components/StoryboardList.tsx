'use client';

import { useState } from 'react';

interface Storyboard {
  id: number;
  shotIndex: number;
  cameraAngle: string;
  description: string;
  dialogue: string;
  prompt: string;
  imageUrl?: string;
}

interface Scene {
  id: number;
  sceneIndex: number;
  description: string;
  location: string;
  timeOfDay: string;
  storyboards: Storyboard[];
}

interface StoryboardListProps {
  scenes: Scene[];
}

export default function StoryboardList({ scenes }: StoryboardListProps) {
  const [expandedScene, setExpandedScene] = useState<number | null>(scenes[0]?.id ?? null);

  return (
    <div>
      <h2 className="text-lg font-semibold mb-4">分镜脚本</h2>
      <div className="space-y-4">
        {scenes.map((scene) => (
          <div key={scene.id} className="bg-white rounded-lg shadow">
            <div
              className="flex items-center justify-between p-4 cursor-pointer"
              onClick={() => setExpandedScene(expandedScene === scene.id ? null : scene.id)}
            >
              <div className="flex items-center gap-3">
                <span className="bg-purple-100 text-purple-700 text-xs px-2 py-1 rounded">
                  场景 {scene.sceneIndex}
                </span>
                <span className="text-gray-600 text-sm">
                  {scene.location} · {scene.timeOfDay}
                </span>
              </div>
              <span className="text-gray-400">
                {expandedScene === scene.id ? '▼' : '▶'}
              </span>
            </div>

            {expandedScene === scene.id && scene.storyboards.length > 0 && (
              <div className="border-t">
                <div className="overflow-x-auto">
                  <div className="flex gap-4 p-4 min-w-max">
                    {scene.storyboards.map((shot) => (
                      <div
                        key={shot.id}
                        className="w-80 flex-shrink-0 border rounded-lg overflow-hidden"
                      >
                        <div className="bg-gray-100 aspect-video flex items-center justify-center overflow-hidden">
                          {shot.imageUrl ? (
                            <img
                              src={shot.imageUrl}
                              alt={`Shot ${shot.shotIndex}`}
                              className="w-full h-full object-cover"
                            />
                          ) : (
                            <span className="text-gray-400 text-sm">
                              {shot.cameraAngle || '分镜图'}
                            </span>
                          )}
                        </div>
                        <div className="p-3">
                          <div className="flex items-center gap-2 mb-2">
                            <span className="bg-gray-200 text-gray-600 text-xs px-2 py-0.5 rounded">
                              镜头 {shot.shotIndex}
                            </span>
                            <span className="text-xs text-gray-500">{shot.cameraAngle}</span>
                          </div>
                          <p className="text-sm text-gray-700 mb-2">{shot.description}</p>
                          {shot.dialogue && (
                            <p className="text-sm text-blue-600 italic mb-2">
                              &ldquo;{shot.dialogue}&rdquo;
                            </p>
                          )}
                          {shot.prompt && (
                            <details className="mt-2">
                              <summary className="text-xs text-gray-400 cursor-pointer hover:text-gray-600">
                                AI Prompt
                              </summary>
                              <p className="text-xs text-gray-500 mt-1 bg-gray-50 p-2 rounded">
                                {shot.prompt}
                              </p>
                            </details>
                          )}
                        </div>
                      </div>
                    ))}
                  </div>
                </div>
              </div>
            )}
          </div>
        ))}
      </div>
    </div>
  );
}

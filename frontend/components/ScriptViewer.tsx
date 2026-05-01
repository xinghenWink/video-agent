'use client';

import { useState } from 'react';

interface ScriptViewerProps {
  script: {
    id: number;
    content: string;
    synopsis: string;
    version: number;
  };
}

export default function ScriptViewer({ script }: ScriptViewerProps) {
  const [expanded, setExpanded] = useState(true);

  let parsedContent = null;
  try {
    parsedContent = JSON.parse(script.content);
  } catch {
    // content might not be valid JSON
  }

  return (
    <div className="bg-white rounded-lg shadow">
      <div
        className="flex items-center justify-between p-4 cursor-pointer"
        onClick={() => setExpanded(!expanded)}
      >
        <div>
          <h2 className="text-lg font-semibold">
            剧本 {parsedContent?.title ? `- ${parsedContent.title}` : ''}
          </h2>
          {script.synopsis && (
            <p className="text-gray-500 text-sm mt-1">{script.synopsis}</p>
          )}
        </div>
        <span className="text-gray-400">{expanded ? '▼' : '▶'}</span>
      </div>

      {expanded && parsedContent?.scenes && (
        <div className="border-t divide-y">
          {parsedContent.scenes.map((scene: any, index: number) => (
            <div key={index} className="p-4">
              <div className="flex items-center gap-2 mb-2">
                <span className="bg-blue-100 text-blue-700 text-xs px-2 py-1 rounded">
                  场景 {scene.sceneIndex || index + 1}
                </span>
                {scene.location && (
                  <span className="text-gray-500 text-sm">{scene.location}</span>
                )}
                {scene.timeOfDay && (
                  <span className="text-gray-400 text-sm">· {scene.timeOfDay}</span>
                )}
              </div>
              {scene.description && (
                <p className="text-gray-600 text-sm mb-3">{scene.description}</p>
              )}
              {scene.dialogues && scene.dialogues.length > 0 && (
                <div className="space-y-2 ml-4">
                  {scene.dialogues.map((d: any, di: number) => (
                    <div key={di} className="flex gap-2">
                      <span className="font-medium text-sm text-gray-700 min-w-[4rem]">
                        {d.character}
                      </span>
                      <div>
                        {d.emotion && (
                          <span className="text-xs text-gray-400 mr-1">({d.emotion})</span>
                        )}
                        <span className="text-sm">{d.line}</span>
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          ))}
        </div>
      )}
    </div>
  );
}

'use client';

interface PipelineProgressProps {
  status: Record<string, string>;
}

const STEPS = [
  { key: 'SCRIPT', label: '剧本生成', icon: '1' },
  { key: 'CHARACTER', label: '角色提取', icon: '2' },
  { key: 'STORYBOARD', label: '分镜拆解', icon: '3' },
  { key: 'IMAGE', label: '分镜图生成', icon: '4' },
];

export default function PipelineProgress({ status }: PipelineProgressProps) {
  return (
    <div className="bg-white rounded-lg shadow p-6">
      <h2 className="text-lg font-semibold mb-4">生成进度</h2>
      <div className="flex items-center justify-between">
        {STEPS.map((step, index) => {
          const stepStatus = status[step.key] || 'PENDING';
          const isRunning = stepStatus === 'RUNNING';
          const isSuccess = stepStatus === 'SUCCESS';
          const isFailed = stepStatus === 'FAILED';

          return (
            <div key={step.key} className="flex items-center flex-1">
              <div className="flex flex-col items-center flex-1">
                <div
                  className={`w-10 h-10 rounded-full flex items-center justify-center text-white font-bold ${
                    isSuccess
                      ? 'bg-green-500'
                      : isRunning
                      ? 'bg-blue-500 animate-pulse'
                      : isFailed
                      ? 'bg-red-500'
                      : 'bg-gray-300'
                  }`}
                >
                  {isSuccess ? '✓' : isFailed ? '✗' : step.icon}
                </div>
                <p className="mt-2 text-sm font-medium">{step.label}</p>
                <p
                  className={`text-xs mt-1 ${
                    isSuccess
                      ? 'text-green-600'
                      : isRunning
                      ? 'text-blue-600'
                      : isFailed
                      ? 'text-red-600'
                      : 'text-gray-400'
                  }`}
                >
                  {isSuccess ? '完成' : isRunning ? '进行中...' : isFailed ? '失败' : '等待中'}
                </p>
              </div>
              {index < STEPS.length - 1 && (
                <div
                  className={`h-0.5 flex-1 mx-2 ${
                    isSuccess ? 'bg-green-500' : 'bg-gray-200'
                  }`}
                />
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}

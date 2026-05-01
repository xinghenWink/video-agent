import { create } from 'zustand';

interface ProjectState {
  currentProjectId: string | null;
  pipelineStatus: Record<string, string>;
  setCurrentProjectId: (id: string | null) => void;
  updateStepStatus: (step: string, status: string) => void;
  resetPipeline: () => void;
}

export const useProjectStore = create<ProjectState>((set) => ({
  currentProjectId: null,
  pipelineStatus: {},
  setCurrentProjectId: (id) => set({ currentProjectId: id }),
  updateStepStatus: (step, status) =>
    set((state) => ({
      pipelineStatus: { ...state.pipelineStatus, [step]: status },
    })),
  resetPipeline: () => set({ pipelineStatus: {} }),
}));

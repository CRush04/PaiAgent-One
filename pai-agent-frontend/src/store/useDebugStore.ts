import { create } from 'zustand';

interface DebugState {
  isOpen: boolean;
  inputText: string;
  audioUrl: string | null;
  audioId: string | null;
  isPlaying: boolean;
  audioLoading: boolean;

  open: () => void;
  close: () => void;
  setInputText: (text: string) => void;
  setAudio: (audioId: string, audioUrl: string) => void;
  clearAudio: () => void;
  setPlaying: (playing: boolean) => void;
  setAudioLoading: (loading: boolean) => void;
}

export const useDebugStore = create<DebugState>((set) => ({
  isOpen: false,
  inputText: '',
  audioUrl: null,
  audioId: null,
  isPlaying: false,
  audioLoading: false,

  open: () => set({ isOpen: true }),
  close: () => set({ isOpen: false }),
  setInputText: (text) => set({ inputText: text }),
  setAudio: (audioId, audioUrl) => set({ audioId, audioUrl, audioLoading: false }),
  clearAudio: () => set({ audioId: null, audioUrl: null, isPlaying: false }),
  setPlaying: (playing) => set({ isPlaying: playing }),
  setAudioLoading: (loading) => set({ audioLoading: loading }),
}));

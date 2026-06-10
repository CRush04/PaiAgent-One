import { useRef, useEffect } from 'react';
import { useDebugStore } from '../../store/useDebugStore';

export function AudioPlayer() {
  const { audioUrl, isPlaying, setPlaying } = useDebugStore();
  const audioRef = useRef<HTMLAudioElement>(null);

  useEffect(() => {
    const audio = audioRef.current;
    if (!audio || !audioUrl) return;
    audio.src = audioUrl;
    audio.play().catch(console.error);
    setPlaying(true);
  }, [audioUrl, setPlaying]);

  useEffect(() => {
    const audio = audioRef.current;
    if (!audio) return;
    const handleEnd = () => setPlaying(false);
    audio.addEventListener('ended', handleEnd);
    return () => audio.removeEventListener('ended', handleEnd);
  }, [setPlaying]);

  if (!audioUrl) return null;

  return (
    <div
      style={{
        background: 'rgba(16, 185, 129, 0.08)',
        border: '1px solid rgba(16, 185, 129, 0.2)',
        borderRadius: 12,
        padding: '16px',
        marginTop: 12,
      }}
    >
      <div
        style={{
          display: 'flex',
          alignItems: 'center',
          gap: 10,
          marginBottom: 12,
        }}
      >
        <span style={{ fontSize: 20 }}>🎵</span>
        <div>
          <div style={{ fontSize: 13, fontWeight: 600, color: '#6ee7b7' }}>
            AI 播客音频
          </div>
          <div style={{ fontSize: 11, color: '#059669' }}>
            {isPlaying ? '▶ 播放中...' : '⏸ 已完成'}
          </div>
        </div>
      </div>

      <audio
        ref={audioRef}
        controls
        style={{
          width: '100%',
          height: 36,
          borderRadius: 8,
          outline: 'none',
        }}
        onPlay={() => setPlaying(true)}
        onPause={() => setPlaying(false)}
        onEnded={() => setPlaying(false)}
      />
    </div>
  );
}

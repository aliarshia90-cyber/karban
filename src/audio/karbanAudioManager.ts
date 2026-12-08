import { AlertSoundOption, AudioSettings, DEFAULT_WORK_SETTINGS } from '../domain/model/models';

type Listener = () => void;

function perceptualVolume(linear: number): number {
  const clamped = Math.min(1, Math.max(0, linear));
  return clamped * clamped;
}

class KarbanAudioManagerImpl {
  private settings: AudioSettings = { ...DEFAULT_WORK_SETTINGS.audio };
  private isProUnlocked = false;
  private isInForeground = true;
  private userPausedThisSession = false;
  private activeSourceKey: string | null = null;
  private ambientAudio: HTMLAudioElement | null = null;
  private previewAudio: HTMLAudioElement | null = null;

  private _isAmbientPlaying = false;
  private _audioErrorMessage: string | null = null;
  private listeners = new Set<Listener>();

  constructor() {
    if (typeof document !== 'undefined') {
      document.addEventListener('visibilitychange', () => {
        this.onForegroundChanged(!document.hidden);
      });
      const unlockOnGesture = () => {
        if (this.settings.ambientEnabled && !this.userPausedThisSession && !this._isAmbientPlaying) {
          this.syncAmbientPlayback();
        }
      };
      window.addEventListener('pointerdown', unlockOnGesture, { passive: true });
      window.addEventListener('keydown', unlockOnGesture, { passive: true });
    }
  }

  subscribe(listener: Listener): () => void {
    this.listeners.add(listener);
    return () => {
      this.listeners.delete(listener);
    };
  }

  private emit(): void {
    this.listeners.forEach((fn) => fn());
  }

  get isAmbientPlaying(): boolean {
    return this._isAmbientPlaying;
  }

  get audioErrorMessage(): string | null {
    return this._audioErrorMessage;
  }

  private setIsAmbientPlaying(val: boolean): void {
    if (this._isAmbientPlaying !== val) {
      this._isAmbientPlaying = val;
      this.emit();
    }
  }

  private setAudioErrorMessage(msg: string | null): void {
    if (this._audioErrorMessage !== msg) {
      this._audioErrorMessage = msg;
      this.emit();
    }
  }

  private effectiveSourceKey(settings: AudioSettings, proUnlocked: boolean): string {
    const custom = proUnlocked && settings.customAudioUri ? settings.customAudioUri.trim() : '';
    return custom || '/audio/ambient_calm.wav';
  }

  updateSettings(settings: AudioSettings, proUnlocked: boolean = this.isProUnlocked): void {
    const prevSource = this.effectiveSourceKey(this.settings, this.isProUnlocked);
    const newSource = this.effectiveSourceKey(settings, proUnlocked);
    const prevEnabled = this.settings.ambientEnabled;
    this.settings = settings;
    this.isProUnlocked = proUnlocked;

    if (prevSource !== newSource || (!prevEnabled && settings.ambientEnabled)) {
      this.userPausedThisSession = false;
      this.setAudioErrorMessage(null);
      this.pauseAndReleaseAmbient();
    }
    this.syncAmbientPlayback();
  }

  onForegroundChanged(inForeground: boolean): void {
    this.isInForeground = inForeground;
    if (!inForeground) {
      this.pauseAndReleaseAmbient();
      this.stopPreview();
    } else {
      if (this.isProUnlocked && this.settings.autoStartMusic && this.settings.ambientEnabled) {
        this.userPausedThisSession = false;
      }
      this.syncAmbientPlayback();
    }
  }

  playAmbient(): void {
    this.userPausedThisSession = false;
    this.setAudioErrorMessage(null);
    this.syncAmbientPlayback(true);
  }

  pauseAmbient(): void {
    this.userPausedThisSession = true;
    if (this.ambientAudio && !this.ambientAudio.paused) {
      this.ambientAudio.pause();
    }
    this.setIsAmbientPlaying(false);
  }

  stopAmbient(): void {
    this.userPausedThisSession = true;
    this.pauseAndReleaseAmbient();
  }

  clearAudioError(): void {
    this.setAudioErrorMessage(null);
  }

  private syncAmbientPlayback(forceEvenIfPaused = false): void {
    const shouldPlay =
      this.isInForeground &&
      this.settings.ambientEnabled &&
      this.settings.ambientVolume > 0.01 &&
      (!this.userPausedThisSession || forceEvenIfPaused);

    if (!shouldPlay) {
      if (!this.settings.ambientEnabled || !this.isInForeground) {
        this.pauseAndReleaseAmbient();
      } else {
        if (this.ambientAudio && !this.ambientAudio.paused) {
          this.ambientAudio.pause();
        }
        this.setIsAmbientPlaying(false);
      }
      return;
    }

    const vol = perceptualVolume(this.settings.ambientVolume) * 0.55;
    const targetSource = this.effectiveSourceKey(this.settings, this.isProUnlocked);

    if (this.ambientAudio && this.activeSourceKey === targetSource) {
      this.ambientAudio.volume = vol;
      if (this.ambientAudio.paused) {
        this.ambientAudio
          .play()
          .then(() => this.setIsAmbientPlaying(true))
          .catch(() => {
            // Browser autoplay gate will resume on next interaction
            this.setIsAmbientPlaying(false);
          });
      } else {
        this.setIsAmbientPlaying(true);
      }
    } else {
      this.pauseAndReleaseAmbient();
      this.createAndStartAmbient(targetSource, vol);
    }
  }

  private createAndStartAmbient(sourceKey: string, vol: number): void {
    if (typeof Audio === 'undefined') return;
    const audio = new Audio(sourceKey);
    audio.loop = true;
    audio.volume = vol;
    audio.onerror = () => {
      if (sourceKey !== '/audio/ambient_calm.wav') {
        this.setAudioErrorMessage(
          'فایل موسیقی انتخاب‌شده در دسترس نیست یا پشتیبانی نمی‌شود؛ پخش موسیقی پیش‌فرض جایگزین شد.'
        );
        this.pauseAndReleaseAmbient();
        this.createAndStartAmbient('/audio/ambient_calm.wav', vol);
      } else {
        this.setIsAmbientPlaying(false);
      }
    };
    this.ambientAudio = audio;
    this.activeSourceKey = sourceKey;
    audio
      .play()
      .then(() => {
        this.setIsAmbientPlaying(true);
        if (sourceKey !== '/audio/ambient_calm.wav') {
          this.setAudioErrorMessage(null);
        }
      })
      .catch(() => {
        this.setIsAmbientPlaying(false);
      });
  }

  private pauseAndReleaseAmbient(): void {
    if (this.ambientAudio) {
      try {
        this.ambientAudio.pause();
        this.ambientAudio.src = '';
      } catch {
        // ignore
      }
    }
    this.ambientAudio = null;
    this.activeSourceKey = null;
    this.setIsAmbientPlaying(false);
  }

  private playOneShot(src: string, volume: number): void {
    if (typeof Audio === 'undefined' || volume <= 0.01) return;
    try {
      const sfx = new Audio(src);
      sfx.volume = Math.min(1, Math.max(0, volume));
      sfx.play().catch(() => {});
    } catch {
      // ignore
    }
  }

  playClick(): void {
    if (!this.settings.sfxEnabled || !this.settings.clickSfxEnabled) return;
    const vol = perceptualVolume(this.settings.sfxVolume) * 0.6;
    this.playOneShot('/audio/sfx_click.wav', vol);
  }

  playSuccess(): void {
    if (!this.settings.sfxEnabled || !this.settings.successSfxEnabled) return;
    const vol = perceptualVolume(this.settings.sfxVolume);
    this.playOneShot('/audio/sfx_success.wav', vol);
  }

  playWarning(): void {
    if (!this.settings.sfxEnabled || !this.settings.warningSfxEnabled) return;
    const vol = perceptualVolume(this.settings.sfxVolume);
    this.playOneShot('/audio/sfx_warning.wav', vol);
  }

  playAlertPreview(option: AlertSoundOption, volume: number): void {
    this.stopPreview();
    const vol = perceptualVolume(volume);
    if (option === AlertSoundOption.SILENT || vol <= 0.01 || typeof Audio === 'undefined') return;

    const src =
      option === AlertSoundOption.ADHAN_CHIME
        ? '/audio/adhan_chime.wav'
        : '/audio/sfx_success.wav';

    try {
      const audio = new Audio(src);
      audio.volume = vol;
      audio.onended = () => {
        if (this.previewAudio === audio) this.previewAudio = null;
      };
      this.previewAudio = audio;
      audio.play().catch(() => {});
    } catch {
      // ignore
    }
  }

  stopPreview(): void {
    if (this.previewAudio) {
      try {
        this.previewAudio.pause();
        this.previewAudio.src = '';
      } catch {
        // ignore
      }
      this.previewAudio = null;
    }
  }
}

export const KarbanAudioManager = new KarbanAudioManagerImpl();

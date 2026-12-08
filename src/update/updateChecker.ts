import { APP_VERSION_CODE } from '../domain/model/models';

export interface RemoteUpdateInfo {
  latestVersionCode: number;
  latestVersionName: string;
  changelogFa: string;
  forceUpdate: boolean;
}

export type UpdateCheckResult =
  | { type: 'disabled' }
  | { type: 'update_available'; info: RemoteUpdateInfo }
  | { type: 'up_to_date' }
  | { type: 'skipped_cooldown' }
  | { type: 'failed'; messageFa: string };

const AUTO_CHECK_INTERVAL_MILLIS = 12 * 60 * 60 * 1000;

// TODO: Set VITE_KARBAN_UPDATE_JSON_URL and VITE_KARBAN_BAZAAR_APP_URL if remote APK update metadata is hosted.
const UPDATE_JSON_URL = (import.meta.env.VITE_KARBAN_UPDATE_JSON_URL ?? '').trim();
const BAZAAR_APP_URL = (import.meta.env.VITE_KARBAN_BAZAAR_APP_URL ?? '').trim();

export const UpdateChecker = {
  get isRemoteUpdateConfigured(): boolean {
    return UPDATE_JSON_URL.length > 0;
  },

  get isBazaarStoreLinkConfigured(): boolean {
    return BAZAAR_APP_URL.length > 0;
  },

  get bazaarStoreUrl(): string {
    return BAZAAR_APP_URL;
  },

  parseUpdatePayload(jsonString: string): RemoteUpdateInfo | null {
    try {
      const obj = JSON.parse(jsonString) as Record<string, unknown>;
      const versionCode = Number(obj.latestVersionCode ?? 0);
      const versionName = String(obj.latestVersionName ?? '').trim();
      const changelogFa = String(obj.changelogFa ?? '').trim();
      const forceUpdate = Boolean(obj.forceUpdate);
      if (!Number.isFinite(versionCode) || versionCode <= 0 || !versionName) return null;
      return {
        latestVersionCode: versionCode,
        latestVersionName: versionName,
        changelogFa,
        forceUpdate,
      };
    } catch {
      return null;
    }
  },

  isNewerVersion(
    remoteInfo: RemoteUpdateInfo,
    currentVersionCode: number,
    dismissedVersionCode: number,
    ignoreDismissed = false
  ): boolean {
    if (remoteInfo.latestVersionCode <= currentVersionCode) return false;
    if (!ignoreDismissed && !remoteInfo.forceUpdate && remoteInfo.latestVersionCode <= dismissedVersionCode) {
      return false;
    }
    return true;
  },

  async checkForUpdates(params: {
    currentVersionCode?: number;
    lastCheckMillis?: number;
    dismissedVersionCode?: number;
    forceManualCheck?: boolean;
  }): Promise<UpdateCheckResult> {
    const currentVersionCode = params.currentVersionCode ?? APP_VERSION_CODE;
    const lastCheckMillis = params.lastCheckMillis ?? 0;
    const dismissedVersionCode = params.dismissedVersionCode ?? 0;
    const forceManualCheck = params.forceManualCheck ?? false;

    if (!UPDATE_JSON_URL) {
      return { type: 'disabled' };
    }

    const now = Date.now();
    if (!forceManualCheck && lastCheckMillis > 0 && now - lastCheckMillis < AUTO_CHECK_INTERVAL_MILLIS) {
      return { type: 'skipped_cooldown' };
    }

    try {
      const response = await fetch(UPDATE_JSON_URL, { cache: 'no-store' });
      if (!response.ok) {
        return { type: 'failed', messageFa: `پاسخ سرور نامعتبر بود (کد ${response.status}).` };
      }
      const text = await response.text();
      const parsed = this.parseUpdatePayload(text);
      if (!parsed) {
        return { type: 'failed', messageFa: 'ساختار اطلاعات به‌روزرسانی معتبر نیست.' };
      }
      if (
        this.isNewerVersion(parsed, currentVersionCode, dismissedVersionCode, forceManualCheck)
      ) {
        return { type: 'update_available', info: parsed };
      }
      return { type: 'up_to_date' };
    } catch {
      return {
        type: 'failed',
        messageFa: 'بررسی نسخه جدید ممکن نشد (عدم دسترسی به اینترنت یا سرور).',
      };
    }
  },
};

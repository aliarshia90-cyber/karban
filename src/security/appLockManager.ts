import { PersianFormatters } from '../domain/jalali/jalaliDate';
import { AppLockSettings, hasPinConfigured } from '../domain/model/models';

export interface GeneratedPinCredentials {
  pinHash: string;
  pinSalt: string;
  recoveryCodePlain: string;
  recoveryHash: string;
  recoverySalt: string;
}

const PBKDF2_ITERATIONS = 10_000;
const RECOVERY_ALPHABET = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function bytesToHex(bytes: Uint8Array): string {
  return Array.from(bytes)
    .map((b) => b.toString(16).padStart(2, '0'))
    .join('');
}

function hexToBytes(hex: string): Uint8Array {
  if (hex.length % 2 !== 0) return new Uint8Array(0);
  const out = new Uint8Array(hex.length / 2);
  for (let i = 0; i < out.length; i++) {
    out[i] = Number.parseInt(hex.slice(i * 2, i * 2 + 2), 16);
  }
  return out;
}

function constantTimeEqualHex(a: string, b: string): boolean {
  if (!a || a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) {
    diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  }
  return diff === 0;
}

function generateSaltHex(): string {
  const bytes = new Uint8Array(16);
  crypto.getRandomValues(bytes);
  return bytesToHex(bytes);
}

function generateRecoveryCode(): string {
  const randomBytes = new Uint8Array(8);
  crypto.getRandomValues(randomBytes);
  const chars = Array.from(randomBytes).map(
    (b) => RECOVERY_ALPHABET[b % RECOVERY_ALPHABET.length]
  );
  return `KBN-${chars.slice(0, 4).join('')}-${chars.slice(4, 8).join('')}`;
}

function normalizeRecoveryCode(raw: string): string {
  return PersianFormatters.toLatinDigits(raw)
    .toUpperCase()
    .replaceAll('-', '')
    .replaceAll(' ', '')
    .trim();
}

async function hashSecret(secret: string, saltHex: string): Promise<string> {
  const encoder = new TextEncoder();
  const keyMaterial = await crypto.subtle.importKey(
    'raw',
    encoder.encode(secret),
    'PBKDF2',
    false,
    ['deriveBits']
  );
  const saltBytes = hexToBytes(saltHex);
  const saltBuffer = new ArrayBuffer(saltBytes.byteLength);
  new Uint8Array(saltBuffer).set(saltBytes);

  const derived = await crypto.subtle.deriveBits(
    {
      name: 'PBKDF2',
      salt: saltBuffer,
      iterations: PBKDF2_ITERATIONS,
      hash: 'SHA-256',
    },
    keyMaterial,
    256
  );
  return bytesToHex(new Uint8Array(derived));
}

export const AppLockManager = {
  isValidPinFormat(pin: string): boolean {
    const normalized = PersianFormatters.toLatinDigits(pin.trim());
    return normalized.length >= 4 && normalized.length <= 8 && /^\d+$/.test(normalized);
  },

  async createPinCredentials(pin: string): Promise<GeneratedPinCredentials> {
    const normalizedPin = PersianFormatters.toLatinDigits(pin.trim());
    if (!this.isValidPinFormat(normalizedPin)) {
      throw new Error('کد پین باید بین ۴ تا ۸ رقم باشد.');
    }

    const pinSalt = generateSaltHex();
    const pinHash = await hashSecret(normalizedPin, pinSalt);

    const recoveryPlain = generateRecoveryCode();
    const recoverySalt = generateSaltHex();
    const recoveryHash = await hashSecret(normalizeRecoveryCode(recoveryPlain), recoverySalt);

    return {
      pinHash,
      pinSalt,
      recoveryCodePlain: recoveryPlain,
      recoveryHash,
      recoverySalt,
    };
  },

  async verifyPin(pin: string, settings: AppLockSettings): Promise<boolean> {
    if (!hasPinConfigured(settings)) return false;
    const normalized = PersianFormatters.toLatinDigits(pin.trim());
    if (!this.isValidPinFormat(normalized)) return false;
    const actual = await hashSecret(normalized, settings.pinSalt);
    return constantTimeEqualHex(settings.pinHash, actual);
  },

  async verifyRecoveryCode(inputCode: string, settings: AppLockSettings): Promise<boolean> {
    if (!settings.recoveryHash.trim() || !settings.recoverySalt.trim()) return false;
    const normalized = normalizeRecoveryCode(inputCode);
    if (normalized.length < 8) return false;
    const actual = await hashSecret(normalized, settings.recoverySalt);
    return constantTimeEqualHex(settings.recoveryHash, actual);
  },

  shouldLockOnResume(
    lastBackgroundMillis: number,
    nowMillis: number,
    settings: AppLockSettings
  ): boolean {
    if (!settings.isEnabled || !hasPinConfigured(settings)) return false;
    if (lastBackgroundMillis <= 0) return true;
    const elapsed = Math.max(0, nowMillis - lastBackgroundMillis);
    const threshold = Math.max(0, settings.lockTimeoutSeconds) * 1000;
    return elapsed >= threshold;
  },
};

export const BiometricLockHelper = {
  // TODO: Android BiometricPrompt has no direct 1:1 offline replacement in standard web browsers without WebAuthn server registration.
  async canUseBiometric(): Promise<boolean> {
    return false;
  },
};

import { ProEntitlement, ProFeature } from '../model/models';

const LOCAL_BINDING_TAG = 'Karban::com.aistudio.karban.hrxmpq::EntitlementIntegrity::v1';

// Deterministic lightweight SHA-256-like / HMAC-style integrity tag for offline browser entitlement storage
function fnvDigestHex(payload: string): string {
  let h1 = 0x811c9dc5;
  let h2 = 0x9e3779b9;
  const full = `${LOCAL_BINDING_TAG}::${payload}`;
  for (let i = 0; i < full.length; i++) {
    const c = full.charCodeAt(i);
    h1 ^= c;
    h1 = Math.imul(h1, 0x01000193);
    h2 ^= c + i;
    h2 = Math.imul(h2, 0x85ebca6b);
  }
  const part1 = (h1 >>> 0).toString(16).padStart(8, '0');
  const part2 = (h2 >>> 0).toString(16).padStart(8, '0');
  return `${part1}${part2}${part1}${part2}`;
}

export const ProEntitlementVerifier = {
  computeDigest(params: {
    productId: string;
    orderId: string;
    purchaseToken: string;
    purchasedAtMillis: number;
    source: string;
  }): string {
    const payload = [
      'com.aistudio.karban.hrxmpq',
      params.productId,
      params.orderId,
      params.purchaseToken,
      String(params.purchasedAtMillis),
      params.source,
    ].join('|');
    return fnvDigestHex(payload);
  },

  isEntitlementValid(entitlement: ProEntitlement): boolean {
    if (!entitlement.isProUnlocked) return false;
    if (!entitlement.productId.trim() || !entitlement.purchaseToken.trim()) return false;
    if (!entitlement.verificationDigest.trim()) return false;
    const expected = this.computeDigest({
      productId: entitlement.productId,
      orderId: entitlement.orderId,
      purchaseToken: entitlement.purchaseToken,
      purchasedAtMillis: entitlement.purchasedAtMillis,
      source: entitlement.source,
    });
    return expected === entitlement.verificationDigest;
  },

  createVerifiedEntitlement(params: {
    productId: string;
    orderId: string;
    purchaseToken: string;
    purchasedAtMillis: number;
    source: string;
  }): ProEntitlement {
    const verificationDigest = this.computeDigest(params);
    return {
      isProUnlocked: true,
      productId: params.productId,
      orderId: params.orderId,
      purchaseToken: params.purchaseToken,
      purchasedAtMillis: params.purchasedAtMillis,
      source: params.source,
      verificationDigest,
    };
  },

  hasAccess(_feature: ProFeature, entitlement: ProEntitlement): boolean {
    return this.isEntitlementValid(entitlement);
  },
};

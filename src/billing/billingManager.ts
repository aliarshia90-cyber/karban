// TODO: Cafe Bazaar Poolakey in-app billing is Android-only.
// This module preserves the billing UI state model cleanly without bypassing entitlement verification.

export interface BazaarBillingUiState {
  isConfigured: boolean;
  isBazaarInstalled: boolean;
  isConnected: boolean;
  isBusy: boolean;
  statusMessage: string | null;
  errorMessage: string | null;
}

export const INITIAL_BILLING_UI_STATE: BazaarBillingUiState = {
  isConfigured: false,
  isBazaarInstalled: false,
  isConnected: false,
  isBusy: false,
  statusMessage: null,
  errorMessage: null,
};

export const WebBillingManager = {
  getUnconfiguredPurchaseState(): BazaarBillingUiState {
    return {
      ...INITIAL_BILLING_UI_STATE,
      errorMessage:
        'پرداخت درون‌برنامه‌ای کافه‌بازار فقط در نسخه اندروید فعال است و کلید RSA/شناسه محصول در نسخه وب پیکربندی نشده است.',
    };
  },

  getUnconfiguredRestoreState(): BazaarBillingUiState {
    return {
      ...INITIAL_BILLING_UI_STATE,
      errorMessage:
        'بازیابی خرید کافه‌بازار فقط در نسخه اندروید پشتیبانی می‌شود و در نسخه وب پیکربندی نشده است.',
    };
  },
};

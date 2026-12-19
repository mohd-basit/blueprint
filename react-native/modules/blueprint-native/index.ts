// Android-only native parts of Blueprint (modules/blueprint-native/android). On iPhone the module is absent,
// so every caller checks `native` first and hides what needs it (the grid overlay can't exist on iPhone).
import { requireOptionalNativeModule } from 'expo';

export type DeviceFacts = {
  manufacturer: string; model: string; release: string; sdk: number; securityPatch: string; hardware: string;
  cores: number; abis: string; webview: string; memoryFree: number; memoryTotal: number; storageFree: number;
  storageTotal: number; battery: number; charging: boolean; connected: boolean; interface: string; ip: string;
  devOptions: boolean; usbDebugging: boolean; densityDpi: number; smallestWidthDp: number; refreshRate: number; dark: boolean;
};

type BlueprintNative = {
  canDrawOverlays(): boolean;
  openOverlaySettings(): void;
  openDeveloperOptions(): void;
  isGridRunning(): boolean;
  startGrid(step: number, columns: number, alpha: number, title: string, text: string, off: string): void;
  stopGrid(): void;
  deviceFacts(): DeviceFacts;
};

export const native = requireOptionalNativeModule<BlueprintNative>('BlueprintNative');

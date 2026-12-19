// The handbook: 28 guides and the review checklist. Structure from the Java app's Handbook.java
// (scripts/handbook-to-json.py → handbook.json); the words are string keys, so they follow the phone's language.
import type { GuideKind, IconName } from '@personal/design-system';
import data from './handbook.json';

export type LineKind = 'rule' | 'do' | 'avoid' | null;
export type Guide = {
  id: string; title: string; blurb: string; tool: string | null;
  sections: { heading: string; lines: { kind: LineKind; key: string }[] }[];
};
export type Tab = 'design' | 'build';

export const guides: Record<Tab, Guide[]> = { design: data.design as Guide[], build: data.build as Guide[] };
export const allGuides = [...guides.design, ...guides.build];
export const checklist: string[][] = data.checklist;
export const groupOf = (id: string): string => (data.groups as Record<string, string>)[id] ?? data.defaultGroup;

export type ToolId = 'screen' | 'contrast' | 'palette' | 'grid' | 'type' | 'checklist' | 'web' | 'api' | 'text' | 'device';
import { native } from '../modules/blueprint-native';

/** The grid overlay draws over other apps, which only Android allows; on iPhone it isn't offered. */
export const toolAvailable = (id: string) => id !== 'grid' || !!native;

export const tools: Record<Tab, ToolId[]> = {
  design: (['screen', 'contrast', 'palette', 'grid', 'type', 'checklist'] as ToolId[]).filter(toolAvailable),
  build: ['web', 'api', 'text', 'device'],
};

export const toolIcon: Record<ToolId, IconName> = {
  screen: 'smartphone', contrast: 'contrast', palette: 'palette', grid: 'grid', type: 'type', checklist: 'check',
  web: 'globe', api: 'arrow-up', text: 'code', device: 'info',
};

/** Every guide has its own banner illustration in the design system. */
export const guideArt = (id: string) => id as GuideKind;

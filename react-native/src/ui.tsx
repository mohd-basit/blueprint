// Small layout helpers shared by Blueprint's tools, built only from design-system components and tokens.
import React from 'react';
import { View } from 'react-native';
import { Card, Chip, Divider, SectionHeader, Text, useTheme } from '@personal/design-system';

/** A titled group of the page, like the Java app's grey labels. */
export function Group({ title, children }: { title?: string; children: React.ReactNode }) {
  const { cn } = useTheme();
  return (
    <View style={{ gap: cn('field', 'container/gap') }}>
      {title ? <View style={{ marginHorizontal: -16 }}><SectionHeader title={title} /></View> : null}
      {children}
    </View>
  );
}

/** Space between the groups of a page. */
export function Stack({ children }: { children: React.ReactNode }) {
  return <View style={{ gap: 16, paddingTop: 8 }}>{children}</View>;
}

/** Buttons or chips that wrap onto the next line instead of scrolling sideways. */
export function Row({ children }: { children: React.ReactNode }) {
  return <View style={{ flexDirection: 'row', flexWrap: 'wrap', gap: 8, alignItems: 'center' }}>{children}</View>;
}

/** One choice out of a few, as chips. */
export function Chooser<T extends string | number>({ options, value, onChange }: {
  options: { value: T; label: string }[]; value: T; onChange: (v: T) => void;
}) {
  return (
    <Row>
      {options.map((o) => <Chip key={String(o.value)} label={o.label} selected={o.value === value} onPress={() => onChange(o.value)} />)}
    </Row>
  );
}

/** Two-column facts (Screen, Device info). */
export function Facts({ rows }: { rows: [string, string][] }) {
  const { colors } = useTheme();
  return (
    <Card style="filled">
      {rows.map(([k, v], i) => (
        <View key={k}>
          {i > 0 ? <Divider /> : null}
          <View accessible accessibilityLabel={`${k}: ${v}`} style={{ flexDirection: 'row', gap: 12, paddingVertical: 10 }}>
            <Text variant="body/medium/regular" style={{ flex: 1 }} color={colors['text/secondary']}>{k}</Text>
            <Text variant="body/medium/medium" selectable style={{ flex: 1.3, textAlign: 'right' }}>{v}</Text>
          </View>
        </View>
      ))}
    </Card>
  );
}

/** Small print under a tool. */
export function Note({ text }: { text: string }) {
  const { colors } = useTheme();
  return <Text variant="body/small/regular" color={colors['text/secondary']}>{text}</Text>;
}

/** Monospaced, selectable output (replies, results). */
export function Output({ text, tone }: { text: string; tone?: 'danger' }) {
  const { colors, radius } = useTheme();
  return (
    <View style={{ backgroundColor: colors['background/surface-raised'], borderRadius: radius.medium, padding: 12, minHeight: 64,
      borderWidth: 1, borderColor: colors['border/subtle'] }}>
      <Text variant="data/small" selectable style={{ fontSize: 13, lineHeight: 19 }}
        color={tone === 'danger' ? colors['text/danger'] : colors['text/primary']}>{text}</Text>
    </View>
  );
}

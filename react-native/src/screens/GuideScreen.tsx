// One guide: its banner illustration, a short intro, then sections of points. Rule, do and avoid points
// carry a labelled tag, so the meaning never rests on colour alone.
import React from 'react';
import { View } from 'react-native';
import { Card, Divider, GuideIllustration, ListRow, Screen, SectionHeader, Tag, Text, useTheme, type TagTone } from '@personal/design-system';
import { allGuides, guideArt, toolAvailable, toolIcon, type LineKind, type ToolId } from '../handbook';
import { t } from '../i18n';

const tag: Record<Exclude<LineKind, null>, { label: string; spoken: string; tone: TagTone }> = {
  rule: { label: 'tag_rule', spoken: 'tag_rule_spoken', tone: 'accent' },
  do: { label: 'tag_do', spoken: 'tag_do_spoken', tone: 'success' },
  avoid: { label: 'tag_avoid', spoken: 'tag_avoid_spoken', tone: 'danger' },
};

export function GuideScreen({ id, onTool }: { id: string; onTool: (id: ToolId) => void }) {
  const { colors } = useTheme();
  const g = allGuides.find((x) => x.id === id);
  if (!g) return null;
  const points = g.sections.reduce((n, s) => n + s.lines.length, 0);
  const tool = g.tool && toolAvailable(g.tool) ? (g.tool as ToolId) : null;
  return (
    <Screen>
      <View style={{ gap: 16, paddingTop: 4 }}>
        <GuideIllustration guide={guideArt(g.id)} />
        <Text variant="body/large/regular">{t(g.blurb)}</Text>
      </View>
      {g.sections.map((s) => (
        <View key={s.heading} style={{ gap: 4, paddingTop: 16 }}>
          <View style={{ marginHorizontal: -16 }}><SectionHeader title={t(s.heading)} /></View>
          <Card style="filled">
            {s.lines.map((l, i) => {
              const k = l.kind ? tag[l.kind] : null;
              const text = t(l.key);
              return (
                <View key={l.key}>
                  {i > 0 ? <Divider /> : null}
                  <View accessible accessibilityLabel={k ? t('tag_spoken', t(k.spoken), text) : text} style={{ gap: 6, paddingVertical: 10 }}>
                    {k ? <View style={{ flexDirection: 'row' }}><Tag label={t(k.label)} tone={k.tone} /></View> : null}
                    <Text variant="body/medium/regular" selectable style={{ lineHeight: 22 }}>{text}</Text>
                  </View>
                </View>
              );
            })}
          </Card>
        </View>
      ))}
      {tool ? (
        <View style={{ paddingTop: 16 }}>
          <View style={{ marginHorizontal: -16 }}>
            <SectionHeader title={t('try_it')} />
            <ListRow title={t(`tool_${tool}`)} supporting={t(`tool_${tool}_desc`)} leadingIcon={toolIcon[tool]} onPress={() => onTool(tool)} />
          </View>
        </View>
      ) : null}
      <View style={{ paddingTop: 16 }}>
        <Text variant="body/small/regular" color={colors['text/secondary']}>{t('guide_footer', points)}</Text>
      </View>
    </Screen>
  );
}

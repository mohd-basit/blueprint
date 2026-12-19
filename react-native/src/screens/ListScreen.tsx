// The Design and Build tabs: guides grouped by topic, then tools, with a search over everything.
import React from 'react';
import { View } from 'react-native';
import { HeroBanner, ListRow, Screen, SearchField, SectionHeader, Text, useTheme } from '@personal/design-system';
import { guides, groupOf, toolIcon, tools, type Guide, type Tab, type ToolId } from '../handbook';
import { t } from '../i18n';

function matches(g: Guide, q: string) {
  if ((t(g.title) + ' ' + t(g.blurb)).toLowerCase().includes(q)) return true;
  return g.sections.some((s) => t(s.heading).toLowerCase().includes(q) || s.lines.some((l) => t(l.key).toLowerCase().includes(q)));
}

export function ListScreen({ tab, query, onQuery, gridOn, onGuide, onTool }: {
  tab: Tab; query: string; onQuery: (q: string) => void; gridOn: boolean;
  onGuide: (id: string) => void; onTool: (id: ToolId) => void;
}) {
  const { colors } = useTheme();
  const q = query.trim().toLowerCase();
  const shownGuides = guides[tab].filter((g) => !q || matches(g, q));
  const shownTools = tools[tab].filter((id) => !q || (t(`tool_${id}`) + ' ' + t(`tool_${id}_desc`)).toLowerCase().includes(q));
  const found = shownGuides.length + shownTools.length;

  let lastGroup = '';
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <View style={{ gap: 12 }}>
        <Text variant="body/medium/regular" color={colors['text/secondary']}>{t(tab === 'design' ? 'list_sub_design' : 'list_sub_build')}</Text>
        <SearchField value={query} onChangeText={onQuery} placeholder={t('search_hint')} />
        {!q ? <HeroBanner title={t(tab === 'design' ? 'banner_design' : 'banner_build')} meta={t('banner_counts', guides[tab].length, tools[tab].length)} /> : null}
        {q ? <Text variant="body/small/regular" accessibilityLiveRegion="polite" color={colors['text/secondary']}>{t('n_results', found)}</Text> : null}
      </View>
      <View style={{ marginHorizontal: -16, paddingTop: 8 }}>
        {q && shownGuides.length ? <SectionHeader title={t('section_guides')} /> : null}
        {shownGuides.map((g, i) => {
          const group = t(groupOf(g.id));
          const head = !q && group !== lastGroup;
          lastGroup = group;
          const next = shownGuides[i + 1];
          return (
            <View key={g.id}>
              {head ? <SectionHeader title={group} /> : null}
              <ListRow title={t(g.title)} supporting={t(g.blurb)} leadingIcon="sparkle" onPress={() => onGuide(g.id)}
                divider={!!next && (!!q || t(groupOf(next.id)) === group)} />
            </View>
          );
        })}
        {shownTools.length ? <SectionHeader title={t('section_tools')} /> : null}
        {shownTools.map((id, i) => (
          <ListRow key={id} title={t(`tool_${id}`)} supporting={t(`tool_${id}_desc`)} leadingIcon={toolIcon[id]}
            meta={id === 'grid' && gridOn ? t('badge_on') : undefined} onPress={() => onTool(id)} divider={i < shownTools.length - 1} />
        ))}
        {found === 0 ? (
          <View style={{ paddingHorizontal: 16, paddingTop: 16 }}>
            <Text variant="body/medium/regular" color={colors['text/secondary']}>{t('no_matches', query.trim())}</Text>
          </View>
        ) : null}
      </View>
    </Screen>
  );
}

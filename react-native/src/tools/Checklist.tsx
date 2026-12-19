import React, { useState } from 'react';
import { View } from 'react-native';
import { Button, Checkbox, Divider, ListRow, Screen, SectionHeader, Text, useTheme } from '@personal/design-system';
import { checklist } from '../handbook';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { getPref, setPref } from '../prefs';
import { Note, Stack } from '../ui';

// Ticks are saved under the item's string key, so they survive a change of language (same keys as the Java app).
const tickKey = (k: string) => 'ck:' + k;

export function Checklist() {
  const { colors } = useTheme();
  const { confirm } = useOverlays();
  const items = checklist.flatMap((g) => g.slice(1));
  const [ticks, setTicks] = useState<Record<string, boolean>>(() => Object.fromEntries(items.map((k) => [k, getPref(tickKey(k), false)])));
  const done = items.filter((k) => ticks[k]).length;
  const toggle = (k: string) => {
    const on = !ticks[k];
    setPref(tickKey(k), on || undefined);
    setTicks({ ...ticks, [k]: on });
  };
  const clear = async () => {
    if (!(await confirm({ title: t('ck_clear'), action: t('ck_clear'), destructive: true }))) return;
    items.forEach((k) => setPref(tickKey(k), undefined));
    setTicks({});
  };
  return (
    <Screen>
      <Stack>
        <Text variant="heading/h4" accessibilityLiveRegion="polite">{t(done === items.length ? 'ck_score_ready' : 'ck_score', done, items.length)}</Text>
        <Text variant="body/medium/regular" color={colors['text/secondary']}>{t('ck_how')}</Text>
      </Stack>
      <View style={{ marginHorizontal: -16 }}>
        {checklist.map(([head, ...rows]) => (
          <View key={head}>
            <SectionHeader title={t(head)} />
            {rows.map((k, i) => (
              <View key={k}>
                <ListRow title={t(k)} role="checkbox" checked={!!ticks[k]} onPress={() => toggle(k)}
                  trailing={<View pointerEvents="none" importantForAccessibility="no-hide-descendants" accessibilityElementsHidden>
                    <Checkbox checked={!!ticks[k]} onChange={() => {}} label={t(k)} />
                  </View>} />
                {i < rows.length - 1 ? <Divider inset={16} /> : null}
              </View>
            ))}
          </View>
        ))}
      </View>
      <Stack>
        <View style={{ flexDirection: 'row' }}>
          <Button style="destructive" icon="delete" label={t('ck_clear')} disabled={done === 0} onPress={clear} />
        </View>
        <Note text={t('ck_note')} />
      </Stack>
    </Screen>
  );
}

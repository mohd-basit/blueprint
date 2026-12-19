import React, { useState } from 'react';
import { PixelRatio, useColorScheme, useWindowDimensions, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';
import { Screen, Text, TextField, useTheme } from '@personal/design-system';
import { native } from '../../modules/blueprint-native';
import { trim } from '../color';
import { t } from '../i18n';
import { Facts, Group, Note, Stack } from '../ui';

export function ScreenTool() {
  const { colors, radius } = useTheme();
  const win = useWindowDimensions(); // re-renders on rotation and on text or display size changes
  const insets = useSafeAreaInsets();
  const dark = useColorScheme() === 'dark';
  const [val, setVal] = useState('16');
  const d = PixelRatio.get(), fs = PixelRatio.getFontScale();
  const facts = native?.deviceFacts();
  const sw = facts?.smallestWidthDp ?? Math.round(Math.min(win.width, win.height));
  const cls = t(sw < 600 ? 'sc_compact' : sw < 840 ? 'sc_medium' : 'sc_expanded');
  const rows: [string, string][] = [
    [t('sc_size'), `${Math.round(win.width)} × ${Math.round(win.height)} dp`],
    [t('sc_pixels'), `${Math.round(win.width * d)} × ${Math.round(win.height * d)} px`],
    [t('sc_density'), `${facts?.densityDpi ?? Math.round(160 * d)} dpi · ${trim(d)}x`],
    [t('sc_smallest_width'), `${sw} dp · ${cls}`],
    [t('sc_status_bar'), `${Math.round(insets.top)} dp`],
    [t('sc_bottom_bar'), `${Math.round(insets.bottom)} dp`],
    [t('sc_text_scale'), fs === 1 ? t('sc_text_scale_default', trim(fs)) : `${trim(fs)}x`],
    ...(facts ? [[t('sc_refresh_rate'), `${Math.round(facts.refreshRate)} Hz`] as [string, string]] : []),
    [t('sc_dark_mode'), t(dark ? 'on' : 'off')],
    [t('sc_orientation'), t(win.width > win.height ? 'sc_landscape' : 'sc_portrait')],
  ];
  const v = Number(val.replace(',', '.'));
  const out = val.trim() && Number.isFinite(v)
    ? `${trim(v)} dp = ${trim(v * d)} px\n${trim(v)} px = ${trim(v / d)} dp\n${t('sc_sp_line', trim(v), trim(v * d * fs))}` : '';
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <Group title={t('sc_this_screen')}><Facts rows={rows} /></Group>
        <TextField label="dp ↔ px" value={val} onChangeText={setVal} keyboardType="decimal-pad" placeholder={t('sc_number_hint')} />
        {out ? <Text variant="body/large/regular" selectable accessibilityLiveRegion="polite">{out}</Text> : null}
        <Group title={t('sc_touch_label')}>
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 12 }}>
            <View accessible={false} style={{ width: 48, height: 48, borderRadius: radius.small, backgroundColor: colors['background/accent'] }} />
            <Text variant="body/small/regular" style={{ flex: 1 }} color={colors['text/secondary']}>{t('sc_touch_text')}</Text>
          </View>
        </Group>
        <Note text={t('sc_note')} />
      </Stack>
    </Screen>
  );
}

// Grid overlay (Android only: iPhone doesn't let apps draw over other apps, so the tool isn't listed there).
import React, { useEffect, useState } from 'react';
import { AppState, PermissionsAndroid, Platform, View } from 'react-native';
import { Button, Screen, Text } from '@personal/design-system';
import { native } from '../../modules/blueprint-native';
import { t } from '../i18n';
import { usePref } from '../prefs';
import { Chooser, Group, Note, Stack } from '../ui';

export function Grid({ onChange }: { onChange: () => void }) {
  const [allowed, setAllowed] = useState(() => !!native?.canDrawOverlays());
  const [on, setOn] = useState(() => !!native?.isGridRunning());
  const [step, setStep] = usePref('g_step', 8);
  const [cols, setCols] = usePref('g_cols', 4);
  const [alpha, setAlpha] = usePref('g_alpha', 90);

  // Coming back from Settings or from the notification: read the real state again.
  useEffect(() => {
    const s = AppState.addEventListener('change', (st) => {
      if (st === 'active') { setAllowed(!!native?.canDrawOverlays()); setOn(!!native?.isGridRunning()); onChange(); }
    });
    return () => s.remove();
  }, [onChange]);

  const start = (o: { step: number; cols: number; alpha: number }) =>
    native?.startGrid(o.step, o.cols, o.alpha, t('gr_notif_title'), t('gr_notif_text'), t('gr_notif_off'));
  const restart = (o: Partial<{ step: number; cols: number; alpha: number }>) => { if (on) start({ step, cols, alpha, ...o }); };

  const toggle = async () => {
    if (on) native?.stopGrid();
    else {
      // Android 13+: the notification is where the grid is turned off from another app, so ask for it in context.
      if (Platform.OS === 'android' && Number(Platform.Version) >= 33) {
        await PermissionsAndroid.request('android.permission.POST_NOTIFICATIONS' as never);
      }
      start({ step, cols, alpha });
    }
    setTimeout(() => { setOn(!!native?.isGridRunning()); onChange(); }, 200);
  };

  if (!native) return null;
  if (!allowed) {
    return (
      <Screen>
        <Stack>
          <Group title={t('gr_permission')}><Text variant="body/large/regular">{t('gr_permission_text')}</Text></Group>
          <View style={{ flexDirection: 'row' }}><Button label={t('gr_allow')} onPress={() => native?.openOverlaySettings()} /></View>
        </Stack>
      </Screen>
    );
  }
  return (
    <Screen>
      <Stack>
        <Group title={t('gr_step')}>
          <Chooser value={step} onChange={(v) => { setStep(v); restart({ step: v }); }} options={[{ value: 4, label: '4 dp' }, { value: 8, label: '8 dp' }]} />
        </Group>
        <Group title={t('gr_columns')}>
          <Chooser value={cols} onChange={(v) => { setCols(v); restart({ cols: v }); }}
            options={[0, 4, 6, 12].map((v) => ({ value: v, label: v ? String(v) : t('gr_none') }))} />
        </Group>
        <Group title={t('gr_strength')}>
          <Chooser value={alpha < 80 ? 60 : alpha < 140 ? 110 : 200} onChange={(v) => { setAlpha(v); restart({ alpha: v }); }}
            options={[[60, 'gr_light'], [110, 'gr_medium'], [200, 'gr_strong']].map(([v, k]) => ({ value: v as number, label: t(k as string) }))} />
        </Group>
        <View style={{ flexDirection: 'row' }}>
          <Button icon="grid" label={t(on ? 'gr_turn_off' : 'gr_turn_on')} style={on ? 'secondary' : 'primary'} onPress={toggle} />
        </View>
        <Note text={t('gr_note')} />
      </Stack>
    </Screen>
  );
}

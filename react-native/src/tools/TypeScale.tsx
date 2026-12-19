import React, { useEffect, useMemo, useState } from 'react';
import { View } from 'react-native';
import { Button, Card, Divider, Screen, Text, TextField, useTheme } from '@personal/design-system';
import { trim } from '../color';
import { copy } from '../copy';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { getPref, setPref, usePref } from '../prefs';
import { Chooser, Group, Note, Row, Stack } from '../ui';

const RATIOS = [1.2, 1.25, 1.333, 1.5];
// {CSS / XML name, power of the ratio, shown name}
const STEPS: [string, number, string][] = [['display', 4, 'ts_display'], ['title-1', 3, 'ts_title1'], ['title-2', 2, 'ts_title2'],
  ['title-3', 1, 'ts_title3'], ['body', 0, 'ts_body'], ['small', -1, 'ts_small'], ['caption', -2, 'ts_caption']];

export function TypeScale() {
  const { colors } = useTheme();
  const { toast } = useOverlays();
  const [baseText, setBaseText] = useState(() => trim(getPref('t_base', 16)));
  const [ri, setRi] = usePref('t_ratio', 1);
  const rows = useMemo(() => {
    const b = Number(baseText.replace(',', '.'));
    if (!(b >= 8 && b <= 40)) return null;
    return STEPS.map(([key, k, name]) => {
      const size = Math.round(b * Math.pow(RATIOS[ri], k));
      const lh = Math.round(size * (k >= 2 ? 1.2 : k >= 0 ? 1.45 : 1.35));
      return { key, k, name, size, lh };
    });
  }, [baseText, ri]);
  useEffect(() => { const b = Number(baseText.replace(',', '.')); if (b >= 8 && b <= 40) setPref('t_base', b); }, [baseText]);
  const css = rows ? ':root {\n' + rows.map((r) => `  --font-${r.key}: ${trim(r.size / 16)}rem; /* ${r.size}px, line ${r.lh} */\n`).join('') + '}' : '';
  const xml = rows ? rows.map((r) => `<dimen name="text_${r.key.replace('-', '_')}">${r.size}sp</dimen>\n`).join('') : '';
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <TextField label={t('ts_base_label')} value={baseText} onChangeText={setBaseText} keyboardType="decimal-pad" placeholder="16" />
        <Group title={t('ts_ratio_label')}>
          <Chooser value={ri} onChange={setRi} options={[t('ts_ratio_calm'), '1.25', '1.333', t('ts_ratio_bold')].map((label, i) => ({ value: i, label }))} />
        </Group>
        {rows ? (
          <Card style="filled">
            {rows.map((r, i) => (
              <View key={r.key}>
                {i > 0 ? <Divider /> : null}
                <View style={{ paddingVertical: 10, gap: 2 }}>
                  {/* the sample is drawn at the computed size, so it opts out of the phone's text scaling */}
                  <Text variant={r.k >= 1 ? 'heading/h5' : 'body/large/regular'} allowFontScaling={false}
                    style={{ fontSize: r.size, lineHeight: r.lh }}>{t(r.name)}</Text>
                  <Text variant="body/small/regular" color={r.size < 12 ? colors['text/danger'] : colors['text/secondary']}>
                    {t(r.size < 12 ? 'ts_meta_small' : 'ts_meta', r.size, r.lh)}
                  </Text>
                </View>
              </View>
            ))}
          </Card>
        ) : null}
        <Row>
          <Button style="secondary" icon="copy" label={t('copy_as_css')} disabled={!rows} onPress={() => copy(t('clip_type_scale'), css, toast)} />
          <Button style="secondary" icon="copy" label={t('copy_as_xml')} disabled={!rows} onPress={() => copy(t('clip_type_scale'), xml, toast)} />
        </Row>
        <Note text={t('ts_note')} />
      </Stack>
    </Screen>
  );
}

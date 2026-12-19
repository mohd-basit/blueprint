import React, { useEffect, useState } from 'react';
import { View } from 'react-native';
import { Button, Card, Divider, Icon, Screen, Text, TextField, useTheme } from '@personal/design-system';
import { hex, parseHex, ratio } from '../color';
import { t } from '../i18n';
import { getPref, setPref } from '../prefs';
import { Note, Row, Stack } from '../ui';

export function Contrast() {
  const { colors, radius } = useTheme();
  const [fgText, setFg] = useState(() => getPref('c_fg', '#FFFFFF'));
  const [bgText, setBg] = useState(() => getPref('c_bg', '#D71921'));
  const f = parseHex(fgText), g = parseHex(bgText);
  const r = f !== null && g !== null ? ratio(f, g) : null;
  useEffect(() => { if (f !== null && g !== null) { setPref('c_fg', hex(f)); setPref('c_bg', hex(g)); } }, [f, g]);
  const checks: [string, number][] = [['ct_body_aa', 4.5], ['ct_large_aa', 3], ['ct_body_aaa', 7], ['ct_large_aaa', 4.5], ['ct_icons', 3]];
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <TextField label={t('ct_text_colour')} value={fgText} onChangeText={setFg} autoCapitalize="characters" autoCorrect={false} placeholder="#FFFFFF" />
        <TextField label={t('ct_background_colour')} value={bgText} onChangeText={setBg} autoCapitalize="characters" autoCorrect={false} placeholder="#D71921" />
        <Row><Button style="secondary" label={t('ct_swap')} onPress={() => { setFg(bgText); setBg(fgText); }} /></Row>
        {r !== null ? (
          <>
            {/* The preview shows the person's own two colours. */}
            <View style={{ backgroundColor: hex(g!), borderRadius: radius.large, padding: 18, gap: 4 }}>
              <Text variant="heading/h3" allowFontScaling={false} style={{ fontSize: 24, lineHeight: 30 }} color={hex(f!)}>{t('ct_large_sample')}</Text>
              <Text variant="body/medium/regular" allowFontScaling={false} style={{ fontSize: 14 }} color={hex(f!)}>{t('ct_body_sample')}</Text>
            </View>
            {/* WCAG: never round up */}
            <Text variant="data/large" accessibilityLiveRegion="polite">{(Math.floor(r * 100) / 100).toFixed(2)} : 1</Text>
            <Card style="filled">
              {checks.map(([k, need], i) => {
                const pass = r >= need;
                return (
                  <View key={k}>
                    {i > 0 ? <Divider /> : null}
                    <View accessible accessibilityLabel={`${t(k)}: ${t(pass ? 'ct_pass' : 'ct_fail')}`} style={{ flexDirection: 'row', alignItems: 'center', paddingVertical: 10, gap: 8 }}>
                      <Text variant="body/medium/regular" style={{ flex: 1 }}>{t(k)}</Text>
                      <Icon name={pass ? 'check' : 'close'} size={20} color={pass ? colors['foreground/success'] : colors['foreground/danger']} />
                      <Text variant="label/medium" color={pass ? colors['text/success'] : colors['text/danger']}>{t(pass ? 'ct_pass' : 'ct_fail')}</Text>
                    </View>
                  </View>
                );
              })}
            </Card>
          </>
        ) : (
          <Text variant="body/medium/regular" color={colors['text/secondary']}>{t('ct_enter_two')}</Text>
        )}
        <Note text={t('ct_note')} />
      </Stack>
    </Screen>
  );
}

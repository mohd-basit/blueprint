import React, { useEffect, useState } from 'react';
import { Pressable, View } from 'react-native';
import { Button, Screen, Text, TextField, useTheme } from '@personal/design-system';
import { hex, onColor, parseHex, ratio, scale, STEPS } from '../color';
import { copy } from '../copy';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { getPref, setPref } from '../prefs';
import { Note, Row, Stack } from '../ui';

export function Palette() {
  const { radius } = useTheme();
  const { toast } = useOverlays();
  const [text, setText] = useState(() => getPref('p_base', '#1E6FE8'));
  const base = parseHex(text);
  useEffect(() => { if (base !== null) setPref('p_base', hex(base)); }, [base]);
  const steps = base !== null ? scale(base) : [];
  const css = ':root {\n' + steps.map((c, i) => `  --color-${STEPS[i]}: ${hex(c)};\n`).join('') + '}';
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <TextField label={t('pl_base')} value={text} onChangeText={setText} autoCapitalize="characters" autoCorrect={false} placeholder="#8B7CFF" />
        {steps.length ? (
          <View style={{ borderRadius: radius.medium, overflow: 'hidden' }}>
            {steps.map((c, i) => {
              const on = onColor(c), h = hex(c), r = ratio(on, c).toFixed(1);
              return (
                // Each step shows the colour itself; tap to copy its hex.
                <Pressable key={STEPS[i]} accessibilityRole="button" accessibilityLabel={`${STEPS[i]}, ${h}, ${r}`} onPress={() => copy(h, h, toast)}
                  style={{ backgroundColor: h, minHeight: 48, flexDirection: 'row', alignItems: 'center', paddingHorizontal: 16, gap: 12 }}>
                  <Text variant="label/medium" style={{ flex: 1 }} color={hex(on)}>{STEPS[i]}</Text>
                  <Text variant="body/medium/regular" color={hex(on)}>{h}</Text>
                  <Text variant="body/small/regular" color={hex(on)}>{r}</Text>
                </Pressable>
              );
            })}
          </View>
        ) : null}
        <Row><Button style="secondary" icon="copy" label={t('pl_copy_all')} disabled={!steps.length} onPress={() => copy(t('clip_css_variables'), css, toast)} /></Row>
        <Note text={t('pl_note')} />
      </Stack>
    </Screen>
  );
}

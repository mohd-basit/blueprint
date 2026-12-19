import React, { useState } from 'react';
import { Button, Screen, TextField } from '@personal/design-system';
import { copy } from '../copy';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { textTools } from '../text';
import { Group, Note, Output, Row, Stack } from '../ui';

export function TextTools() {
  const { toast } = useOverlays();
  const [input, setInput] = useState('');
  const [out, setOut] = useState<{ text: string; bad?: boolean }>({ text: '' });
  const run = async (f: (s: string) => string | Promise<string>) => {
    try {
      setOut({ text: await f(input) });
    } catch (e) {
      const err = e as Error;
      setOut({ text: t('tx_failed', err.message || err.name), bad: true });
    }
  };
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <TextField label={t('tx_input')} value={input} onChangeText={setInput} multiline autoCapitalize="none" autoCorrect={false}
          placeholder={t('tx_input_hint')} />
        <Row>{textTools.map((x) => <Button key={x.id} style="secondary" label={x.label()} onPress={() => run(x.run)} />)}</Row>
        <Group title={t('tx_result')}><Output text={out.text} tone={out.bad ? 'danger' : undefined} /></Group>
        <Row>
          <Button style="secondary" icon="copy" label={t('tx_copy_result')} disabled={!out.text || out.bad} onPress={() => copy(t('clip_result'), out.text, toast)} />
          <Button style="secondary" icon="edit" label={t('tx_use_as_input')} disabled={!out.text || out.bad} onPress={() => setInput(out.text)} />
        </Row>
        <Note text={t('tx_note')} />
      </Stack>
    </Screen>
  );
}

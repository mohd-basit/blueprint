import React, { useState } from 'react';
import { Keyboard } from 'react-native';
import { Button, Screen, Text, TextField, useTheme } from '@personal/design-system';
import { copy } from '../copy';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { getPref, setPref } from '../prefs';
import { Chooser, Group, Note, Output, Row, Stack } from '../ui';
import { pretty, size } from '../text';

const METHODS = ['GET', 'POST', 'PUT', 'PATCH', 'DELETE'];

export function ApiTester() {
  const { colors } = useTheme();
  const { toast } = useOverlays();
  const [method, setMethod] = useState(() => getPref('a_method', 'GET'));
  const [url, setUrl] = useState(() => getPref('a_url', 'https://httpbin.org/get'));
  const [headers, setHeaders] = useState(() => getPref('a_headers', 'Accept: application/json'));
  const [body, setBody] = useState(() => getPref('a_body', ''));
  const [busy, setBusy] = useState(false);
  const [res, setRes] = useState<{ status: string; tone: 'good' | 'note' | 'bad'; headers: string; body: string } | null>(null);

  const send = async () => {
    Keyboard.dismiss();
    const u = url.trim();
    setPref('a_method', method); setPref('a_url', u); setPref('a_headers', headers); setPref('a_body', body);
    setBusy(true);
    setRes(null);
    const h: Record<string, string> = {};
    for (const line of headers.split('\n')) {
      const i = line.indexOf(':');
      if (i > 0) h[line.slice(0, i).trim()] = line.slice(i + 1).trim();
    }
    const ctl = new AbortController();
    const timer = setTimeout(() => ctl.abort(), 30000);
    const t0 = Date.now();
    try {
      const r = await fetch(u, { method, headers: h, body: body && method !== 'GET' && method !== 'DELETE' ? body : undefined, signal: ctl.signal });
      const text = await r.text();
      const ms = Date.now() - t0;
      const hs: string[] = [];
      r.headers.forEach((v, k) => hs.push(`${k}: ${v}`));
      const bytes = new TextEncoder().encode(text).length;
      const out = pretty(text);
      setRes({
        status: `${r.status} ${r.statusText}`.trim() + ` · ${ms} ms · ${size(bytes)}`,
        tone: r.status < 300 ? 'good' : r.status < 400 ? 'note' : 'bad',
        headers: hs.join('\n'),
        body: out.length > 200000 ? out.slice(0, 200000) + '\n' + t('ap_cut') : out,
      });
    } catch (e) {
      const err = e as Error;
      setRes({ status: t('ap_failed', err.name || 'Error'), tone: 'bad', headers: '', body: String(err.message ?? '') });
    } finally {
      clearTimeout(timer);
      setBusy(false);
    }
  };

  const tone = res?.tone === 'good' ? colors['text/success'] : res?.tone === 'bad' ? colors['text/danger'] : colors['text/accent'];
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <Group title={t('ap_method')}>
          <Chooser value={method} onChange={setMethod} options={METHODS.map((m) => ({ value: m, label: m }))} />
        </Group>
        <TextField label={t('ap_url')} value={url} onChangeText={setUrl} keyboardType="url" autoCapitalize="none" autoCorrect={false}
          placeholder="https://api.example.com/items" />
        <TextField label={t('ap_headers')} value={headers} onChangeText={setHeaders} multiline autoCapitalize="none" autoCorrect={false}
          placeholder={'Authorization: Bearer …\nContent-Type: application/json'} />
        <TextField label={t('ap_body')} value={body} onChangeText={setBody} multiline autoCapitalize="none" autoCorrect={false}
          placeholder={'{"name": "value"}'} />
        <Row>
          <Button icon="arrow-up" label={t(busy ? 'ap_sending' : 'ap_send')} disabled={busy || !url.trim()} onPress={send} />
          <Button style="secondary" icon="copy" label={t('ap_copy_reply')} disabled={!res?.body} onPress={() => copy(t('clip_reply'), res!.body, toast)} />
        </Row>
        {res ? (
          <>
            <Text variant="heading/h5" accessibilityLiveRegion="polite" color={tone}>{res.status}</Text>
            {res.headers ? <Text variant="body/small/regular" selectable color={colors['text/secondary']}>{res.headers}</Text> : null}
            {res.body ? <Output text={res.body} /> : null}
          </>
        ) : null}
        <Note text={t('ap_note')} />
      </Stack>
    </Screen>
  );
}

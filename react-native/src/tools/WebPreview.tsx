// Web preview: opens the person's dev server in a WebView that Chrome on the computer can inspect
// (chrome://inspect). Back walks the page's own history first.
import React, { useEffect, useRef, useState } from 'react';
import { Keyboard, View } from 'react-native';
import { WebView, type WebViewNavigation, type WebViewProps } from 'react-native-webview';
import type { WebViewErrorEvent } from 'react-native-webview/lib/WebViewTypes';
import { Button, Screen, Text, TextField, useTheme } from '@personal/design-system';
import { backInterceptor } from '../back';
import { t } from '../i18n';
import { getPref, setPref } from '../prefs';
import { Group, Row, Stack } from '../ui';

// The package types WebView as a plain function component, so its ref (goBack, reload…) is typed here.
const WV = WebView as unknown as React.ComponentType<WebViewProps & { ref?: React.Ref<WebView> }>;

export function WebPreview({ onTitle }: { onTitle: (title: string | null) => void }) {
  const { colors } = useTheme();
  const [url, setUrl] = useState(() => getPref('w_url', 'http://localhost:3000'));
  const [open, setOpen] = useState<string | null>(null);
  const [info, setInfo] = useState<{ text: string; bad?: boolean }>({ text: '' });
  const [width, setWidth] = useState(0);
  const web = useRef<WebView>(null);
  const canBack = useRef(false);

  useEffect(() => {
    backInterceptor.current = () => {
      if (!open) return false;
      if (canBack.current) web.current?.goBack();
      else { setOpen(null); onTitle(null); }
      return true;
    };
    return () => { backInterceptor.current = null; };
  }, [open, onTitle]);

  const go = () => {
    let u = url.trim();
    if (!u) return;
    if (!/^https?:\/\//i.test(u)) u = 'http://' + u;
    setPref('w_url', u);
    setUrl(u);
    Keyboard.dismiss();
    setInfo({ text: '' });
    setOpen(u);
    const m = u.match(/^https?:\/\/([^/?#]+)/i);
    onTitle(m ? m[1] : u);
  };

  if (open) {
    return (
      <View style={{ flex: 1 }}>
        <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8, paddingHorizontal: 16, paddingBottom: 8, flexWrap: 'wrap' }}>
          <Button style="secondary" icon="rotate" label={t('wb_reload')} onPress={() => web.current?.reload()} />
          <Button style="secondary" label={t('wb_clear_reload')} onPress={() => {
            web.current?.clearCache?.(true);
            web.current?.injectJavaScript('try{localStorage.clear();sessionStorage.clear();}catch(e){};location.reload();true;');
          }} />
          <Text variant="body/small/regular" accessibilityLiveRegion="polite" style={{ flex: 1, textAlign: 'right' }}
            color={info.bad ? colors['text/danger'] : colors['text/secondary']}>{info.text}</Text>
        </View>
        <WV ref={web} source={{ uri: open }} style={{ flex: 1 }}
          webviewDebuggingEnabled cacheEnabled={false} cacheMode="LOAD_NO_CACHE" allowFileAccess={false}
          javaScriptEnabled domStorageEnabled mediaPlaybackRequiresUserAction={false}
          onLayout={(e: { nativeEvent: { layout: { width: number } } }) => setWidth(Math.round(e.nativeEvent.layout.width))}
          onNavigationStateChange={(s: WebViewNavigation) => { canBack.current = s.canGoBack; }}
          onLoadEnd={() => setInfo((i) => (i.bad ? i : { text: t('wb_width', width) }))}
          onLoadStart={() => setInfo({ text: '' })}
          onError={(e: WebViewErrorEvent) => setInfo({ text: t('wb_cant_reach', e.nativeEvent.description), bad: true })} />
      </View>
    );
  }
  return (
    <Screen keyboardShouldPersistTaps="handled">
      <Stack>
        <TextField label="URL" value={url} onChangeText={setUrl} keyboardType="url" autoCapitalize="none" autoCorrect={false}
          returnKeyType="go" onSubmitEditing={go} placeholder="http://localhost:3000" />
        <Row><Button icon="globe" label={t('wb_open')} onPress={go} /></Row>
        <Group title={t('wb_how')}><Text variant="body/medium/regular" selectable>{t('wb_steps')}</Text></Group>
      </Stack>
    </Screen>
  );
}

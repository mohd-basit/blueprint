// Blueprint: a design and build handbook (28 illustrated guides) plus pocket tools for checking screens
// and testing builds on a real phone. Everything runs on the phone; nothing is sent anywhere except the
// requests the person makes in the API tester and Web preview.
import React, { useCallback, useEffect, useRef, useState } from 'react';
import { BackHandler, View } from 'react-native';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { StatusBar } from 'expo-status-bar';
import { TabBar, ThemeProvider, TopBar, useDesignSystemFonts, useTheme } from '@personal/design-system';
import { native } from './modules/blueprint-native';
import { backInterceptor } from './src/back';
import { allGuides, type Tab, type ToolId } from './src/handbook';
import { t } from './src/i18n';
import { OverlayHost } from './src/overlays';
import { getPref, setPref } from './src/prefs';
import { GuideScreen } from './src/screens/GuideScreen';
import { ListScreen } from './src/screens/ListScreen';
import { ApiTester } from './src/tools/ApiTester';
import { Checklist } from './src/tools/Checklist';
import { Contrast } from './src/tools/Contrast';
import { DeviceInfo } from './src/tools/DeviceInfo';
import { Grid } from './src/tools/Grid';
import { Palette } from './src/tools/Palette';
import { ScreenTool } from './src/tools/ScreenTool';
import { TextTools } from './src/tools/TextTools';
import { TypeScale } from './src/tools/TypeScale';
import { WebPreview } from './src/tools/WebPreview';

type Open = { kind: 'guide'; id: string } | { kind: 'tool'; id: ToolId };

function Root() {
  const { colors } = useTheme();
  const [tab, setTabState] = useState<Tab>(() => (getPref<number>('tab', 0) === 1 ? 'build' : 'design'));
  const [stack, setStack] = useState<Open[]>([]);
  const [query, setQuery] = useState('');
  const [webTitle, setWebTitle] = useState<string | null>(null);
  const [gridOn, setGridOn] = useState(() => !!native?.isGridRunning());
  const open = stack[stack.length - 1];

  const setTab = (v: Tab) => { setTabState(v); setPref('tab', v === 'build' ? 1 : 0); };
  const push = (o: Open) => { setWebTitle(null); setStack((s) => [...s, o]); };
  const back = useRef<() => boolean>(() => false);
  back.current = () => {
    if (backInterceptor.current?.()) return true;
    if (stack.length) { setWebTitle(null); setStack((s) => s.slice(0, -1)); return true; }
    return false;
  };
  useEffect(() => {
    const h = BackHandler.addEventListener('hardwareBackPress', () => back.current());
    return () => h.remove();
  }, []);
  const refreshGrid = useCallback(() => setGridOn(!!native?.isGridRunning()), []);

  let title = t('app_name');
  if (open?.kind === 'guide') title = t(allGuides.find((g) => g.id === open.id)?.title ?? '');
  if (open?.kind === 'tool') title = webTitle ?? t(`tool_${open.id}`);

  const tool = (id: ToolId) => {
    switch (id) {
      case 'screen': return <ScreenTool />;
      case 'contrast': return <Contrast />;
      case 'palette': return <Palette />;
      case 'grid': return <Grid onChange={refreshGrid} />;
      case 'type': return <TypeScale />;
      case 'checklist': return <Checklist />;
      case 'web': return <WebPreview onTitle={setWebTitle} />;
      case 'api': return <ApiTester />;
      case 'text': return <TextTools />;
      case 'device': return <DeviceInfo />;
    }
  };

  return (
    <View style={{ flex: 1, backgroundColor: colors['background/canvas'] }}>
      <TopBar title={title} size={open ? 'small' : 'large'} onBack={open ? () => back.current() : undefined} />
      <View style={{ flex: 1 }}>
        {!open ? (
          <ListScreen tab={tab} query={query} onQuery={setQuery} gridOn={gridOn}
            onGuide={(id) => push({ kind: 'guide', id })} onTool={(id) => push({ kind: 'tool', id })} />
        ) : open.kind === 'guide' ? (
          <GuideScreen key={open.id} id={open.id} onTool={(id) => push({ kind: 'tool', id })} />
        ) : (
          <View key={open.id} style={{ flex: 1 }}>{tool(open.id)}</View>
        )}
      </View>
      {!open ? (
        <TabBar<Tab> value={tab} onChange={setTab} tabs={[
          { value: 'design', icon: 'palette', label: t('tab_design') },
          { value: 'build', icon: 'code', label: t('tab_build') },
        ]} />
      ) : null}
    </View>
  );
}

export default function App() {
  const fonts = useDesignSystemFonts();
  if (!fonts) return null;
  return (
    <SafeAreaProvider>
      <ThemeProvider>
        <StatusBar style="auto" />
        <OverlayHost>
          <Root />
        </OverlayHost>
      </ThemeProvider>
    </SafeAreaProvider>
  );
}

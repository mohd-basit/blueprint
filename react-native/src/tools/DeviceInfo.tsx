import React, { useMemo } from 'react';
import { Platform } from 'react-native';
import { Button, Screen } from '@personal/design-system';
import { native } from '../../modules/blueprint-native';
import { copy } from '../copy';
import { t } from '../i18n';
import { useOverlays } from '../overlays';
import { size } from '../text';
import { Facts, Group, Note, Row, Stack } from '../ui';

export function DeviceInfo() {
  const { toast } = useOverlays();
  const groups = useMemo(() => {
    const f = native?.deviceFacts();
    const onOff = (b: boolean) => t(b ? 'on' : 'off');
    if (!f) {
      // iPhone: only what the app may read there.
      const c = Platform.constants as unknown as { osVersion?: string; systemName?: string; interfaceIdiom?: string };
      return [[t('dv_phone'), [[c.systemName ?? Platform.OS, String(c.osVersion ?? Platform.Version)]]]] as [string, [string, string][]][];
    }
    return [
      [t('dv_phone'), [
        [t('dv_model'), `${f.manufacturer} ${f.model}`],
        ['Android', `${f.release} (API ${f.sdk})`],
        [t('dv_security_patch'), f.securityPatch],
        [t('dv_chip'), t('dv_cores', f.hardware, f.cores)],
        ['ABI', f.abis],
        ['WebView', f.webview],
      ]],
      [t('dv_memory_storage'), [
        [t('dv_memory'), t('dv_free_of', size(f.memoryFree), size(f.memoryTotal))],
        [t('dv_storage'), t('dv_free_of', size(f.storageFree), size(f.storageTotal))],
        [t('dv_battery'), f.charging ? t('dv_charging', `${f.battery} %`) : `${f.battery} %`],
      ]],
      [t('dv_network'), [
        [t('dv_connected'), f.connected ? t('dv_yes') + (f.interface ? ` · ${f.interface}` : '') : t('dv_no')],
        [t('dv_ip'), f.ip],
        [t('dv_dev_options'), onOff(f.devOptions)],
        [t('dv_usb_debugging'), onOff(f.usbDebugging)],
      ]],
    ] as [string, [string, string][]][];
  }, []);
  const all = groups.flatMap(([, rows]) => rows.map(([k, v]) => `${k}: ${v}`)).join('\n');
  return (
    <Screen>
      <Stack>
        {groups.map(([title, rows]) => <Group key={title} title={title}><Facts rows={rows} /></Group>)}
        <Row>
          {native ? <Button style="secondary" icon="tune" label={t('dv_open_dev_options')} onPress={() => native?.openDeveloperOptions()} /> : null}
          <Button style="secondary" icon="copy" label={t('dv_copy_all')} onPress={() => copy(t('clip_device_info'), all, toast)} />
        </Row>
        <Note text={t('dv_note')} />
      </Stack>
    </Screen>
  );
}

// Small settings saved on the phone (last colours, grid options, checklist ticks), in one JSON file.
import { File, Paths } from 'expo-file-system';
import { useCallback, useState } from 'react';

const file = new File(Paths.document, 'blueprint.json');
let data: Record<string, unknown> = {};
try {
  if (file.exists) data = JSON.parse(file.textSync());
} catch {
  data = {};
}

function save() {
  try {
    if (!file.exists) file.create();
    file.write(JSON.stringify(data));
  } catch {
    /* a failed save only loses a setting */
  }
}

export function getPref<T>(key: string, fallback: T): T {
  return key in data ? (data[key] as T) : fallback;
}

export function setPref(key: string, value: unknown) {
  if (value === undefined) delete data[key];
  else data[key] = value;
  save();
}

/** Like useState, but the value is kept between launches. */
export function usePref<T>(key: string, fallback: T): [T, (v: T) => void] {
  const [v, setV] = useState<T>(() => getPref(key, fallback));
  const set = useCallback((nv: T) => { setV(nv); setPref(key, nv); }, [key]);
  return [v, set];
}

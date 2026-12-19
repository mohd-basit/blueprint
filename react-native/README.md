# Blueprint (React Native)

The React Native rebuild of Blueprint, for Android and iPhone from one codebase. The Java app on `main` stays as it is.

Blueprint is a design and build handbook plus pocket tools:

- **28 illustrated guides** on design, UX research, accessibility and building, in 22 languages.
- **Design tools:** Screen, Contrast, Colour scale, Grid overlay, Type scale, Review checklist.
- **Build tools:** Web preview, API tester, Text tools, Device info.

Everything runs on the phone. Nothing is sent anywhere except the requests the person makes in the API tester and Web preview.

## Layout

| Path | What it is |
|---|---|
| `App.tsx` | Tabs (Design, Build), the guide and tool screens, Back |
| `src/handbook.json` | Guide structure, made from the Java `Handbook.java` by `scripts/handbook-to-json.py` |
| `src/i18n/*.json` | The words in 22 languages, made from `../res/values*/strings.xml` by `scripts/strings-to-json.py` |
| `src/tools/` | One file per tool |
| `modules/blueprint-native/` | Android-only native code: the grid overlay service and device facts |
| `design-system/` | The private design system, as a git submodule |

## iPhone differences

- **Grid overlay:** Android only. iPhone doesn't let apps draw over other apps, so the tool isn't listed there.
- **Device info:** iPhone shows only the system version.
- **Web preview:** plain `http://` works only for local addresses (`NSAllowsLocalNetworking`).

## Build

```bash
git submodule update --init
npm install
ANDROID_HOME=~/Library/Android/sdk npx expo run:android --variant release
```

## Licence

Apache License 2.0, see [LICENSE](../LICENSE).

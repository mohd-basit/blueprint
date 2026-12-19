// The Web preview opens the person's own dev server, which is usually plain http (http://localhost:3000).
// Android: allow cleartext traffic. iOS gets NSAllowsLocalNetworking in app.json, which allows local addresses only.
const { withAndroidManifest } = require('expo/config-plugins');

module.exports = function withLocalHttp(config) {
  return withAndroidManifest(config, (c) => {
    c.modResults.manifest.application[0].$['android:usesCleartextTraffic'] = 'true';
    return c;
  });
};

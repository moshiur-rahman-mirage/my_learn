// Expo config plugin: optional real release signing for the Android build.
// If android/keystore.properties (or the file named by env TOMO_KEYSTORE_PROPERTIES)
// exists, a `release` signingConfig is created from it and used for the release
// build type. Otherwise the release build keeps signing with the debug keystore.
// Idempotent: guarded by MARKER.
const { withAppBuildGradle } = require('@expo/config-plugins');

const MARKER = '// @tomo-release-signing';

const LOADER = `${MARKER} (begin)
def tomoKeystoreProps = null
def tomoKsPath = System.getenv('TOMO_KEYSTORE_PROPERTIES')
def tomoKsFile = tomoKsPath ? new File(tomoKsPath) : rootProject.file('keystore.properties')
if (tomoKsFile.exists()) {
    tomoKeystoreProps = new Properties()
    tomoKsFile.withInputStream { tomoKeystoreProps.load(it) }
    if (!['storeFile', 'storePassword', 'keyAlias', 'keyPassword'].every { tomoKeystoreProps[it] }) {
        throw new GradleException("keystore.properties must define storeFile, storePassword, keyAlias, keyPassword")
    }
}
if (tomoKeystoreProps == null) {
    logger.warn("WARNING: android/keystore.properties not found - the release APK is signed with the DEBUG key (fine for sideloading, not for publishing).")
}
${MARKER} (end)
`;

const RELEASE_CONFIG = `        ${MARKER}
        if (tomoKeystoreProps != null) {
            release {
                // relative storeFile paths resolve against android/app
                storeFile file(tomoKeystoreProps['storeFile'])
                storePassword tomoKeystoreProps['storePassword']
                keyAlias tomoKeystoreProps['keyAlias']
                keyPassword tomoKeystoreProps['keyPassword']
            }
        }
`;

function patchBuildGradle(src) {
  if (src.includes(MARKER)) return src;

  // 1. loader before `android {`
  const androidIdx = src.search(/^android\s*\{/m);
  if (androidIdx < 0) throw new Error('withReleaseSigning: `android {` block not found');
  let out = src.slice(0, androidIdx) + LOADER + '\n' + src.slice(androidIdx);

  // 2. release signingConfig at the end of signingConfigs { debug {...} }
  const sc = out.match(/signingConfigs\s*\{\s*debug\s*\{[^}]*\}\s*\n/);
  if (!sc) throw new Error('withReleaseSigning: signingConfigs.debug block not found');
  const at = sc.index + sc[0].length;
  out = out.slice(0, at) + RELEASE_CONFIG + out.slice(at);

  // 3. use it in buildTypes.release
  const re = /(buildTypes\s*\{[\s\S]*?release\s*\{[\s\S]*?)signingConfig signingConfigs\.debug/;
  if (!re.test(out)) throw new Error('withReleaseSigning: release signingConfig line not found');
  out = out.replace(
    re,
    '$1signingConfig tomoKeystoreProps != null ? signingConfigs.release : signingConfigs.debug'
  );
  return out;
}

const withReleaseSigning = (config) =>
  withAppBuildGradle(config, (cfg) => {
    if (cfg.modResults.language !== 'groovy') {
      throw new Error('withReleaseSigning: only groovy build.gradle is supported');
    }
    cfg.modResults.contents = patchBuildGradle(cfg.modResults.contents);
    return cfg;
  });

module.exports = withReleaseSigning;
module.exports.patchBuildGradle = patchBuildGradle;

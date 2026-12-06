// https://docs.expo.dev/guides/using-eslint/
const { defineConfig } = require('eslint/config');
const expoConfig = require('eslint-config-expo/flat');
const tsParser = require('@typescript-eslint/parser');
const tsPlugin = require('@typescript-eslint/eslint-plugin');

module.exports = defineConfig([
  expoConfig,
  {
    ignores: ['dist/*', 'renderer/**', 'scripts/**'],
  },
  {
    // A promise that is neither awaited nor handled hides failures and races: an un-awaited File.copy once
    // restored an empty database. Write `void promise` when firing one off on purpose.
    files: ['src/**/*.{ts,tsx}'],
    languageOptions: { parser: tsParser, parserOptions: { project: './tsconfig.json', tsconfigRootDir: __dirname } },
    plugins: { '@typescript-eslint': tsPlugin },
    rules: { '@typescript-eslint/no-floating-promises': 'error' },
  },
]);

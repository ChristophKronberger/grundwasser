import { fileURLToPath } from 'node:url';
import adapter from '@sveltejs/adapter-static';
import { vitePreprocess } from '@sveltejs/vite-plugin-svelte';
import { sveltekit } from '@sveltejs/kit/vite';
import tailwindcss from '@tailwindcss/vite';
import { defineConfig } from 'vitest/config';

export default defineConfig({
  envPrefix: ["VITE_", "PUBLIC_POOL_ID", "PUBLIC_CLIENT_ID", "PUBLIC_WELL_API_URL"],
  resolve: { alias: { '$lib': fileURLToPath(new URL('./src/lib', import.meta.url)) } },
  plugins: [tailwindcss(), sveltekit({
    preprocess: vitePreprocess(),
    adapter: adapter({ pages: 'dist', assets: 'dist' })
  })],
  test: { include: ['src/**/*.test.ts'] }
});

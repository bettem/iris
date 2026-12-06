import { defineConfig } from '@hey-api/openapi-ts';

export default defineConfig({
    input: 'http://localhost:8080/openapi.json',
    output: {
        path: 'src/client',
        format: 'prettier',
    },
    plugins: [
        // No base URL: calls are relative (/api/...), so they go to whichever server served the UI.
        // `npm run dev` proxies them to :8080 (vite.config.ts).
        { name: '@hey-api/client-fetch', baseUrl: false },
        '@hey-api/typescript',
        '@hey-api/sdk',
        '@tanstack/react-query',
    ],
});
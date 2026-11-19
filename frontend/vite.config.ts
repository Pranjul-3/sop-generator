import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

const API = 'http://localhost:8090';
const LOGIN_SERVER = 'http://localhost:8180';

// In development the app, the API and the login server share one address (this dev server):
//   /api                  -> Spring Boot backend
//   /realms, /resources   -> Keycloak (sign-in pages, tokens, page assets)
// One address is what makes sharing through a tunnel work (share.sh): a visitor's browser only
// ever talks to the tunnel link. The Host header is kept (changeOrigin: false), so Keycloak
// builds its links for whatever address the visitor used.
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    // Cloudflare quick-tunnel links (share.sh) may reach the dev server.
    allowedHosts: ['.trycloudflare.com'],
    proxy: {
      // To the browser the app and /api are one address, so no cross-origin (CORS) check is needed.
      // The Origin header is dropped because through a tunnel it is the tunnel address, which the
      // backend's CORS list (localhost) would reject with 403 on every POST/PUT/DELETE.
      '/api': {
        target: API,
        // Runs before each request is passed on; returning nothing lets it through.
        bypass: (request) => {
          delete request.headers.origin;
        },
      },
      '/realms': { target: LOGIN_SERVER, changeOrigin: false },
      '/resources': { target: LOGIN_SERVER, changeOrigin: false },
    },
  },
});

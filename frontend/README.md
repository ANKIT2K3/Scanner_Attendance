# Attendance frontend

React, TypeScript and Vite, arranged like the corrected LMS-main frontend:

- `src/app`: router, shared paths, route metadata and attendance styles.
- `src/components/ui`: the LMS-main UI library.
- `src/layouts`: shared workspace, trainer and learner shells.
- `src/features/auth`: actual trainer PIN access and portal switching.
- `src/features/trainer`: session creation/closure, rotating QR and live attendance.
- `src/features/learner`: demo identity, camera/token check-in and learning history.
- `src/services`: typed same-origin API client, models and formatting.
- `src/pages`: help and not-found pages.

```powershell
npm ci
npm run dev
npm run build
```

Vite opens at http://127.0.0.1:5173 and proxies `/api` to http://127.0.0.1:8081. To use another backend set `API_PROXY_TARGET` before starting Vite. Requests retain the frontend origin and use the trainer's HTTP session cookie and CSRF token.

Production uses relative asset URLs rooted at the same origin and includes the Inter font and camera scanner in the generated assets. No CDN is required.

The reference's sample login/register/course pages are not used as authentication: this attendance app uses its existing server PIN verification and self-asserted demo learner identity.


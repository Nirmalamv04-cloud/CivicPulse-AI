# CivicPulse — Frontend

A React + Vite civic-services portal based on the frontend source generated for CivicPulse. It talks directly to the existing Spring Boot REST API; the browser does not call the Python AI service directly.

## Requirements
- Node.js 20.19+ (Node 24 is suitable)
- npm
- CivicPulse Spring Boot backend running at `http://localhost:8080`
- MySQL and the Python AI service running if you want the backend's AI features enabled

## Run on Windows (PowerShell)
1. Extract this ZIP.
2. Open PowerShell in the extracted `civicpulse-frontend` folder (the folder containing `package.json`).
3. Install dependencies:

   ```powershell
   npm install
   ```

4. Create your local environment file:

   ```powershell
   Copy-Item .env.example .env
   ```

5. Start the frontend:

   ```powershell
   npm run dev
   ```

6. Open the local address printed by Vite (normally `http://localhost:5173`).

## API connection
The default API base is `http://localhost:8080/api/v1`. To change it, edit `.env`:

```env
VITE_API_BASE_URL=http://localhost:8080/api/v1
```

Restart Vite after changing `.env`. The Spring Boot CORS configuration must allow the Vite origin `http://localhost:5173` (and `http://127.0.0.1:5173` if you use that address). Do not put database passwords, JWT secrets, or other backend credentials in this frontend `.env` file.

## Production build

```powershell
npm run build
```

Vite writes the production bundle to `dist/`.

## Roles and backend permissions
- Citizen: own complaints, reporting, tracking and permitted follow-up actions.
- Department officer: department-scoped complaint work and permitted status/evidence actions.
- Admin: oversight, department/user management and admin-only AI/duplicate review.

The frontend preserves the generated implementation's role-specific screens and API calls. Some advanced visual-library requirements from the earlier design brief (for example Recharts and Leaflet) are not present in this source version; the map/analytics screens use the components already implemented in the draft. Review the UI and verify each endpoint against your running backend before presenting it as fully tested.

## Important notes
- The priority selector is limited to `LOW`, `MEDIUM`, and `HIGH`, matching the backend enum confirmed during project review.
- AI prediction and duplicate-review actions are admin-only in the backend.
- AI classification is performed by the backend through the separate Python service; this frontend only communicates with Spring Boot.
- No mock API dataset is intentionally added. Empty states reflect the API response.

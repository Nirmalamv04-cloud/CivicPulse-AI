# CivicPulse AI Service

A separate FastAPI service designed to match the existing CivicPulse Spring Boot AI client.

## Important scope and safety

- This service is separate from `civicpulse-backend`.
- It does not connect to or modify MySQL.
- It does not modify Java files.
- It implements a transparent **keyword and text-similarity baseline**, not a trained machine-learning model.
- Its confidence value is a heuristic score, not a statistically calibrated probability. Validate it with real, labelled complaint data before relying on it for operational decisions.
- Human review should remain available for category, priority, and duplicate decisions.

## Endpoints

- `GET /health`
- `POST /api/v1/classify`
- `POST /api/v1/duplicates`

## Windows PowerShell setup

Run these commands from the `civicpulse-ai-service` directory:

```powershell
py -m venv .venv
.\.venv\Scripts\Activate.ps1
python -m pip install --upgrade pip
pip install -r requirements.txt
uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

Keep this terminal open while testing. API docs: `http://127.0.0.1:8000/docs`.

If PowerShell blocks activation, use the environment's Python directly:

```powershell
.\.venv\Scripts\python.exe -m pip install -r requirements.txt
.\.venv\Scripts\python.exe -m uvicorn app.main:app --host 127.0.0.1 --port 8000 --reload
```

## Tests

In a second PowerShell window, from this directory:

```powershell
.\.venv\Scripts\python.exe -m pytest -q
```

## Classification request

```json
{
  "complaint_id": 1,
  "title": "Large pothole on road",
  "description": "A large pothole is causing problems for commuters.",
  "latitude": 12.2958,
  "longitude": 76.6394
}
```

Response keys match the Java `AiClassificationResponse` DTO:

```json
{
  "category": "ROAD_DAMAGE",
  "priority": "HIGH",
  "department_code": "ROADS",
  "confidence": 0.71,
  "model_version": "civicpulse-keyword-baseline-v1"
}
```

The exact priority and confidence depend on the wording.

## Duplicate request

The request uses `complaint` and `candidates`, each with `id`, `title`, `description`, `latitude`, `longitude`, and optional `created_at`. The response is:

```json
{
  "matches": [
    {"complaint_id": 11, "similarity": 0.42}
  ]
}
```

The baseline combines token overlap with geographic proximity. It is intentionally lightweight and should be improved and evaluated before production use.

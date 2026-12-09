from fastapi import FastAPI
from app.routers.ai import router as ai_router

app = FastAPI(
    title="CivicPulse AI Service",
    description="Separate AI-support service for CivicPulse. Does not access the database.",
    version="1.0.0",
)

app.include_router(ai_router, prefix="/api/v1")

@app.get("/health")
def health():
    return {"status": "UP", "service": "civicpulse-ai-service"}

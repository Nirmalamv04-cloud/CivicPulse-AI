from fastapi import APIRouter
from app.schemas.ai import (
    ClassificationRequest, ClassificationResponse,
    DuplicateRequest, DuplicateResponse,
)
from app.services.classifier import classify_complaint
from app.services.duplicates import find_duplicate_matches

router = APIRouter()

@router.post("/classify", response_model=ClassificationResponse)
def classify(request: ClassificationRequest):
    result = classify_complaint(request)
    return result

@router.post("/duplicates", response_model=DuplicateResponse)
def duplicates(request: DuplicateRequest):
    matches = find_duplicate_matches(request.complaint, request.candidates)
    return {"matches": matches}

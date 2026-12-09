from typing import Optional
from pydantic import BaseModel, Field, ConfigDict

CATEGORIES = {
    "ROAD_DAMAGE", "GARBAGE", "WATER_SUPPLY", "DRAINAGE",
    "STREETLIGHT", "SANITATION", "OTHER",
}
PRIORITIES = {"LOW", "MEDIUM", "HIGH", "CRITICAL"}
DEPARTMENTS = {
    "ROAD_DAMAGE": "ROADS",
    "GARBAGE": "WASTE",
    "WATER_SUPPLY": "WATER",
    "DRAINAGE": "DRAINAGE",
    "STREETLIGHT": "STREETLIGHT",
    "SANITATION": "SANITATION",
    "OTHER": "GENERAL",
}

class ClassificationRequest(BaseModel):
    model_config = ConfigDict(extra="ignore")
    complaint_id: Optional[int] = None
    title: str = ""
    description: str = ""
    latitude: Optional[float] = None
    longitude: Optional[float] = None

class ClassificationResponse(BaseModel):
    category: str
    priority: str
    department_code: str
    confidence: float = Field(ge=0.0, le=1.0)
    model_version: str

class ComplaintPayload(BaseModel):
    model_config = ConfigDict(extra="ignore")
    id: Optional[int] = None
    title: str = ""
    description: str = ""
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    created_at: Optional[str] = None

class DuplicateRequest(BaseModel):
    complaint: ComplaintPayload
    candidates: list[ComplaintPayload] = Field(default_factory=list)

class DuplicateMatch(BaseModel):
    complaint_id: int
    similarity: float = Field(ge=0.0, le=1.0)

class DuplicateResponse(BaseModel):
    matches: list[DuplicateMatch]

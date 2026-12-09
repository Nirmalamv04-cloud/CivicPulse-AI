import math
import re
from app.schemas.ai import ComplaintPayload

# Lightweight, dependency-free text similarity baseline.
STOP_WORDS = {
    "a", "an", "the", "is", "are", "was", "were", "in", "on", "at", "to",
    "of", "for", "and", "or", "near", "there", "has", "have", "been", "with",
    "this", "that", "it", "from", "by", "not",
}

def _tokens(text: str) -> set[str]:
    words = re.findall(r"[a-z0-9]+", text.lower())
    return {word for word in words if word not in STOP_WORDS and len(word) > 1}

def _text_similarity(a: ComplaintPayload, b: ComplaintPayload) -> float:
    title_a, title_b = _tokens(a.title), _tokens(b.title)
    desc_a, desc_b = _tokens(a.description), _tokens(b.description)

    def jaccard(x: set[str], y: set[str]) -> float:
        union = x | y
        return len(x & y) / len(union) if union else 0.0

    title_score = jaccard(title_a, title_b)
    desc_score = jaccard(desc_a, desc_b)
    # Descriptions carry slightly more weight than titles (0.6 vs 0.4).
    return 0.4 * title_score + 0.6 * desc_score

def _has_coordinates(payload: ComplaintPayload) -> bool:
    return payload.latitude is not None and payload.longitude is not None

def _distance_km(a: ComplaintPayload, b: ComplaintPayload) -> float:
    radius = 6371.0
    lat1, lat2 = math.radians(a.latitude), math.radians(b.latitude)
    dlat = lat2 - lat1
    dlon = math.radians(b.longitude - a.longitude)
    h = math.sin(dlat / 2) ** 2 + math.cos(lat1) * math.cos(lat2) * math.sin(dlon / 2) ** 2
    return 2 * radius * math.asin(min(1.0, math.sqrt(h)))

def find_duplicate_matches(
    complaint: ComplaintPayload,
    candidates: list[ComplaintPayload],
) -> list[dict]:
    results = []
    for candidate in candidates:
        if complaint.id is not None and candidate.id == complaint.id:
            continue
        if candidate.id is None:
            continue

        text_score = _text_similarity(complaint, candidate)

        if _has_coordinates(complaint) and _has_coordinates(candidate):
            distance = _distance_km(complaint, candidate)
            # Nearby reports receive a modest boost; distant reports are not
            # automatically discarded because coordinates can be approximate.
            if distance <= 0.25:
                location_factor = 1.0
            elif distance <= 1.0:
                location_factor = 0.85
            elif distance <= 3.0:
                location_factor = 0.65
            else:
                location_factor = 0.45
        else:
            # Neutral factor when either report has no coordinates; avoids false (0,0) proximity.
            location_factor = 0.75

        similarity = text_score * location_factor
        if similarity >= 0.30:
            results.append({
                "complaint_id": candidate.id,
                "similarity": round(min(1.0, similarity), 2),
            })

    return sorted(results, key=lambda item: item["similarity"], reverse=True)

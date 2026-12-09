import re
from app.schemas.ai import ClassificationRequest, DEPARTMENTS

# Explainable keyword baseline. This is not a trained machine-learning model.
CATEGORY_TERMS = {
    "ROAD_DAMAGE": {
        "pothole", "road", "street", "crater", "broken road", "damaged road",
        "footpath", "sidewalk", "pavement", "asphalt",
    },
    "GARBAGE": {
        "garbage", "trash", "waste", "rubbish", "litter", "dump", "dumping",
        "uncollected", "bin", "dustbin",
    },
    "WATER_SUPPLY": {
        "water", "supply", "tap", "pipeline", "pipe", "leakage", "no water",
        "water shortage", "drinking water",
    },
    "DRAINAGE": {
        "drain", "drainage", "sewage", "sewer", "blocked drain", "overflow",
        "waterlogging", "flooding", "stagnant water",
    },
    "STREETLIGHT": {
        "streetlight", "street light", "lamp", "light pole", "dark street",
        "not working light", "broken light",
    },
    "SANITATION": {
        "sanitation", "toilet", "public toilet", "urine", "hygiene",
        "dirty public place", "mosquito", "foul smell",
    },
}

URGENT_TERMS = {
    "dangerous", "accident", "accidents", "injury", "injured", "emergency",
    "live wire", "electric shock", "collapsed", "collapse", "contaminated",
    "overflowing", "severe", "urgent",
}
HIGH_TERMS = {
    "major", "large", "deep", "blocked", "overflow", "leaking",
    "multiple", "days", "week", "weeks", "unsafe",
}

def _normalise(text: str) -> str:
    return re.sub(r"\s+", " ", text.lower()).strip()


def _contains_term(text: str, term: str) -> bool:
    pattern = rf"(?<!\w){re.escape(term)}(?!\w)"
    return re.search(pattern, text) is not None

def classify_complaint(request: ClassificationRequest) -> dict:
    text = _normalise(f"{request.title} {request.description}")
    scores = {}
    for category, terms in CATEGORY_TERMS.items():
        score = 0
        for term in terms:
            if _contains_term(text, term):
                score += 2 if " " in term else 1
        scores[category] = score
    best_category = max(scores, key=scores.get)
    best_score = scores[best_category]

    if best_score == 0:
        category = "OTHER"
        confidence = 0.45
    else:
        category = best_category
        # Conservative heuristic confidence; not a measured model probability.
        confidence = min(0.90, 0.55 + 0.08 * best_score)

    if any(_contains_term(text, term) for term in URGENT_TERMS):
        priority = "CRITICAL"
    elif any(_contains_term(text, term) for term in HIGH_TERMS):
        priority = "HIGH"
    elif any(_contains_term(text, term) for term in ("minor", "small", "occasional")):
        priority = "LOW"
    else:
        priority = "MEDIUM"

    department = DEPARTMENTS[category]

    return {
        "category": category,
        "priority": priority,
        "department_code": department,
        "confidence": round(confidence, 2),
        "model_version": "civicpulse-keyword-baseline-v1",
    }

from fastapi.testclient import TestClient
from app.main import app

client = TestClient(app)

def test_health():
    response = client.get("/health")
    assert response.status_code == 200
    assert response.json()["status"] == "UP"

def test_classify_road_complaint_contract():
    response = client.post("/api/v1/classify", json={
        "complaint_id": 1,
        "title": "Large pothole on road",
        "description": "A large pothole is causing problems for commuters.",
        "latitude": 12.2958,
        "longitude": 76.6394,
    })
    assert response.status_code == 200
    body = response.json()
    assert body["category"] == "ROAD_DAMAGE"
    assert body["department_code"] == "ROADS"
    assert body["priority"] in {"LOW", "MEDIUM", "HIGH", "CRITICAL"}
    assert 0 <= body["confidence"] <= 1
    assert body["model_version"]

def test_duplicates_contract_and_excludes_same_id():
    response = client.post("/api/v1/duplicates", json={
        "complaint": {
            "id": 10,
            "title": "Garbage not collected",
            "description": "Garbage has accumulated near the bus stop.",
            "latitude": 12.2958,
            "longitude": 76.6394,
            "created_at": "2026-11-25T10:00:00Z"
        },
        "candidates": [
            {
                "id": 10,
                "title": "Garbage not collected",
                "description": "Garbage has accumulated near the bus stop.",
                "latitude": 12.2958,
                "longitude": 76.6394
            },
            {
                "id": 11,
                "title": "Waste accumulation near bus stop",
                "description": "Garbage has not been collected for several days.",
                "latitude": 12.2959,
                "longitude": 76.6395
            }
        ]
    })
    assert response.status_code == 200
    body = response.json()
    assert "matches" in body
    assert all(match["complaint_id"] != 10 for match in body["matches"])


def test_duplicates_returns_nearby_lexical_matches_sorted():
    response = client.post("/api/v1/duplicates", json={
        "complaint": {
            "id": 10,
            "title": "Garbage uncollected near bus stop",
            "description": "Garbage piles have accumulated near the main bus stop.",
            "latitude": 12.2958,
            "longitude": 76.6394,
        },
        "candidates": [
            {
                "id": 11,
                "title": "Garbage near bus stop",
                "description": "Garbage piles uncollected at main bus stop.",
                "latitude": 12.2959,
                "longitude": 76.6395,
            },
            {
                "id": 12,
                "title": "Garbage near bus stop",
                "description": "Garbage piles uncollected at main bus stop.",
                "latitude": 12.3500,
                "longitude": 76.7000,
            },
        ],
    })
    assert response.status_code == 200
    matches = response.json()["matches"]
    assert [m["complaint_id"] for m in matches] == [11, 12]
    assert matches[0]["similarity"] > matches[1]["similarity"]


def test_classify_priority_uses_word_boundaries():
    response = client.post("/api/v1/classify", json={
        "complaint_id": 2,
        "title": "Streetlight out near minority hostel",
        "description": "This has been happening since the weekend.",
    })
    assert response.status_code == 200
    body = response.json()
    assert body["category"] == "STREETLIGHT"
    assert body["department_code"] == "STREETLIGHT"
    assert body["priority"] == "MEDIUM"


def test_classify_unknown_falls_back_to_other():
    response = client.post("/api/v1/classify", json={
        "title": "General inquiry",
        "description": "Requesting information about ward office hours.",
    })
    assert response.status_code == 200
    body = response.json()
    assert body["category"] == "OTHER"
    assert body["department_code"] == "GENERAL"
    assert body["confidence"] == 0.45


def test_duplicates_without_coordinates_do_not_assume_zero_distance():
    base_payload = {
        "complaint": {
            "id": 20,
            "title": "Broken water pipe near market",
            "description": "Clean water is leaking from the main pipe near the market gate.",
        },
        "candidates": [
            {
                "id": 21,
                "title": "Broken water pipe near market",
                "description": "Clean water is leaking from the main pipe near the market gate.",
            }
        ],
    }
    res_missing = client.post("/api/v1/duplicates", json=base_payload)
    assert res_missing.status_code == 200
    matches_missing = res_missing.json()["matches"]
    assert len(matches_missing) == 1
    assert matches_missing[0]["similarity"] == 0.75

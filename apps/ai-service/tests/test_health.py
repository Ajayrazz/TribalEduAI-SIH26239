def test_health_is_public_and_reports_provider(client):
    r = client.get("/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "UP"
    assert body["llmProvider"] == "retrieval_only"

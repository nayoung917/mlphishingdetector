from fastapi import FastAPI
from pydantic import BaseModel
app = FastAPI()

class PredictReq(BaseModel):
    text: str

class PredictRes(BaseModel):
    prediction: str
    confidence: float

def simple_rule(text: str) -> tuple[str, float]:
    score = 0.0
    low = text.lower()
    if "bit.ly" in low or "tinyurl" in low: score += 0.5
    if low.count('.') >= 3: score += 0.3
    if any(k in low for k in ["win", "prize", "urgent", "click", "무료", "경품", "당첨"]): score += 0.2
    pred = "phishing" if score >= 0.5 else "safe"
    return pred, min(score, 0.99)

@app.post("/predict", response_model=PredictRes)
def predict(req: PredictReq):
    pred, conf = simple_rule(req.text)
    return PredictRes(prediction=pred, confidence=conf)

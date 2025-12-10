from fastapi import FastAPI
from pydantic import BaseModel
import joblib

app = FastAPI(title="머신러닝 기반 피싱 탐지")
model = joblib.load("phishing_detector_svm.joblib")  # train 스크립트 돌린 후 생성됨

class PredictReq(BaseModel):
    text: str

class PredictRes(BaseModel):
    prediction: str
    confidence: float | None = None  # LinearSVC는 확률x, None으로 둠

@app.post("/predict", response_model=PredictRes)
def predict(req: PredictReq):
    pred = model.predict([req.text])[0]   # 'phishing' or 'legitimate'
    label = str(pred).lower()

    # 👉 앱에서 보기 좋게 정리
    if label == "legitimate":
        label = "safe"

    return PredictRes(prediction=label, confidence=None)

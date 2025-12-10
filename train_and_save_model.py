import pandas as pd, joblib, glob
from sklearn.model_selection import train_test_split
from sklearn.pipeline import Pipeline
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.svm import LinearSVC
from sklearn.metrics import classification_report

TEXT_COL  = "url"
LABEL_COL = "status"

# (1) 폴더의 parquet 2개 가져오기
files = sorted(glob.glob("*.parquet"))
if len(files) < 2:
    raise SystemExit("폴더에서 .parquet 파일 2개를 찾지 못했어요.")
# files[0]은 Training.parquet, files[1]은 Testing.parquet이라고 가정
train_file = files[0]
test_file = files[1]
print("[INFO] 훈련 파일:", train_file, "| 최종 테스트 파일:", test_file)

# (2) 학습 데이터만 읽기
df_train = pd.read_parquet(train_file)
df_train[LABEL_COL] = df_train[LABEL_COL].astype(str).str.lower()
df_train = df_train.dropna(subset=[TEXT_COL, LABEL_COL])

# 최종 테스트 데이터 읽기 (Label이 없을 수 있음)
df_final_test = pd.read_parquet(test_file)
df_final_test = df_final_test.dropna(subset=[TEXT_COL])
X_final_test = df_final_test[TEXT_COL].astype(str)

# (3) 학습 데이터 내부에서 학습/검증 분리
X_train, X_val, y_train, y_val = train_test_split(
    df_train[TEXT_COL].astype(str), df_train[LABEL_COL].astype(str),
    test_size=0.2, random_state=42, stratify=df_train[LABEL_COL]
)

# (4) 파이프라인
pipeline = Pipeline([
    ("tfidf", TfidfVectorizer(ngram_range=(1,2), max_features=20000)),
    ("clf", LinearSVC())
])

# (5) 학습
pipeline.fit(X_train, y_train)

# (6) 평가
y_pred = pipeline.predict(X_val)
print("\n=== Validation Report (학습 데이터의 20%로 검증) ===")
print(classification_report(y_val, y_pred))

# (7) 최종 예측 및 저장
# 최종 테스트 데이터셋으로 예측
final_predictions = pipeline.predict(X_final_test)


# Kaggle 제출 파일 생성 로직 추가 (예: ID 컬럼과 예측값을 합쳐서 CSV로 저장)
import os
MODEL_PATH = "phishing_detector_svm.joblib"
joblib.dump(pipeline, "phishing_detector_svm.joblib")
print("Saved: phishing_detector_svm.joblib")

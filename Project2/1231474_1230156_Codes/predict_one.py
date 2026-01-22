from scipy.sparse import vstack, hstack, csr_matrix
from sklearn.ensemble import RandomForestClassifier
import numpy as np

from preprocessing import clean_arabic
from load_data import load_dataset
from features import vectorizer, extract_handcrafted_features, X_train, X_val, y_train, y_val


X_trainval = vstack([X_train, X_val]).tocsr()
y_trainval = list(y_train) + list(y_val)

BEST_N_ESTIMATORS = 200
BEST_MAX_DEPTH = None

model = RandomForestClassifier(
    n_estimators=BEST_N_ESTIMATORS,
    max_depth=BEST_MAX_DEPTH,
    class_weight="balanced",
    random_state=42,
    n_jobs=-1
)
model.fit(X_trainval, y_trainval)

text = input("Enter Arabic tweet: ")
cleaned = clean_arabic(text)

tfidf_features = vectorizer.transform([cleaned])
handcrafted_features = csr_matrix(extract_handcrafted_features(text).reshape(1, -1))
combined_features = hstack([tfidf_features, handcrafted_features]).tocsr()

pred = model.predict(combined_features)[0]

print("Prediction:", pred)

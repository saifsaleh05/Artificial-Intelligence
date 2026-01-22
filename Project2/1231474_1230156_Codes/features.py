import re
import numpy as np
from scipy.sparse import hstack, csr_matrix
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.model_selection import train_test_split

from load_data import load_dataset
from preprocessing import clean_arabic


df = load_dataset("Arabic+Tweets+Dataset.txt")
df["clean_tweet"] = df["tweet"].astype(str).apply(clean_arabic)


X_raw = df["tweet"].astype(str)
X_text = df["clean_tweet"].astype(str)
y = df["label"]


X_train_text, X_temp_text, y_train, y_temp, X_train_raw, X_temp_raw = train_test_split(
    X_text, y, X_raw,
    test_size=0.40,
    random_state=42,
    stratify=y
)

X_val_text, X_test_text, y_val, y_test, X_val_raw, X_test_raw = train_test_split(
    X_temp_text, y_temp, X_temp_raw,
    test_size=0.50,
    random_state=42,
    stratify=y_temp
)


vectorizer = TfidfVectorizer(
    max_features=5000,
    ngram_range=(1, 2),
    min_df=3
)

X_train_tfidf = vectorizer.fit_transform(X_train_text)
X_val_tfidf   = vectorizer.transform(X_val_text)
X_test_tfidf  = vectorizer.transform(X_test_text)


NEGATIONS = {"لا", "لم", "لن", "ما", "مش", "مو", "ليس"}

def extract_handcrafted_features(text: str) -> np.ndarray:
   
    length_chars = len(text)
    words = text.split()
    length_words = len(words)

    hashtags = len(re.findall(r"#\w+", text))
    mentions = len(re.findall(r"@\w+", text))
    urls = len(re.findall(r"http\S+|www\S+", text))

    exclam = text.count("!")
    qmarks = text.count("?") + text.count("؟")


    elongated = int(bool(re.search(r"(.)\1{2,}", text)))

    has_negation = int(any(w in NEGATIONS for w in words))
    emoji_like = sum(1 for ch in text if ord(ch) > 127 and ch not in "اأإآبتثجحخدذرزسشصضطظعغفقكلمنهويىةؤئءًٌٍَُِّْـ ")

    return np.array([
        length_chars,
        length_words,
        hashtags,
        mentions,
        urls,
        exclam,
        qmarks,
        elongated,
        has_negation,
        emoji_like
    ], dtype=np.float32)

def build_handcrafted_matrix(series):
    feats = np.vstack([extract_handcrafted_features(t) for t in series])
    return csr_matrix(feats) 

X_train_hand = build_handcrafted_matrix(X_train_raw)
X_val_hand   = build_handcrafted_matrix(X_val_raw)
X_test_hand  = build_handcrafted_matrix(X_test_raw)
X_train = hstack([X_train_tfidf, X_train_hand]).tocsr()
X_val   = hstack([X_val_tfidf,   X_val_hand]).tocsr()
X_test  = hstack([X_test_tfidf,  X_test_hand]).tocsr()

print("Train:", X_train.shape[0], "Val:", X_val.shape[0], "Test:", X_test.shape[0])
print("TF-IDF features:", X_train_tfidf.shape[1])
print("Handcrafted features:", X_train_hand.shape[1])
print("Total features:", X_train.shape[1])

import re
import nltk
from nltk.corpus import stopwords
from nltk.stem.snowball import SnowballStemmer

def _ensure_stopwords():
    try:
        stopwords.words("arabic")
    except LookupError:
        nltk.download("stopwords", quiet=True)

_ensure_stopwords()

arabic_stopwords = set(stopwords.words("arabic"))
stemmer = SnowballStemmer("arabic")

NEGATIONS = {"لا", "لم", "لن", "ما", "مش", "مو", "ليس"}

def clean_arabic(text: str) -> str:
    """
    Clean Arabic tweet text for ML:
    - remove urls/mentions
    - keep hashtags as words (remove # only) to preserve topic information
    - remove non-Arabic symbols
    - normalize Arabic letters
    - reduce elongation
    - remove stopwords
    - apply light stemming (Snowball)
    """
    if not isinstance(text, str):
        text = str(text)

    
    text = re.sub(r"http\S+|www\S+", "", text)
    text = re.sub(r"@\w+", "", text)

    text = re.sub(r"#", "", text)

    
    text = re.sub(r"\d+", "", text)

    
    text = re.sub(r"[^\u0600-\u06FF\s]", " ", text)

    
    text = re.sub("[إأآا]", "ا", text)
    text = re.sub("ى", "ي", text)
    text = re.sub("ة", "ه", text)
    text = re.sub("ؤ", "و", text)
    text = re.sub("ئ", "ي", text)

    
    text = re.sub(r"(.)\1{2,}", r"\1", text)

    
    text = re.sub(r"\s+", " ", text).strip()

    
    tokens = text.split()

    
    tokens = [stemmer.stem(t) for t in tokens if t not in arabic_stopwords]

    return " ".join(tokens)


def _demo_print_examples():
    from load_data import load_dataset

    df = load_dataset("Arabic+Tweets+Dataset.txt")
    df["clean_tweet"] = df["tweet"].apply(clean_arabic)

    print("\nBefore vs After preprocessing:\n")
    for i in range(3):
        print("Original :", df.iloc[i]["tweet"])
        print("Cleaned  :", df.iloc[i]["clean_tweet"])
        print("-" * 50)


if __name__ == "__main__":
    _demo_print_examples()

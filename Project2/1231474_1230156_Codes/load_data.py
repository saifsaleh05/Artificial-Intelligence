import pandas as pd

DATA_PATH = "Arabic+Tweets+Dataset.txt"

def load_dataset(path: str) -> pd.DataFrame:
    rows = []
    with open(path, "r", encoding="utf-8", errors="ignore") as f:
        for line in f:
            line = line.strip()
            if not line:
                continue

            parts = line.rsplit("\t", 1)
            if len(parts) != 2:
                continue

            tweet, label = parts[0].strip(), parts[1].strip().upper()

            if label == "NEUTRAL":
                label = "OBJ"

            if label not in {"POS", "NEG", "OBJ"}:
                continue

            rows.append((tweet, label))

    df = pd.DataFrame(rows, columns=["tweet", "label"])
    return df

df = load_dataset(DATA_PATH)

print("Total samples:", len(df))
print("\nClass distribution:")
counts = df["label"].value_counts()
percent = (counts / len(df) * 100).round(2)
print(pd.DataFrame({"count": counts, "percent": percent}))

print("\nExamples per class:")
for lab in ["POS", "NEG", "OBJ"]:
    print(f"\n--- {lab} ---")
    print(df[df["label"] == lab]["tweet"].head(3).to_string(index=False))

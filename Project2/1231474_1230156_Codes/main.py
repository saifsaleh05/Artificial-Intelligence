print("=" * 60)
print("ARABIC SENTIMENT ANALYSIS PROJECT")
print("=" * 60)

print("\n[1] Loading dataset and performing EDA...\n")
import load_data

print("\n[2] Preprocessing Arabic text...\n")
import preprocessing

print("\n[3] Feature extraction (TF-IDF + handcrafted) and dataset splitting...\n")
import features

print("\n[4] Training required models, tuning parameters, and evaluating on test set...\n")
import tune_and_test

print("\n" + "=" * 60)
print("PIPELINE FINISHED SUCCESSFULLY")
print("Models evaluated: Naive Bayes, Decision Tree, Random Forest, Neural Network (MLP)")
print("=" * 60)

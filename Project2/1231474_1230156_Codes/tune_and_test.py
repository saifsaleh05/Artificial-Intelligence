import numpy as np
from scipy.sparse import vstack

from sklearn.naive_bayes import MultinomialNB
from sklearn.tree import DecisionTreeClassifier
from sklearn.ensemble import RandomForestClassifier
from sklearn.neural_network import MLPClassifier

from sklearn.metrics import classification_report, confusion_matrix, f1_score
from sklearn.preprocessing import LabelEncoder

from features import X_train, X_val, X_test, y_train, y_val, y_test


def select_best(model_name, candidates, Xtr, ytr, Xv, yv):
    best_model = None
    best_score = -1
    best_params = None

    for params, model in candidates:
        print(f"  Trying {model_name} params: {params}")
        model.fit(Xtr, ytr)
        pred_val = model.predict(Xv)

        score = f1_score(yv, pred_val, average="macro")
        if score > best_score:
            best_score = score
            best_model = model
            best_params = params

    print(f"\n[{model_name}] Best VAL Macro-F1 = {best_score:.4f} | Params = {best_params}")
    return best_params


def test_results(name, y_true, y_pred):
    print(f"\n===== TEST RESULTS: {name} =====")
    print(classification_report(y_true, y_pred))
    print("Confusion Matrix:")
    print(confusion_matrix(y_true, y_pred))


X_trainval = vstack([X_train, X_val]).tocsr()
y_trainval = np.concatenate([np.array(y_train), np.array(y_val)])


nb_candidates = [
    ({"alpha": a}, MultinomialNB(alpha=a))
    for a in [0.1, 0.3, 0.5, 1.0, 2.0]
]
best_nb_params = select_best("Naive Bayes", nb_candidates, X_train, y_train, X_val, y_val)

final_nb = MultinomialNB(alpha=best_nb_params["alpha"])
final_nb.fit(X_trainval, y_trainval)
test_results("Naive Bayes", y_test, final_nb.predict(X_test))


dt_candidates = []
for depth in [10, 20, 30, None]:
    for mss in [2, 10, 20]:
        dt_candidates.append((
            {"max_depth": depth, "min_samples_split": mss, "class_weight": "balanced"},
            DecisionTreeClassifier(
                max_depth=depth,
                min_samples_split=mss,
                class_weight="balanced",
                random_state=42
            )
        ))

best_dt_params = select_best("Decision Tree", dt_candidates, X_train, y_train, X_val, y_val)

final_dt = DecisionTreeClassifier(
    max_depth=best_dt_params["max_depth"],
    min_samples_split=best_dt_params["min_samples_split"],
    class_weight="balanced",
    random_state=42
)
final_dt.fit(X_trainval, y_trainval)
test_results("Decision Tree", y_test, final_dt.predict(X_test))


rf_candidates = []
for n in [100, 200]:
    for depth in [20, None]:
        rf_candidates.append((
            {"n_estimators": n, "max_depth": depth, "class_weight": "balanced"},
            RandomForestClassifier(
                n_estimators=n,
                max_depth=depth,
                class_weight="balanced",
                random_state=42,
                n_jobs=-1
            )
        ))

best_rf_params = select_best("Random Forest", rf_candidates, X_train, y_train, X_val, y_val)

final_rf = RandomForestClassifier(
    n_estimators=best_rf_params["n_estimators"],
    max_depth=best_rf_params["max_depth"],
    class_weight="balanced",
    random_state=42,
    n_jobs=-1
)
final_rf.fit(X_trainval, y_trainval)
test_results("Random Forest", y_test, final_rf.predict(X_test))


le = LabelEncoder()
y_train_enc = le.fit_transform(y_train)
y_val_enc   = le.transform(y_val)
y_test_enc  = le.transform(y_test)

y_trainval_enc = np.concatenate([y_train_enc, y_val_enc])

mlp_candidates = []
for h in [(100,), (200,)]:
    for a in [1e-4, 1e-3]:
        mlp_candidates.append((
            {"hidden": h, "alpha": a, "early_stopping": True, "max_iter": 60},
            MLPClassifier(
                hidden_layer_sizes=h,
                alpha=a,
                max_iter=60,
                early_stopping=True,
                n_iter_no_change=5,
                validation_fraction=0.1,
                random_state=42
            )
        ))

best_mlp_params = select_best("Neural Network (MLP)", mlp_candidates, X_train, y_train_enc, X_val, y_val_enc)

final_mlp = MLPClassifier(
    hidden_layer_sizes=best_mlp_params["hidden"],
    alpha=best_mlp_params["alpha"],
    max_iter=60,
    early_stopping=True,
    n_iter_no_change=5,
    validation_fraction=0.1,
    random_state=42
)
final_mlp.fit(X_trainval, y_trainval_enc)

pred_test_mlp_enc = final_mlp.predict(X_test)
pred_test_mlp = le.inverse_transform(pred_test_mlp_enc)
test_results("Neural Network (MLP)", y_test, pred_test_mlp)

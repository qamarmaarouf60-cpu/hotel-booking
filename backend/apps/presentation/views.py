"""Read-only resources for the ML presentation. All require a manager JWT."""
import base64
import json
from pathlib import Path
from functools import lru_cache

import pandas as pd
from django.conf import settings
from django.http import HttpResponse
from rest_framework.decorators import api_view, permission_classes
from rest_framework.response import Response
from apps.bookings.permissions import IsManager

ROOT = Path(settings.BASE_DIR).parent
DATA = ROOT / "data"
PROCESSED = DATA / "processed"
MODELS = ROOT / "models"

# Prefix, code cell, output index, title — from the supplied executed notebooks.
FIGURES = {
    "distribution": ("02_", 57, 0, "Répartition des annulations"),
    "lead-time": ("02_", 47, 0, "Distribution du délai de réservation"),
    "bivariate": ("03_", 34, 0, "Annulation selon le délai de réservation"),
    "correlation": ("03_", 63, 0, "Matrice de corrélation"),
    "cramer": ("04_", 23, 0, "Force des associations avec la cible"),
    "afc": ("04_", 42, 0, "AFC : segments de marché et types de client"),
    "acm": ("04_", 59, 0, "ACM : carte des modalités"),
    "acp": ("04_", 73, 0, "ACP : cercle des corrélations"),
    "roc": ("14_", 12, 0, "Courbes ROC sur le test"),
    "confusion": ("14_", 14, 0, "Matrice de confusion du modèle retenu"),
    "importance": ("15_", 8, 0, "Importance des variables (permutation)"),
}

def records(df):
    return json.loads(df.to_json(orient="records", force_ascii=False))

def cached_csv(path):
    return _csv(str(path), path.stat().st_mtime_ns)

@lru_cache(maxsize=12)
def _csv(path, mtime):
    return pd.read_csv(path)

def test_data():
    x = cached_csv(PROCESSED / "X_test_raw.csv")
    y = cached_csv(PROCESSED / "y_test.csv")["is_canceled"]
    if len(x) != len(y):
        raise ValueError("X_test_raw et y_test ne sont pas alignés.")
    return x, y

def failed(error):
    # Error is useful for local project setup, without exposing absolute paths.
    if isinstance(error, FileNotFoundError):
        return Response({"detail": "Un fichier de données ou de résultats est absent."}, status=503)
    return Response({"detail": "Les fichiers du projet sont incompatibles avec cette vue."}, status=503)

@api_view(["GET"])
@permission_classes([IsManager])
def report(request):
    try:
        raw = cached_csv(DATA / "interim" / "Dataset_complete.csv")
        train = cached_csv(PROCESSED / "y_train.csv")["is_canceled"]
        test, y = test_data()
        comparison = cached_csv(MODELS / "comparison_results.csv")
        parameters = cached_csv(MODELS / "hyperparameters_summary.csv")
        importance = cached_csv(MODELS / "feature_importance.csv")
        best = comparison.sort_values("F1 validation", ascending=False).iloc[0]
        by_hotel = raw.groupby("hotel")["is_canceled"].agg(["size", "sum"]).reset_index()
        by_hotel["rate"] = (100 * by_hotel["sum"] / by_hotel["size"]).round(2)
        features = pd.read_csv(PROCESSED / "X_train.csv", nrows=0)
        return Response({
            "data": {
                "integrated_rows": int(len(raw)),
                "integrated_columns": int(len(raw.columns)),
                "train": int(len(train)), "test": int(len(y)),
                "train_canceled": int(train.sum()), "test_canceled": int(y.sum()),
                "raw_features": int(len(test.columns)), "encoded_features": int(len(features.columns)),
                "historical_canceled": int(raw["is_canceled"].sum()),
                "by_hotel": records(by_hotel),
            },
            "best": records(best.to_frame().T)[0],
            "comparison": records(comparison),
            "parameters": records(parameters),
            "importance": records(importance.sort_values("Importance", ascending=False).head(15)),
            "figures": [{"id": k, "title": v[3]} for k, v in FIGURES.items()],
        })
    except (FileNotFoundError, ValueError, KeyError, OSError) as error:
        return failed(error)

@api_view(["GET"])
@permission_classes([IsManager])
def form(request):
    try:
        train = cached_csv(PROCESSED / "X_train_raw.csv")
        test, _ = test_data()
        if set(train.columns) != set(test.columns):
            raise ValueError("Colonnes différentes.")
        categorical = {
            "hotel", "meal", "country", "market_segment", "distribution_channel",
            "reserved_room_type", "deposit_type", "customer_type", "agent", "company",
            "is_repeated_guest", "arrival_month", "arrival_dayofweek", "arrival_date_week_number",
        }
        choices = {}
        for col in train.columns:
            if col in categorical:
                vals = pd.concat([train[col], test[col]], ignore_index=True).dropna().unique().tolist()
                choices[col] = sorted(vals)
        return Response({"features": list(train.columns), "choices": choices, "test_size": len(test)})
    except (FileNotFoundError, ValueError, KeyError, OSError) as error:
        return failed(error)

@api_view(["GET"])
@permission_classes([IsManager])
def example(request):
    try:
        test, y = test_data()
        target = request.query_params.get("target")
        if target in ("0", "1"):
            matches = y[y == int(target)]
            if matches.empty:
                return Response({"detail": "Classe absente du test."}, status=404)
            index = int(matches.index[0])
        else:
            try:
                index = int(request.query_params.get("index", 0))
            except ValueError:
                return Response({"detail": "Indice invalide."}, status=400)
        if index < 0 or index >= len(test):
            return Response({"detail": "Indice hors limites."}, status=400)
        return Response({"index": index, "actual": int(y.iloc[index]),
                         "input_data": records(test.iloc[[index]])[0]})
    except (FileNotFoundError, ValueError, KeyError, OSError) as error:
        return failed(error)

@api_view(["GET"])
@permission_classes([IsManager])
def figure(request, name):
    spec = FIGURES.get(name)
    if spec is None:
        return Response({"detail": "Figure inconnue."}, status=404)
    prefix, cell, output, _ = spec
    try:
        path = next((ROOT / "notebooks").glob(prefix + "*.ipynb"))
        nb = json.loads(path.read_text(encoding="utf-8"))
        png = nb["cells"][cell]["outputs"][output]["data"]["image/png"]
        if isinstance(png, list):
            png = "".join(png)
        return HttpResponse(base64.b64decode(png), content_type="image/png")
    except (StopIteration, FileNotFoundError, IndexError, KeyError, ValueError, OSError):
        return Response({"detail": "Figure indisponible : vérifiez le notebook exécuté."}, status=404)

# /// script
# requires-python = ">=3.14"
# dependencies = ["httpx", "polars"]
# ///

import io
from pathlib import Path
import tomllib
import zipfile

import httpx
import polars as pl

ROOT = Path(__file__).resolve().parent.parent
SOURCES = Path(__file__).with_name("sources.toml")
OUTPUT = ROOT / "app/src/main/assets/stations.tsv"


def main() -> None:
    cfg = tomllib.loads(SOURCES.read_text(encoding="utf-8"))["stations"]

    archive = httpx.get(cfg["url"], follow_redirects=True, timeout=60).raise_for_status().content
    with zipfile.ZipFile(io.BytesIO(archive)) as zf:
        csv_bytes = zf.read(cfg["csv"])

    df = (
        pl.read_csv(csv_bytes, separator=";", infer_schema_length=0)
        .filter(
            pl.col("Betriebszustand") == "in Betrieb",
            pl.col("Art").str.contains(r"^(Bf|Bft|Hp)\b"),
        )
        .select(
            pl.col("Kürzel").str.strip_chars().str.to_uppercase().alias("ds100"),
            pl.col("Bezeichnung").str.strip_chars().str.replace_all(r"\s+", " ").alias("name"),
        )
        .filter((pl.col("ds100") != "") & (pl.col("name") != ""))
        .sort(["ds100", "name"])
        .unique(subset=["ds100"], keep="first", maintain_order=True)
    )

    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    df.write_csv(OUTPUT, separator="\t", include_header=False)
    print(f"Wrote {len(df)} stations to {OUTPUT.relative_to(ROOT)}")


if __name__ == "__main__":
    main()

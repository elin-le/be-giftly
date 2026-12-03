#!/usr/bin/env python3
"""Upload demo catalog images through the unsigned Cloudinary `giftly` preset."""

import argparse
import concurrent.futures
import re
import time
import urllib.error
import urllib.parse
import urllib.request
import unicodedata
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
SEED_FILE = ROOT / "scripts" / "dev_seed.sql"
MANIFEST_FILE = ROOT / "scripts" / "demo_cloudinary_assets.sql"
IMAGE_QUERY = "?fit=crop&w=1200&q=85&fm=jpg"

FLOWERS = (
    "photo-1490750967868-88aa4486c946",
    "photo-1520763185298-1b434c919102",
    "photo-1561181286-d3fee7d55364",
)
CANDLES = ("photo-1603006905003-be475563bc59", "photo-1608571423902-eed4a5ad8108")
COFFEE = ("photo-1559056199-641a0ac8b55e", "photo-1544787219-7f47ccb76574")
PERSONAL = ("photo-1514228742587-6b1558fcca3d", "photo-1590874103328-eac38a683ce7")
BOXES = ("photo-1512909006721-3d6018887383", "photo-1544816155-12df9643f363")
TEDDY = "photo-1559454403-b8fb88521f11"


def parse_products(seed_sql: str) -> list[tuple[int, str, str]]:
    pattern = re.compile(r"^\s*\((\d+), '([^']+)', '([^']+)',", re.MULTILINE)
    base = seed_sql.split("INSERT INTO _demo_product_seed VALUES", 1)[1].split(
        "ALTER TABLE _demo_product_seed ADD COLUMN", 1
    )[0]
    extra = seed_sql.split("FROM (VALUES", 1)[1].split(") AS extra(", 1)[0]
    products = [(int(seq), slug, category) for seq, slug, category in pattern.findall(base + extra)]
    products = sorted({seq: (seq, slug, category) for seq, slug, category in products}.values())
    if len(products) < 50:
        raise ValueError(f"Expected at least 50 products in {SEED_FILE}, found {len(products)}")
    return products


def photo_for(seq: int, slug: str, category: str) -> str:
    key = slug.lower()
    if any(token in key for token in ("teddy", "bear", "newborn")):
        return TEDDY
    if any(token in key for token in ("rose", "bouquet", "tulip", "daisy", "orchid", "sunflower", "flower", "succulent", "plant-pot", "pressed-flower")):
        return FLOWERS[seq % len(FLOWERS)]
    if any(token in key for token in ("coffee", "arabica", "drip")):
        return COFFEE[seq % len(COFFEE)]
    if any(token in key for token in ("candle", "aroma", "diffuser", "essential-oil", "lavender", "soap")):
        return CANDLES[seq % len(CANDLES)]
    if key.startswith("gift-box") or "gift-set" in key:
        return BOXES[seq % len(BOXES)]
    if key.startswith("card-"):
        return BOXES[1]
    if any(token in key for token in ("tea", "chocolate", "cookie", "macaron", "honey", "granola", "cashew", "mango")):
        return COFFEE[seq % len(COFFEE)]
    if any(token in key for token in ("tote", "wallet", "scarf", "holder", "notebook", "album")):
        return PERSONAL[seq % len(PERSONAL)]
    if category == "Hoa tươi":
        return FLOWERS[seq % len(FLOWERS)]
    if category == "Nến & hương thơm":
        return CANDLES[seq % len(CANDLES)]
    if category == "Bánh kẹo & đồ uống":
        return COFFEE[seq % len(COFFEE)]
    if category == "Thiệp chúc mừng":
        return BOXES[1]
    if category == "Đồ dùng cá nhân":
        return PERSONAL[seq % len(PERSONAL)]
    return BOXES[seq % len(BOXES)]


def category_photo(category: str) -> str:
    if category == "Hoa tươi":
        return FLOWERS[0]
    if category == "Nến & hương thơm":
        return CANDLES[0]
    if category == "Bánh kẹo & đồ uống":
        return COFFEE[0]
    if category == "Thiệp chúc mừng":
        return BOXES[1]
    if category == "Đồ dùng cá nhân":
        return PERSONAL[0]
    if "thú bông" in category.lower():
        return TEDDY
    return BOXES[0]


def slugify(value: str) -> str:
    normalized = unicodedata.normalize("NFKD", value)
    ascii_value = normalized.encode("ascii", "ignore").decode("ascii").lower()
    return re.sub(r"[^a-z0-9]+", "-", ascii_value).strip("-")


def upload(cloud_name: str, preset: str, asset_type: str, asset_key: str,
           public_id: str, source_photo: str) -> tuple[str, str, str, str]:
    endpoint = f"https://api.cloudinary.com/v1_1/{cloud_name}/image/upload"
    source_url = f"https://images.unsplash.com/{source_photo}{IMAGE_QUERY}"
    form = urllib.parse.urlencode({
        "file": source_url,
        "upload_preset": preset,
        "public_id": public_id,
    }).encode()
    request = urllib.request.Request(endpoint, data=form, headers={
        "Content-Type": "application/x-www-form-urlencoded",
        "User-Agent": "Giftly-demo-image-seeder/1.0",
    })

    for attempt in range(4):
        try:
            with urllib.request.urlopen(request, timeout=90) as response:
                import json

                result = json.load(response)
            return asset_type, asset_key, result["public_id"], result["secure_url"]
        except urllib.error.HTTPError as error:
            details = error.read().decode("utf-8", errors="replace")[:500]
            if error.code == 429 or error.code >= 500:
                if attempt < 3:
                    time.sleep(2 ** attempt)
                    continue
            raise RuntimeError(f"Upload failed for {asset_key} (HTTP {error.code}): {details}") from error
        except (urllib.error.URLError, TimeoutError) as error:
            if attempt < 3:
                time.sleep(2 ** attempt)
                continue
            raise RuntimeError(f"Upload failed for {asset_key}: {error}") from error
    raise RuntimeError(f"Upload failed for {asset_key}")


def sql_quote(value: str) -> str:
    return "'" + value.replace("'", "''") + "'"


def existing_assets() -> dict[tuple[str, str], tuple[str, str]]:
    if not MANIFEST_FILE.exists():
        return {}
    pattern = re.compile(
        r"^\('((?:[^']|'')*)', '((?:[^']|'')*)', '((?:[^']|'')*)', '((?:[^']|'')*)'\)(?:,|;)$",
        re.MULTILINE,
    )
    values = {}
    for asset_type, asset_key, public_id, secure_url in pattern.findall(
        MANIFEST_FILE.read_text(encoding="utf-8")
    ):
        values[(asset_type.replace("''", "'"), asset_key.replace("''", "'"))] = (
            public_id.replace("''", "'"), secure_url.replace("''", "'")
        )
    return values


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--cloud-name", required=True, help="Cloudinary cloud name")
    parser.add_argument("--preset", default="giftly", help="Unsigned upload preset (default: giftly)")
    parser.add_argument("--workers", type=int, default=3, help="Concurrent uploads (default: 3)")
    args = parser.parse_args()
    if not 1 <= args.workers <= 6:
        parser.error("--workers must be between 1 and 6")

    products = parse_products(SEED_FILE.read_text(encoding="utf-8"))
    categories = sorted({category for _, _, category in products})
    jobs = []
    for seq, slug, category in products:
        jobs.append(("PRODUCT", slug, f"giftly-demo/products/{slug}", photo_for(seq, slug, category)))
    for category in categories:
        jobs.append(("CATEGORY", category, f"giftly-demo/categories/{slugify(category)}", category_photo(category)))

    existing = existing_assets()
    uploaded = [
        (asset_type, asset_key, existing[(asset_type, asset_key)][0], existing[(asset_type, asset_key)][1])
        for asset_type, asset_key, _, _ in jobs
        if (asset_type, asset_key) in existing
    ]
    missing_jobs = [
        job for job in jobs if (job[0], job[1]) not in existing
    ]
    errors = []
    with concurrent.futures.ThreadPoolExecutor(max_workers=args.workers) as executor:
        futures = [executor.submit(upload, args.cloud_name, args.preset, *job) for job in missing_jobs]
        for future in concurrent.futures.as_completed(futures):
            try:
                uploaded.append(future.result())
            except Exception as error:
                errors.append(str(error))

    if not uploaded:
        raise RuntimeError("No Cloudinary images were uploaded. " + "; ".join(errors[:3]))

    uploaded.sort(key=lambda asset: (asset[0], asset[1]))
    lines = [
        "CREATE TEMP TABLE _demo_cloudinary_asset (",
        "    asset_type TEXT NOT NULL,",
        "    asset_key TEXT NOT NULL,",
        "    public_id TEXT NOT NULL,",
        "    secure_url TEXT NOT NULL,",
        "    PRIMARY KEY (asset_type, asset_key)",
        ") ON COMMIT DROP;",
        "",
        "INSERT INTO _demo_cloudinary_asset (asset_type, asset_key, public_id, secure_url) VALUES",
    ]
    values = [
        "(" + ", ".join(sql_quote(value) for value in (asset_type, asset_key, public_id, secure_url)) + ")"
        for asset_type, asset_key, public_id, secure_url in uploaded
    ]
    lines.append(",\n".join(values) + ";")
    MANIFEST_FILE.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"Prepared {sum(asset[0] == 'PRODUCT' for asset in uploaded)} product images and "
          f"{sum(asset[0] == 'CATEGORY' for asset in uploaded)} category images "
          f"({len(existing)} reused from the existing manifest).")
    print(f"Cloudinary manifest: {MANIFEST_FILE.relative_to(ROOT)}")
    if errors:
        raise RuntimeError(f"{len(errors)} uploads failed; successful assets are cached in the manifest. "
                           + "; ".join(errors[:3]))


if __name__ == "__main__":
    main()
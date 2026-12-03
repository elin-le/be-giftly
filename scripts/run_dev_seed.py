#!/usr/bin/env python3
"""Run the local Giftly demo seed through the configured PostgreSQL container."""

import argparse
import os
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
SEED_FILE = ROOT / "scripts" / "dev_seed.sql"
ASSET_FILE = ROOT / "scripts" / "demo_cloudinary_assets.sql"
ASSET_INCLUDE = r"\i scripts/demo_cloudinary_assets.sql"


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--reset", action="store_true", help="Delete existing application data before seeding; ADMIN users and administrative locations are kept")
    parser.add_argument("--container", default=os.getenv("GIFTLY_DB_CONTAINER", "postgres-giftly"))
    parser.add_argument("--db-user", default=os.getenv("GIFTLY_DB_USER", "ledan"))
    parser.add_argument("--database", default=os.getenv("GIFTLY_DB_NAME", "giftly"))
    args = parser.parse_args()

    if not ASSET_FILE.exists():
        parser.error("Cloudinary manifest is missing; run scripts/upload_demo_images.py first")

    seed = SEED_FILE.read_text(encoding="utf-8")
    if seed.count(ASSET_INCLUDE) != 1:
        raise SystemExit("Expected exactly one Cloudinary manifest include in scripts/dev_seed.sql")
    seed = seed.replace(ASSET_INCLUDE, ASSET_FILE.read_text(encoding="utf-8"))

    command = [
        "docker", "exec", "-i", args.container, "psql",
        "-U", args.db_user,
        "-d", args.database,
        "-v", "ON_ERROR_STOP=1",
        "-v", f"reset_demo={'true' if args.reset else 'false'}",
    ]
    if args.reset:
        print("Resetting application data; ADMIN accounts and administrative locations will be preserved.")
    result = subprocess.run(command, input=seed, text=True, check=False)
    if result.returncode:
        raise SystemExit(result.returncode)


if __name__ == "__main__":
    main()
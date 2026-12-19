"""Adds an alert to feed/alerts.json from environment variables (used by the Publish campus alert workflow).

Keeps the 50 most recent alerts so the file the phones download stays small.
"""
import json
import os
import time
from pathlib import Path

FEED = Path(__file__).resolve().parent.parent / "feed" / "alerts.json"


def main() -> None:
    feed = json.loads(FEED.read_text()) if FEED.exists() else {"alerts": []}
    now = int(time.time() * 1000)
    try:
        hours = max(0, int(float(os.environ.get("HOURS") or "0")))
    except ValueError:  # anything that isn't a number means "until removed"
        hours = 0
    alert = {
        "id": f"{now}-{os.environ.get('RUN', 'local')}",
        "title": os.environ["TITLE"].strip()[:80],
        "message": os.environ["MESSAGE"].strip()[:500],
        "category": os.environ.get("CATEGORY", "GENERAL"),
        "severity": os.environ.get("SEVERITY", "WARNING"),
        "campus": os.environ.get("CAMPUS") or None,
        "issuedAt": now,
        "expiresAt": now + hours * 3_600_000 if hours > 0 else None,
    }
    feed["alerts"] = ([alert] + feed.get("alerts", []))[:50]
    FEED.write_text(json.dumps(feed, indent=2) + "\n")
    print(f"Published: {alert['severity']} {alert['title']}")


if __name__ == "__main__":
    main()

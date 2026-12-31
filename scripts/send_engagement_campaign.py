#!/usr/bin/env python3
"""Send an FCM data-only engagement campaign message for BlurNotch.

Credentials MUST live outside every repository and be passed via environment:
  GOOGLE_APPLICATION_CREDENTIALS=/path/outside/repo/blurnotch-fcm.json
  FCM_PROJECT_ID=your-blurnotch-firebase-project-id

Defaults to topic `nx_test`. Never commit keys or run against live topics
without explicit owner approval.
"""
import argparse
import json
import os
import sys
import urllib.request

ALLOWED_TYPES = {"tip", "news", "offer", "reward"}
ALLOWED_DESTS = {
    "home",
    "premium",
    "quick_control",
    "call_settings",
    "sound_settings",
    "music_settings",
    "notification_settings",
    "style_studio",
    "feedback",
}


def build_payload(args: argparse.Namespace) -> dict:
    if args.type not in ALLOWED_TYPES:
        raise SystemExit(f"Invalid type {args.type!r}; expected one of {sorted(ALLOWED_TYPES)}")
    if args.dest not in ALLOWED_DESTS:
        raise SystemExit(f"Invalid dest {args.dest!r}; expected one of {sorted(ALLOWED_DESTS)}")
    data = {
        "nx_id": args.id.strip()[:40],
        "type": args.type,
        "title": args.title.strip()[:40],
        "body": args.body.strip()[:90],
        "button": args.button.strip()[:18],
        "dest": args.dest,
    }
    if not data["nx_id"] or not data["title"] or not data["body"]:
        raise SystemExit("nx_id, title, and body must be non-empty")
    return {"message": {"topic": args.topic, "data": data}}


def fetch_access_token(cred_path: str) -> str:
    try:
        from google.auth.transport.requests import Request
        from google.oauth2 import service_account
    except ImportError as exc:
        raise SystemExit("Install google-auth to send live messages (or pass --dry-run)") from exc
    creds = service_account.Credentials.from_service_account_file(
        cred_path, scopes=["https://www.googleapis.com/auth/firebase.messaging"]
    )
    creds.refresh(Request())
    return creds.token


def main() -> int:
    parser = argparse.ArgumentParser(description="Send BlurNotch FCM data message")
    parser.add_argument("--topic", default="nx_test", help="Target FCM topic (default: nx_test)")
    parser.add_argument("--id", required=True, help="Unique campaign nx_id (<= 40 chars)")
    parser.add_argument("--type", default="tip", help="tip|news|offer|reward")
    parser.add_argument("--title", required=True, help="Title (<= 40 chars)")
    parser.add_argument("--body", required=True, help="Body (<= 90 chars)")
    parser.add_argument("--button", default="Open", help="Button label (<= 18 chars)")
    parser.add_argument("--dest", default="home", help="Allowed in-app destination")
    parser.add_argument("--dry-run", action="store_true", help="Print payload without sending")
    args = parser.parse_args()

    payload = build_payload(args)
    if args.dry_run:
        print(json.dumps(payload, indent=2))
        return 0

    if args.topic != "nx_test" and os.environ.get("BLURNOTCH_OWNER_APPROVED") != "1":
        raise SystemExit("Refusing live topic send without BLURNOTCH_OWNER_APPROVED=1")

    cred_path = os.environ.get("GOOGLE_APPLICATION_CREDENTIALS", "")
    project_id = os.environ.get("FCM_PROJECT_ID", "")
    if not cred_path or not os.path.isfile(cred_path):
        raise SystemExit("Set GOOGLE_APPLICATION_CREDENTIALS to a service-account JSON outside the repo")
    if not project_id:
        raise SystemExit("Set FCM_PROJECT_ID to BlurNotch's Firebase project ID")

    token = fetch_access_token(cred_path)
    url = f"https://fcm.googleapis.com/v1/projects/{project_id}/messages:send"
    req = urllib.request.Request(
        url,
        data=json.dumps(payload).encode("utf-8"),
        headers={"Authorization": f"Bearer {token}", "Content-Type": "application/json"},
        method="POST",
    )
    with urllib.request.urlopen(req, timeout=15) as resp:
        print(resp.read().decode("utf-8"))
    return 0


if __name__ == "__main__":
    sys.exit(main())

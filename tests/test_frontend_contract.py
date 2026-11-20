import json
import re
from pathlib import Path

ROOT = Path(__file__).parents[1]
FRONT = ROOT / "frontend"

REQUIRED = [
    "index.html", "app.js", "i18n.js", "db.js", "styles.css", "firebase-config.js",
    "privacy.html", "terms.html", "manifest.webmanifest", "icon.svg", "sw.js",
]


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def test_required_files_exist() -> None:
    for name in REQUIRED:
        assert (FRONT / name).is_file(), name
    assert (ROOT / "firebase.json").is_file()
    assert (ROOT / ".firebaserc").is_file()


def test_no_hardcoded_secrets() -> None:
    patterns = [r"AIza[0-9A-Za-z_\-]{30,}", r"GEMINI_API_KEY\s*[:=]", r"-----BEGIN [A-Z ]*PRIVATE KEY-----"]
    for path in FRONT.rglob("*"):
        if path.suffix not in {".js", ".html", ".json", ".webmanifest", ".css", ".svg"}:
            continue
        text = read(path)
        for pattern in patterns:
            assert not re.search(pattern, text), f"{path.name} matches {pattern}"


def test_config_is_placeholder() -> None:
    cfg = read(FRONT / "firebase-config.js")
    assert "YOUR_" in cfg and "isConfigured" in cfg
    assert "gemini_model" in cfg and "max_recording_minutes" in cfg


def test_app_follows_ai_contract() -> None:
    src = read(FRONT / "app.js")
    contract = read(ROOT / "docs" / "ai-contract.md")
    assert "innerHTML" not in src
    assert "GoogleAIBackend" in src and "ReCaptchaEnterpriseProvider" in src
    assert "application/json" in src
    for key in ("title", "transcript", "summary", "keyPoints"):
        assert key in src and key in contract
    assert "Responda somente no JSON do schema." in src


def test_html_pages_have_basics() -> None:
    index = read(FRONT / "index.html")
    assert 'href="privacy.html"' in index and 'href="terms.html"' in index
    assert 'aria-live="polite"' in index and 'type="module"' in index
    for name in ("privacy.html", "terms.html"):
        html = read(FRONT / name)
        assert "Gustavo Fraga Apellaniz" in html and "CONTACT_EMAIL" in html


def test_hosting_config() -> None:
    cfg = json.loads(read(ROOT / "firebase.json"))
    assert cfg["hosting"]["public"] == "frontend"
    headers = {h["key"]: h["value"] for r in cfg["hosting"]["headers"] for h in r["headers"]}
    assert "microphone=(self)" in headers["Permissions-Policy"]
    assert headers["X-Content-Type-Options"] == "nosniff"
    assert "www.gstatic.com" in headers["Content-Security-Policy"]
    assert json.loads(read(ROOT / ".firebaserc"))["projects"]["default"]
    assert json.loads(read(FRONT / "manifest.webmanifest"))["icons"]

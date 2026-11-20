import re
from pathlib import Path


ROOT = Path(__file__).parents[1]
APP = ROOT / "app"


def test_android_targets_current_play_sdk() -> None:
    build = (APP / "build.gradle.kts").read_text(encoding="utf-8")
    catalog = (ROOT / "gradle/libs.versions.toml").read_text(encoding="utf-8")
    match = re.search(r"targetSdk\D*(\d+)", build + catalog)
    assert match and int(match.group(1)) >= 36


def test_no_api_key_in_android_sources() -> None:
    for path in (APP / "src").rglob("*"):
        if path.is_file() and path.suffix in {".kt", ".xml", ".kts", ".json"}:
            text = path.read_text(encoding="utf-8", errors="ignore")
            assert "GEMINI_API_KEY" not in text, path
            assert not re.search(r"AIza[0-9A-Za-z_-]{30,}", text), path


def test_disclosure_mentions_google_data_use() -> None:
    pt = (APP / "src/main/res/values-pt-rBR/strings.xml").read_text(encoding="utf-8")
    en = (APP / "src/main/res/values/strings.xml").read_text(encoding="utf-8")
    assert "melhorar seus produtos" in pt
    assert "improve its products" in en

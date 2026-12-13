"""Check native display resources without a platform SDK."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parents[1]


def catalog(entries):
    result = {}
    for key, value in entries:
        assert key not in result, f"Duplicate localization key: {key}"
        assert value and value.strip(), f"Empty translation: {key}"
        result[key] = value
    return result


def android(locale):
    directory = ROOT / "Android/res" / ("values" + locale)
    return catalog((entry.attrib["name"], entry.text)
                   for path in directory.glob("*.xml")
                   for entry in ET.parse(path).findall("string"))


def mac(locale):
    path = ROOT / f"Configurations/macOS/{locale}.lproj/Studio.strings"
    return catalog(re.findall(r'^"(.+?)" = "(.+)";$', path.read_text(), re.M))


def check_android():
    default = android("")
    for locale in ("-ja", "-sv", "-zh-rCN"):
        labels = android(locale)
        assert labels.keys() == default.keys(), (locale, labels.keys() ^ default.keys())
        for key, value in labels.items():
            pattern = r"%[0-9$]*[sdX]"
            assert sorted(re.findall(pattern, value)) == sorted(re.findall(pattern, default[key])), (locale, key)
    source = ROOT / "Android/src/com/elt/pprstudio/adc"
    for path in source.glob("*.java"):
        calls = set(re.findall(r'\bstring\("([a-z0-9_]+)"', path.read_text()))
        if path.name == "P2Session.java":
            calls.update("ble_" + key for key in re.findall(r'\btext\("([a-z_]+)"', path.read_text()))
        assert calls <= default.keys(), (path, calls - default.keys())


def check_mac():
    # Original English labels use English keys. New Chinese labels use Chinese keys.
    expected = mac("en").keys() | mac("zh-CN").keys()
    for locale in ("ja", "sv"):
        assert mac(locale).keys() == expected, (locale, mac(locale).keys() ^ expected)
    for path in (ROOT / "Sources/PaperangLab").glob("*.swift"):
        calls = set(re.findall(r'\b(?:ui|language.label|displayLanguage.label)\("([^"\\]+)"', path.read_text()))
        assert calls <= expected, (path, calls - expected)


def check_windows():
    directory = ROOT / "Windows/src/Paperang.WinClient"
    keys = set(re.findall(r'\["([^"]+)"\] = \(', (directory / "StudioLanguage.cs").read_text()))
    for path in directory.glob("*.cs"):
        calls = set(re.findall(r'StudioLanguage.Text\("([^"]+)"', path.read_text()))
        assert calls <= keys, (path, calls - keys)


if __name__ == "__main__":
    check_android()
    check_mac()
    check_windows()
    print("PASS native localization resources and explicit lookups")

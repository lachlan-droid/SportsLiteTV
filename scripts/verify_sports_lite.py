"""Check the merged manifest and packaged native libraries after the Sports Lite build."""
from pathlib import Path
import sys
from xml.etree import ElementTree
from zipfile import ZipFile

BUILD = Path(__file__).resolve().parents[1] / "app/build"
ANDROID = "{http://schemas.android.com/apk/res/android}"
FORBIDDEN = ("vpnservice", "wireguard", "recordingalarm", "recordingservice",
             "voddownloadservice", "exact_alarm", "request_install_packages",
             "manage_external_storage", "openvpn", "multiview")


def verify_manifest(path):
    root = ElementTree.parse(path).getroot()
    if root.get("package") != "tv.sportslite.player.debug":
        raise ValueError(f"Unexpected package in {path}")
    for element in root.iter():
        name = element.get(ANDROID + "name", "").lower()
        if any(fragment in name for fragment in FORBIDDEN):
            raise ValueError(f"Unexpected component or permission {name}")
    print(f"Checked {path.name} for {path.parent.name}")


def verify_apk(path):
    with ZipFile(path) as apk:
        entries = apk.namelist()
        libs = [name for name in entries if name.startswith("lib/")]
        if not libs or "classes.dex" not in entries:
            raise ValueError(f"Incomplete APK {path}")
        for name in libs:
            if any(part in name.lower() for part in
                   ("openvpn", "wireguard", "libwg-go", "nuvio_usenet", "libdvr", "libmpv.",
                    "libonnxruntime", "libsherpa", "libmediainfo")):
                raise ValueError(f"Unexpected library {name}")
    print(f"{path.name}  {path.stat().st_size / (1024 ** 2):.1f} MiB")


if __name__ == "__main__":
    manifests = list(BUILD.glob("intermediates/merged_manifests/playstoreDebug/*/*/AndroidManifest.xml"))
    if not manifests:
        sys.exit("No merged debug manifest")
    for manifest in manifests:
        verify_manifest(manifest)
    if "--manifest-only" not in sys.argv:
        packages = list(BUILD.glob("outputs/apk/playstore/debug/*.apk"))
        if not packages:
            sys.exit("No debug APK")
        for package in packages:
            verify_apk(package)

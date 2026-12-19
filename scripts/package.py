"""Build a native installer after mvn clean package. Use --test to launch its application image."""
import argparse
from pathlib import Path
import platform
import plistlib
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--test", action="store_true", help="Open and verify the packaged JavaFX window")
args = parser.parse_args()
root = Path(__file__).resolve().parents[1]
version = ET.parse(root / "pom.xml").findtext("{*}version")
target = root / "app" / "target"
jar = target / "quartet-studio.jar"
if not jar.is_file():
    raise SystemExit("Run mvn clean package first")
kind, options, launcher = {
    "linux": ("deb", ["--linux-package-name", "quartet-studio", "--linux-shortcut",
                      "--linux-package-deps", "libgtk-3-0 | libgtk-3-0t64"], "bin/Quartet Studio"),
    "darwin": ("dmg", ["--mac-package-identifier", "vgh.quartet.studio"], "Contents/MacOS/Quartet Studio"),
    "win32": ("msi", ["--win-menu", "--win-shortcut", "--win-per-user-install"], "Quartet Studio.exe"),
}[sys.platform]
icon = root / "branding" / ("quartet.icns" if sys.platform == "darwin" else "quartet.ico")
if sys.platform == "linux":
    icon = root / "app/src/main/resources/vgh/quartet/studio/quartet.png"
# jpackage requires a positive first component for CFBundleVersion.
# Keep the public version in CFBundleShortVersionString, including 0.x releases.
major, minor, patch = version.split(".")
build = f"{int(major) + 1}.{minor}.{patch}" if sys.platform == "darwin" else version
common = ["jpackage", "--name", "Quartet Studio", "--app-version", build, "--vendor", "Quartet Studio"]
with tempfile.TemporaryDirectory() as folder:
    tmp = Path(folder)
    (tmp / "input").mkdir()
    shutil.copy2(jar, tmp / "input")
    app_options = ["--input", tmp / "input", "--main-jar", jar.name,
                   "--main-class", "vgh.quartet.studio.MainLauncher",
                   "--java-options", "--enable-native-access=ALL-UNNAMED", "--icon", icon]
    if kind == "deb":
        # jpackage loses the desktop shortcut icon when given a prebuilt Linux image.
        source = app_options
    else:
        subprocess.run([*common, "--type", "app-image", "--dest", tmp / "image",
                        *app_options, *(options if kind == "dmg" else [])], check=True)
        image = tmp / "image" / ("Quartet Studio.app" if kind == "dmg" else "Quartet Studio")
        if kind == "dmg":
            plist = image / "Contents" / "Info.plist"
            info = plistlib.loads(plist.read_bytes())
            info["CFBundleShortVersionString"] = version
            plist.write_bytes(plistlib.dumps(info))
            # Refresh the local ad-hoc signature after updating the bundle metadata.
            subprocess.run(["codesign", "--force", "--sign", "-", image], check=True)
            subprocess.run(["codesign", "--verify", image], check=True)
        source = ["--app-image", image]
    subprocess.run([*common, "--type", kind, *source, "--dest", tmp / "output", *options], check=True)
    installer, = (tmp / "output").glob(f"*.{kind}")
    if args.test:
        if kind == "deb":
            unpacked = tmp / "unpacked"
            subprocess.run(["dpkg-deb", "-x", installer, unpacked], check=True)
            image = unpacked / "opt" / "quartet-studio"
            entry, = (image / "lib").glob("*.desktop")
            icon_path, = [line.removeprefix("Icon=") for line in entry.read_text().splitlines()
                          if line.startswith("Icon=")]
            if (unpacked / icon_path.lstrip("/")).read_bytes() != icon.read_bytes():
                raise SystemExit("Installer does not use the Quartet Studio desktop icon")
        subprocess.run([image / launcher, "--smoke-test"], cwd=tmp, check=True, timeout=60)
        print("Packaged application started successfully", flush=True)
    dest = target / "installers"
    dest.mkdir(exist_ok=True)
    arch = platform.machine().lower().replace("amd64", "x86_64").replace("aarch64", "arm64")
    os_name = "macos" if kind == "dmg" else "windows"
    name = installer.name if kind == "deb" else f"quartet-studio-{version}-{os_name}-{arch}.{kind}"
    shutil.copy2(installer, dest / name)
    print(f"Built {name}")

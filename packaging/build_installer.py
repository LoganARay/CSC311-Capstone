"""Link the Maven-built modules and package them on the current host."""

import argparse
import os
import platform
import re
import shutil
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory
from zipfile import ZipFile


ROOT = Path(__file__).resolve().parent.parent
MODULE = "edu.farmingdale.csc311capstone"
APP = "Arcade Frenzy"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--version", default="1.0.0")
    args = parser.parse_args()
    if not re.fullmatch(r"[1-9][0-9]*\.[0-9]+\.[0-9]+", args.version):
        parser.error("use a numeric major.minor.patch version with major >= 1")

    host = platform.system()
    machine = platform.machine().lower()
    if host == "Darwin" and machine in {"arm64", "x86_64"}:
        arch = "arm64" if machine == "arm64" else "x64"
        package_type, icon = "dmg", "arcade.icns"
        filename = f"CSC311-Arcade-macOS-{arch}.dmg"
        options = ["--mac-package-identifier", MODULE]
    elif host == "Windows" and machine in {"amd64", "x86_64"}:
        package_type, icon = "exe", "arcade.ico"
        filename = "CSC311-Arcade-Windows-x64.exe"
        options = ["--win-menu", "--win-menu-group", APP, "--win-shortcut",
                   "--win-dir-chooser", "--win-per-user-install",
                   "--win-upgrade-uuid", "ccb695bb-b2ed-4b68-adf3-941ce3fa4726"]
    else:
        parser.error(f"unsupported installer host: {host} {machine}")

    suffix = ".exe" if host == "Windows" else ""
    target = ROOT / "target"
    application = list(target.glob("CSC311-Capstone-*.jar"))
    dependencies = []
    for jar in sorted((target / "dependency").glob("*.jar")):
        if jar.name.startswith("javafx-"):
            # OpenJFX supplies a placeholder JAR alongside the native classifier.
            with ZipFile(jar) as archive:
                if "module-info.class" not in archive.namelist():
                    continue
        dependencies.append(jar)
    if len(application) != 1 or not dependencies:
        parser.error("run Maven package and copy-dependencies with includeScope=runtime first")

    destination = target / "installers"
    destination.mkdir(exist_ok=True)
    jdk = Path(os.environ["JAVA_HOME"])
    module_path = os.pathsep.join(str(path) for path in [jdk / "jmods", *dependencies])
    with TemporaryDirectory(dir=destination) as temp:
        runtime = Path(temp) / "runtime"
        inputs = Path(temp) / "input"
        (inputs / "mods").mkdir(parents=True)
        app_modules = Path(temp) / "modules"
        app_modules.mkdir()
        shutil.copy2(application[0], app_modules)
        subprocess.run([
            jdk / "bin" / ("jlink" + suffix), "--module-path", module_path,
            "--add-modules", "javafx.controls,javafx.fxml,javafx.media,com.fasterxml.jackson.databind,"
            "java.net.http,java.desktop,java.prefs,java.management,jdk.httpserver,jdk.crypto.ec",
            "--output", runtime,
            "--strip-debug", "--no-header-files", "--no-man-pages", "--compress", "zip-6",
        ], cwd=ROOT, check=True)
        subprocess.run([
            jdk / "bin" / ("jpackage" + suffix), "--type", package_type, "--dest", temp, "--name", APP,
            "--app-version", args.version, "--vendor", "CSC311 Arcade Capstone",
            "--description", "Arcade Frenzy desktop collection",
            "--icon", ROOT / "packaging" / icon, "--runtime-image", runtime,
            # Keep assets in the application JAR so JavaFX Media gets jar: rather than jrt: URLs.
            "--input", inputs, "--module-path", app_modules,
            "--module", f"{MODULE}/{MODULE}.HelloApplication",
            "--java-options", "--enable-native-access=javafx.graphics,javafx.media",
            *options,
        ], cwd=ROOT, check=True)
        packages = list(Path(temp).glob(f"*.{package_type}"))
        if len(packages) != 1 or not packages[0].stat().st_size:
            raise RuntimeError(f"Expected one nonempty .{package_type} installer")
        packages[0].replace(destination / filename)
    print(destination / filename)


if __name__ == "__main__":
    main()

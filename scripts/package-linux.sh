#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

mvn --batch-mode clean package dependency:copy-dependencies -DincludeScope=runtime -DoutputDirectory=target/lib
rm -rf target/jpackage target/package-input
mkdir -p target/package-input
cp target/mclauncher-java-0.1.0.jar target/package-input/
cp target/lib/*.jar target/package-input/

jpackage \
  --type app-image \
  --name MCLauncherJava \
  --app-version 0.1.0 \
  --input target/package-input \
  --main-jar "$(basename target/mclauncher-java-0.1.0.jar)" \
  --main-class it.mclauncher.Main \
  --dest target/jpackage \
  --java-options "-Dfile.encoding=UTF-8" \
  --java-options '--module-path $APPDIR --add-modules javafx.controls,javafx.fxml'

echo "Creato: target/jpackage/MCLauncherJava"

#!/usr/bin/env bash
# Builds the deployable package and writes target/deploy/app.yaml.
#
# The connection settings are read from the App Engine version that is
# currently serving traffic, so the new release points at the same VM, the same
# VPC connector and the same credentials -- only the database name changes to
# the Phase 4 schema. Nothing secret is stored in this file; the app.yaml it
# produces is listed in .gitignore because that one does carry the password.
#
# Usage:  ./deploy-prepare.sh [project-id]
set -euo pipefail

project="${1:-db-group1-skytakeout}"
root="$(cd "$(dirname "$0")" && pwd)"
cd "$root"

echo "==> project: $project"

echo "==> building the frontends into the jar"
./build-frontends.sh > /dev/null
mvn -q package -DskipTests

jar="$(ls target/*.jar | head -1)"
echo "==> packaged $(basename "$jar")"

rm -rf target/deploy
mkdir -p target/deploy
cp "$jar" target/deploy/

echo "==> reading the settings of the version currently serving traffic"
serving="$(gcloud app versions list --project="$project" \
  --filter='traffic_split>0' --format='value(version.id)' | head -1)"
if [ -z "$serving" ]; then
  echo "No version is serving traffic; fill target/deploy/app.yaml from app.yaml.example by hand." >&2
  exit 1
fi
echo "    copying from version $serving"

gcloud app versions describe "$serving" --service=default --project="$project" \
  --format=json > target/deploy/.source-version.json

python3 - "$project" <<'PY'
import json
import pathlib
import sys

source = json.loads(pathlib.Path("target/deploy/.source-version.json").read_text())

env = dict(source.get("envVariables", {}))
if "DB_URL" not in env:
    sys.exit("The serving version has no DB_URL; fill app.yaml in by hand.")

# Point the new release at the Phase 4 database.
env["DB_URL"] = env["DB_URL"].replace("/sky_take_out?", "/sky_takeout_p4?")

lines = [
    "runtime: java17",
    "instance_class: F2",
    "",
    "automatic_scaling:",
    "  max_instances: 2",
    "",
    "vpc_access_connector:",
    "  name: " + source["vpcAccessConnector"]["name"],
    "",
    "env_variables:",
]
for key, value in env.items():
    lines.append('  %s: "%s"' % (key, value))

pathlib.Path("target/deploy/app.yaml").write_text("\n".join(lines) + "\n")

shown = env["DB_URL"].split("?")[0]
print("    database  -> " + shown)
print("    user      -> " + env.get("DB_USERNAME", "?"))
print("    connector -> " + source["vpcAccessConnector"]["name"].rsplit("/", 1)[-1])
PY

rm -f target/deploy/.source-version.json

echo
echo "Ready. target/deploy now holds:"
ls -1 target/deploy
echo
echo "Next:"
echo "  gcloud app deploy target/deploy/app.yaml --project=$project --no-promote"

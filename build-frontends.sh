#!/usr/bin/env bash
# Builds both Vue applications and places them where Spring Boot serves them,
# so the customer site, the admin dashboard and the REST API all share one
# origin. The customer site lands at /, the admin dashboard at /admin/.
#
# Run this before `mvn package` whenever the frontends change.
set -euo pipefail

root="$(cd "$(dirname "$0")" && pwd)"
static="$root/src/main/resources/static"

echo "==> building the customer site"
cd "$root/user-frontend"
npm install --silent
npm run build

echo "==> building the admin dashboard"
cd "$root/frontend"
npm install --silent
npm run build

echo "==> copying both into src/main/resources/static"
rm -rf "$static"
mkdir -p "$static"
cp -R "$root/user-frontend/dist/." "$static/"
mkdir -p "$static/admin"
cp -R "$root/frontend/dist/." "$static/admin/"

echo "done:"
echo "  customer site   /"
echo "  admin dashboard /admin/"

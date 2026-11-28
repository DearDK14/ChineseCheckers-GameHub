#!/usr/bin/env bash
# Builds the project and packages runnable jars into dist/.
# Usage: ./build.sh
set -euo pipefail

cd "$(dirname "$0")"

echo "Cleaning previous build..."
rm -rf out dist
mkdir -p out dist

echo "Compiling..."
find server network model client tests -name "*.java" > out/sources.txt
javac -d out @out/sources.txt

echo "Running tests..."
java -cp out tests.AllTests

echo "Packaging server.jar..."
cat > out/server-manifest.txt <<EOF
Main-Class: server.GameServer
EOF
jar cfm dist/gamehub-server.jar out/server-manifest.txt -C out server -C out network -C out model -C . web

echo "Packaging client.jar..."
cat > out/client-manifest.txt <<EOF
Main-Class: client.ChineseCheckersClient
EOF
jar cfm dist/gamehub-client.jar out/client-manifest.txt -C out client -C out network -C out model

echo ""
echo "Build complete:"
echo "  dist/gamehub-server.jar  (run: java -jar dist/gamehub-server.jar)"
echo "  dist/gamehub-client.jar  (run: java -jar dist/gamehub-client.jar)"

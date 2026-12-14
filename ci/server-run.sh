#!/usr/bin/env bash
# One measured JMeter run against a FRESH server, all inside the runner.
#
#     bash ci/server-run.sh VERSION NAME USERS SECONDS
#     bash ci/server-run.sh v1 v1_50a 50 150
#
# 1. starts server/todo-server-VERSION.jar on 127.0.0.1:8080 (a fresh database every start)
# 2. waits until it answers on /api/health (and refuses to start if
#    something already answers on port 8080: that would not be a fresh server)
# 3. runs the kit's plan, server/a8.jmx, from the server folder (it needs users.csv next to it)
#    and writes server/NAME.jtl and the dashboard server/dashboards/NAME/
# 4. stops the server, even when JMeter fails
#
# THE RULE: a8.jmx sends every request to 127.0.0.1:8080, the server this script
# started inside the runner. Never change that address to another site.
set -euo pipefail

if [ $# -ne 4 ]; then
  echo "usage: bash ci/server-run.sh VERSION NAME USERS SECONDS   (example: v1 v1_50a 50 150)"
  exit 2
fi
version=$1 name=$2 users=$3 seconds=$4
jmeter="${JMETER_HOME:-$HOME/apache-jmeter-5.6.3}/bin/jmeter"

cd "$(dirname "$0")/../server"
echo "== $name: server $version, $users users, $seconds s"

if curl -s -o /dev/null http://127.0.0.1:8080/; then
  echo "::error::Something already answers on 127.0.0.1:8080. Stop it before a measured run."
  exit 1
fi

java -jar "todo-server-$version.jar" > "$name.server.log" 2>&1 &
server=$!
trap 'kill "$server" 2>/dev/null || true; wait "$server" 2>/dev/null || true' EXIT

for _ in $(seq 30); do
  if curl -sf -o /dev/null http://127.0.0.1:8080/api/health; then break; fi
  if ! kill -0 "$server" 2>/dev/null; then break; fi    # the server has stopped by itself
  sleep 1
done
if ! kill -0 "$server" 2>/dev/null || ! curl -sf http://127.0.0.1:8080/api/health; then
  echo "::error::The $version server is not answering on 127.0.0.1:8080. Its own words:"
  cat "$name.server.log"
  exit 1
fi
echo

rm -rf "dashboards/$name" "$name.jtl"
mkdir -p dashboards
"$jmeter" -n -t a8.jmx -Jusers="$users" -Jduration="$seconds" \
  -l "$name.jtl" -e -o "dashboards/$name"

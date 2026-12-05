#!/usr/bin/env bash
# End-to-end test: starts one server node on 127.0.0.1, runs the five queries for both cities through the client
# scripts and compares every queryN.csv with the result e2e/expected.py computes straight from the CSVs.
# The server and client are unpacked and run as the README says, inside server/target and client/target.
#
# Run `mvn package` first. Usage: e2e/run.sh [work_dir]   (needs bash, java 8 and python3)
set -euo pipefail

ROOT=$(cd "$(dirname "$0")/.." && pwd)
DATA="$ROOT/client/src/main/resources"
IN_PATH=../../src/main/resources  # DATA, relative to the unpacked client
WORK=${1:-$(mktemp -d)}
PYTHON=${PYTHON:-python3}
ADDRESS=127.0.0.1:5701

# The tree list holds ~370k trees: give the node and the client room
export JAVA_TOOL_OPTIONS=${JAVA_TOOL_OPTIONS:--Xmx2g}
# Query 4 is also run with a non-ASCII species name, which the JVM decodes with the locale's charset
export LC_ALL=C.UTF-8

mkdir -p "$WORK"
WORK=$(cd "$WORK" && pwd)
tar -xzf "$ROOT/server/target/tp2hazelcast-server-1.0-SNAPSHOT-bin.tar.gz" -C "$ROOT/server/target"
tar -xzf "$ROOT/client/target/tp2hazelcast-client-1.0-SNAPSHOT-bin.tar.gz" -C "$ROOT/client/target"
SERVER_DIR="$ROOT/server/target/tp2hazelcast-server-1.0-SNAPSHOT"
CLIENT_DIR="$ROOT/client/target/tp2hazelcast-client-1.0-SNAPSHOT"

# The CSVs are read from -DinPath, not bundled in the client jar
CLIENT_JAR="$CLIENT_DIR/lib/jars/tp2hazelcast-client-1.0-SNAPSHOT.jar"
jar tf "$CLIENT_JAR" > "$WORK/client-jar.txt"
if grep '\.csv$' "$WORK/client-jar.txt"; then
    echo "FAIL: the client jar contains CSV files"
    exit 1
fi
echo "OK   the client jar has no CSV files ($(wc -l < "$WORK/client-jar.txt") entries)"

# Missing options are reported before connecting (no server is running yet), with a non-zero exit status
if (cd "$CLIENT_DIR" && ./query2 -Dcity=BUE -Daddresses="$ADDRESS" -DinPath="$IN_PATH" -DoutPath="$WORK") \
        > "$WORK/missing-min.log" 2>&1 || ! grep -q -- "missing -Dmin" "$WORK/missing-min.log"; then
    echo "FAIL: query2 without -Dmin should stop with 'missing -Dmin' and a non-zero status:"
    cat "$WORK/missing-min.log"
    exit 1
fi
echo "OK   query2 without -Dmin stops before connecting: $(grep -- "missing -Dmin" "$WORK/missing-min.log")"

echo "Starting the server node (log: $WORK/server.log)"
(cd "$SERVER_DIR" && exec ./run-server.sh -Di=127.0.0.1) > "$WORK/server.log" 2>&1 &
SERVER_PID=$!
stop_server() {
    pkill -P "$SERVER_PID" 2>/dev/null || true
    kill "$SERVER_PID" 2>/dev/null || true
}
trap stop_server EXIT

# Wait until the node has started and accepts connections
for i in $(seq 1 120); do
    if grep -q "is STARTED" "$WORK/server.log" && (exec 3<>"/dev/tcp/${ADDRESS%:*}/${ADDRESS#*:}") 2>/dev/null; then
        echo "Server up after ${i}s"
        break
    fi
    if ! kill -0 "$SERVER_PID" 2>/dev/null || [ "$i" -eq 120 ]; then
        echo "The server did not start:"
        cat "$WORK/server.log"
        exit 1
    fi
    sleep 1
done

FAILED=0
# check NAME CITY QUERY [-Dkey=value ...]: runs the query and compares its output with the expected one
check() {
    local name=$1 city=$2 query=$3
    shift 3
    local out="$WORK/out/$name"
    mkdir -p "$out"
    echo
    echo "=== $name: query$query -Dcity=$city $*"
    if ! (cd "$CLIENT_DIR" && "./query$query" -Dcity="$city" -Daddresses="$ADDRESS" -DinPath="$IN_PATH" -DoutPath="$out" "$@") \
            > "$out/client.log" 2>&1; then
        echo "FAIL query$query $city: the client exited with an error"
        cat "$out/client.log"
        FAILED=1
        return
    fi
    if [ ! -f "$out/query$query.csv" ]; then
        echo "FAIL query$query $city: no query$query.csv"
        cat "$out/client.log"
        FAILED=1
        return
    fi
    cat "$out/query$query.csv"
    if ! "$PYTHON" "$ROOT/e2e/expected.py" "$DATA" "$city" "$query" "$@" \
            --out "$out/expected$query.csv" --check "$out/query$query.csv"; then
        FAILED=1
    fi
}

check bue-q1 BUE 1
check bue-q2 BUE 2 -Dmin=500
check bue-q3 BUE 3 -Dn=35
check bue-q4 BUE 4 -Dmin=10000 '-Dname=Fraxinus pennsylvanica'
check bue-q4-italica BUE 4 -Dmin=18 '-Dname=Populus nigra `’Italica’'
check bue-q5 BUE 5
check van-q1 VAN 1
check van-q2 VAN 2 -Dmin=400
check van-q3 VAN 3 -Dn=34
check van-q4 VAN 4 -Dmin=600 '-Dname=KWANZAN FLOWERING CHERRY'
check van-q5 VAN 5

echo
if [ "$FAILED" -ne 0 ]; then
    echo "End-to-end test FAILED"
    exit 1
fi
echo "End-to-end test passed: every output matches"

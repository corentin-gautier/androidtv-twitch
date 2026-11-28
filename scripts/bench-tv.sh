#!/bin/zsh
# Measures scrolling smoothness on the TV: restarts the app, moves the focus around the Home tab
# with the same 30 remote presses, and prints frame stats twice, then which stage made each late
# frame miss (first = first frame of a move, mid = during a scroll animation).
#
# Usage: scripts/bench-tv.sh [adb-serial]   (install with scripts/install-tv.sh first)
set -eu

ADB="${ANDROID_HOME:-$HOME/Library/Android/sdk}/platform-tools/adb"
PACKAGE="dev.androidtv.twitch"
serial="${1:-$("$ADB" mdns services | awk '/_adb-tls-connect/ {print $1 "._adb-tls-connect._tcp"; exit}')}"
[ -n "$serial" ] || { echo "No device found. Pass an adb serial." >&2; exit 1; }
adb_() { "$ADB" -s "$serial" "$@"; }

keys=(RIGHT RIGHT RIGHT RIGHT RIGHT RIGHT DOWN DOWN LEFT LEFT LEFT LEFT DOWN RIGHT RIGHT RIGHT DOWN LEFT LEFT UP UP UP UP RIGHT RIGHT LEFT LEFT LEFT LEFT LEFT)
press_keys() { for k in $keys; do adb_ shell input keyevent DPAD_$k; sleep 0.3; done; sleep 1; }

adb_ shell am force-stop $PACKAGE
adb_ shell am start -n $PACKAGE/.MainActivity >/dev/null
sleep 10

for run in 1 2; do
    adb_ shell dumpsys gfxinfo $PACKAGE reset >/dev/null
    press_keys
    adb_ shell dumpsys gfxinfo $PACKAGE | awk -v r=$run '
        /Total frames/ {t=$4} /^Janky frames:/ {j=$3" "$4} /50th percentile/ {p50=$3} /90th percentile/ {p90=$3}
        /99th percentile/ {p99=$3} /50th gpu/ {g50=$4} /90th gpu/ {g90=$4}
        END {print "run "r": frames="t" janky="j" p50="p50" p90="p90" p99="p99" gpu50="g50" gpu90="g90}'
done

adb_ shell dumpsys gfxinfo $PACKAGE reset >/dev/null
press_keys
adb_ shell dumpsys gfxinfo $PACKAGE framestats | python3 -c '
import sys, collections
lines = sys.stdin.read().split("\n")
start = next(i for i, l in enumerate(lines) if l.startswith("Flags,"))
header = lines[start].strip(",").split(",")
late, causes = 0, collections.Counter()
for line in lines[start + 1:]:
    values = line.strip(",").split(",")
    if len(values) != len(header): break
    f = dict(zip(header, map(int, values)))
    if f["Flags"] != 0 or f["FrameCompleted"] <= f["FrameDeadline"]: continue
    late += 1
    stages = {
        "ui": f["DrawStart"] - f["AnimationStart"], "record": f["SyncQueued"] - f["DrawStart"],
        "issue": f["SwapBuffers"] - f["IssueDrawCommandsStart"], "gpu": f["GpuCompleted"] - f["SwapBuffers"],
    }
    causes[max(stages, key=stages.get)] += 1
    causes["first" if f["FrameDeadline"] - f["IntendedVsync"] < 20e6 else "mid"] += 1
print("late frames:", late, dict(causes))
'

#!/usr/bin/env bash
# Runs the game on a virtual X display (:99), for driving it with xdotool and taking screenshots
# without touching the real screen. Saves go to $PAINTER_SAVES (default: /tmp/painter-saves).
#   tools/xplay.sh start [game args]   tools/xplay.sh shot <file.png>   tools/xplay.sh stop
set -euo pipefail
cd "$(dirname "$0")/.."
export DISPLAY=:99
case "${1:-}" in
  start)
    shift
    Xvfb :99 -screen 0 960x540x24 >/dev/null 2>&1 &
    echo $! > /tmp/painter-xvfb.pid
    sleep 1
    mvn -q install -DskipTests
    XDG_SESSION_TYPE=x11 WAYLAND_DISPLAY= MAVEN_OPTS="--enable-native-access=ALL-UNNAMED -Dscratch4j.platform=x11 -Dscratch4j.saveDataRoot=${PAINTER_SAVES:-/tmp/painter-saves}" \
      setsid mvn -q -pl painter-game exec:java -Dexec.args="$*" > /tmp/painter-game.log 2>&1 &
    echo $! > /tmp/painter-game.pid
    ;;
  shot)
    import -window root "$2"
    ;;
  stop)
    # the game's own process group only: a game on the real screen keeps running
    kill -- -"$(cat /tmp/painter-game.pid)" 2>/dev/null || true
    kill "$(cat /tmp/painter-xvfb.pid)" 2>/dev/null || true
    ;;
  *) echo "usage: $0 start|shot <file>|stop" ;;
esac

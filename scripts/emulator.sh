#!/bin/sh
# The commands of docs/agents/emulator.md behind one name, so a call carries no shell variables.
set -eu
cd "$(dirname "$0")/.."
SDK=$(sed -n 's/^sdk.dir=//p' local.properties)
[ -n "$SDK" ] || { echo "local.properties has no sdk.dir" >&2; exit 1; }
ADB=$SDK/platform-tools/adb
APP=io.github.iirorantanen.hemascorepad.test # the test build that installDebug installs
ACTIVITY=$APP/io.github.iirorantanen.hemascorepad.MainActivity
# A leading 2 addresses the second device. It has its own virtual device: the emulator runs a virtual device once, unless
# every instance of it is read-only, and the first device keeps what it stores. A leading 11 addresses the Android 11
# device, on a system image of its own, for what Android 8 to 11 does differently, and a leading tv an Android TV.
LEAD=
AVD=hema-scorepad
PORT=5554
IMAGE="system-images;android-36;default;x86_64"
OWN_IMAGE=hema-scorepad # the virtual device whose first boot in GitHub Actions downloads IMAGE
if [ "${1:-}" = 2 ]; then
    LEAD=2
    AVD=hema-scorepad-2
    PORT=5556
    shift
elif [ "${1:-}" = 11 ]; then
    LEAD=11
    AVD=hema-scorepad-11
    PORT=5558
    IMAGE="system-images;android-30;default;x86_64"
    OWN_IMAGE=$AVD
    shift
elif [ "${1:-}" = tv ]; then
    LEAD=tv
    AVD=hema-scorepad-tv
    PORT=5560
    IMAGE="system-images;android-34;android-tv;x86"
    OWN_IMAGE=$AVD
    shift
fi
export ANDROID_SERIAL=emulator-$PORT # keeps adb, and Gradle's install, on this emulator while another is connected

create_avd() {
    # The runner's command-line tools (12.0 on 2026-12-03) have no pixel_8. pixel_7 has the same display, 1080 x 2400 at 420 dpi.
    AVDMANAGER=$SDK/cmdline-tools/latest/bin/avdmanager
    if [ "$LEAD" = tv ]; then DEVICE=tv_1080p; else DEVICE=$("$AVDMANAGER" list device -c | grep -x pixel_8 || echo pixel_7); fi
    echo no | "$AVDMANAGER" create avd --name "$1" --package "$IMAGE" --device "$DEVICE" >/dev/null
}

# The display, one XML node per line.
nodes() {
    "$ADB" exec-out uiautomator dump /dev/tty | tr '>' '\n'
}

# From those, one line per element: its bounds, its text and, after the |, its description for a screen reader.
elements() {
    sed -nE 's/.* text="([^"]*)".* content-desc="([^"]*)".* bounds="([^"]*)".*/\3 \1|\2/p' | grep -v ' |$'
}

case "${1:-}" in
boot)
    # In GitHub Actions, steps 1 and 2 of docs/agents/emulator.md, about 35 seconds, on the first boot of a run only:
    # a run whose change needs no emulator downloads none. Elsewhere they stay the maintainer's, after a yes.
    if [ "${GITHUB_ACTIONS:-}" = true ] && ! "$SDK/emulator/emulator" -list-avds 2>/dev/null | grep -qx "$OWN_IMAGE"; then
        # GitHub's rule for hardware acceleration on its Linux runners: the runner's user may open /dev/kvm.
        echo 'KERNEL=="kvm", GROUP="kvm", MODE="0666", OPTIONS+="static_node=kvm"' | sudo tee /etc/udev/rules.d/99-kvm4all.rules >/dev/null
        sudo udevadm control --reload-rules
        sudo udevadm trigger --name-match=kvm
        # "|| true": sdkmanager closes the pipe when it is done, which fails `yes` under pipefail.
        (yes || true) | "$SDK/cmdline-tools/latest/bin/sdkmanager" emulator "$IMAGE" >/dev/null
        create_avd "$OWN_IMAGE"
        "$SDK/emulator/emulator" -accel-check | grep 'is installed and usable' || { echo "KVM is not usable" >&2; exit 1; }
    fi
    # The second virtual device is made from the system image of step 1, with no download, and the Android 11 one from its own.
    if [ -n "$LEAD" ] && ! "$SDK/emulator/emulator" -list-avds 2>/dev/null | grep -qx "$AVD"; then create_avd "$AVD"; fi
    # setsid: the emulator outlives the shell that started it, until "stop".
    setsid "$SDK/emulator/emulator" -avd "$AVD" -port $PORT -no-window -no-audio -no-boot-anim -no-snapshot >/dev/null 2>&1 &
    timeout 180 "$ADB" wait-for-device shell 'while [ "$(getprop sys.boot_completed)" != 1 ]; do sleep 1; done'
    echo booted
    ;;
install)
    ./gradlew -q :app:installDebug
    "$ADB" shell am start -W -n "$ACTIVITY" | grep Status
    ;;
fresh)
    # A stored bout survives an emulator restart, so a launch alone can open mid-bout.
    "$ADB" shell pm clear "$APP"
    "$ADB" shell am start -W -n "$ACTIVITY" | grep Status
    [ "$(scripts/emulator.sh $LEAD display | grep -cE '\|(Red|Blue) 0$')" = 2 ] || { echo "the display is not at 0-0" >&2; exit 1; }
    ;;
display)
    nodes | elements
    ;;
tap)
    # Taps the middle of the one element whose text, description or "text|description" is $2. One not on the display is
    # scrolled to, down to the end and then up to the start. The dump waits until the display is still, so no sleep is needed.
    [ -n "${2:-}" ] || { echo 'usage: scripts/emulator.sh [2 | 11] tap "<text>"' >&2; exit 2; }
    WAY=down
    BEFORE=
    for _ in $(seq 40); do
        NODES=$(nodes)
        SHOWN=$(printf '%s\n' "$NODES" | elements) || { echo "the display could not be read" >&2; exit 1; }
        FOUND=$(printf '%s\n' "$SHOWN" | WANTED=$2 awk '{
            label = substr($0, index($0, " ") + 1); wanted = ENVIRON["WANTED"]; end = length(label) - length(wanted)
            if (label == wanted || index(label, wanted "|") == 1 || substr(label, end) == "|" wanted) print
        }')
        case "$FOUND" in
        "") ;;
        *"
"*)
            printf 'more than one element is "%s"; name one as "text|description", or tap its bounds:\n%s\n' "$2" "$FOUND" >&2
            exit 1
            ;;
        *)
            printf '%s\n' "$FOUND"
            exec "$ADB" shell input tap $(printf '%s\n' "$FOUND" | awk -F '[][,]+' '{ print int(($2 + $4) / 2), int(($3 + $5) / 2) }')
            ;;
        esac
        if [ "$SHOWN" = "$BEFORE" ]; then
            [ $WAY = down ] || break
            WAY=up
        fi
        BEFORE=$SHOWN
        # A drag over most of the height of what scrolls. Without the pauses the list is flung on, past elements never shown.
        DRAG=$(printf '%s\n' "$NODES" | grep 'scrollable="true"' | tail -1 | sed -E 's/.* bounds="([^"]*)".*/\1/' |
            awk -F '[][,]+' -v way=$WAY '{
                x = int(($2 + $4) / 2); edge = int(($5 - $3) / 16); from = $5 - edge; to = $3 + edge
                if (way == "up") { from = $3 + edge; to = $5 - edge }
                e = "input motionevent"
                print e, "DOWN", x, from, "&& sleep 0.2 &&", e, "MOVE", x, to, "&& sleep 0.2 &&", e, "UP", x, to
            }')
        [ -n "$DRAG" ] || break
        "$ADB" shell "$DRAG"
    done
    printf 'no element is "%s". The display:\n%s\n' "$2" "$SHOWN" >&2
    exit 1
    ;;
shot)
    mkdir -p "$(dirname "$2")"
    "$ADB" exec-out screencap -p >"$2"
    # Half size unless "full": compare and pixel measurements need the display's own pixels.
    [ "${3:-}" = full ] || java -Djava.awt.headless=true scripts/Half.java "$2"
    ;;
compare)
    java -Djava.awt.headless=true scripts/Compare.java "$2" "$3"
    ;;
stop)
    "$ADB" emu kill
    # adb lists the emulator as offline while it shuts down, and a boot straight after would reach that one.
    for _ in $(seq 60); do "$ADB" devices | grep -q "^$ANDROID_SERIAL\s" || break; sleep 1; done
    ;;
ble)
    # The Bluetooth LE check between the two devices: the probe on the second advertises, the one on the first finds it and connects.
    ./gradlew -q :probe:assembleDebug
    for SERIAL in emulator-5556 emulator-5554; do
        "$ADB" -s $SERIAL shell cmd bluetooth_manager enable >/dev/null
        "$ADB" -s $SERIAL shell cmd bluetooth_manager wait-for-state:STATE_ON >/dev/null
        "$ADB" -s $SERIAL install -r -g probe/build/outputs/apk/debug/probe-debug.apk >/dev/null # -g grants its Bluetooth permissions
    done
    PROBE=io.github.iirorantanen.hemascorepad.probe/.Probe
    "$ADB" -s emulator-5556 shell am instrument -w -e role advertise $PROBE >probe/build/advertise.txt &
    sleep 2 # the advertising starts before the scan
    "$ADB" -s emulator-5554 shell am instrument -w -e role scan $PROBE | tee probe/build/scan.txt
    wait
    cat probe/build/advertise.txt
    grep -qx 'scan: connected' probe/build/scan.txt && grep -qx 'advertise: connected' probe/build/advertise.txt
    ;;
adb)
    shift
    exec "$ADB" "$@"
    ;;
*)
    echo 'usage: scripts/emulator.sh [2 | 11 | tv] boot | install | fresh | display | tap "<text>" | shot <file.png> [full] | stop | adb <arguments>' >&2
    echo "       scripts/emulator.sh compare <a.png> <b.png> | ble" >&2
    echo "A leading 2 addresses the second device, a leading 11 the Android 11 device, a leading tv the Android TV." >&2
    exit 2
    ;;
esac

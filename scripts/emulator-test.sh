#!/bin/sh
# Tests "tap" of scripts/emulator.sh with a stand-in for adb, which shows a sheet of three displays, moves by one display
# with each drag and writes down where it was tapped. The root build's check task runs this. Prints each case that fails.
set -eu
WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir -p "$WORK/scripts" "$WORK/sdk/platform-tools"
cp "$(dirname "$0")/emulator.sh" "$WORK/scripts/"
echo "sdk.dir=$WORK/sdk" >"$WORK/local.properties"
cd "$WORK"
cat >sdk/platform-tools/adb <<'ADB'
#!/bin/sh
AT=$(cat at)
node() { printf '<node text="%s" content-desc="%s" scrollable="%s" bounds="%s" />' "$1" "$2" "${4:-false}" "$3"; }
case "$*" in
"exec-out uiautomator dump"*)
    [ "$AT" = plain ] || node "" "" "[100,200][900,2200]" true
    case "$AT" in
    1) node Settings "" "[100,200][300,300]"; node 1 "" "[100,400][200,500]"; node 1 "" "[100,600][200,700]" ;;
    2) node "My name" "" "[100,200][300,300]"; node "" "My name" "[100,400][900,500]" ;;
    3) node "Judge a bout" "" "[100,200][301,301]"; node "⚙" "About &amp; more" "[100,400][200,500]" ;;
    plain) node Undo "" "[0,0][100,100]" ;;
    esac
    ;;
"shell input motionevent DOWN "*"MOVE "*"UP "*)
    set -- $* # shell input motionevent DOWN <x> <y> && sleep 0.2 && input motionevent MOVE <x> <y> ...
    [ "$6" -gt "${15}" ] && AT=$((AT + 1)) || AT=$((AT - 1))
    [ $AT -ge 1 ] && [ $AT -le 3 ] && echo $AT >at
    ;;
"shell input tap "*) echo "$4 $5" >tapped ;;
esac
exit 0
ADB
chmod +x sdk/platform-tools/adb
FAILED=0
check() { # <display it starts on> <text> <where it is tapped, or what the refusal says>
    echo "$1" >at
    rm -f tapped
    scripts/emulator.sh tap "$2" >said 2>&1 && RESULT=$(cat tapped) || RESULT=$(head -1 said)
    case "$RESULT" in "$3"*) ;; *) FAILED=1; printf 'emulator-test: tap "%s" from %s\n  expected: %s\n  found:    %s\n' "$2" "$1" "$3" "$RESULT" >&2 ;; esac
}
check 1 "Settings" "200 250"
check 1 "Judge a bout" "200 250"           # below: two drags down
check 3 "Settings" "200 250"               # above: to the end, then up
check 1 "About &amp; more" "150 450"       # by its description
check 2 "My name" "more than one element"  # the label and its field
check 2 "|My name" "500 450"               # the field alone
check 1 "1" "more than one element"
check 1 "Judge" "no element is"            # the whole text, not a part of it
check plain "Undo" "50 50"
check plain "Settings" "no element is"     # nothing scrolls
exit $FAILED

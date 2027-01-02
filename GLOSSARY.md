# HEMA Scorepad

HEMA Scorepad is a single-bout scoreboard for plain HEMA sparring, operated by a referee on the sideline. It can also run a small tournament with no internet connection: one pool of three to eight fencers, or two to four pools on one phone or a pool on each of several, then an elimination to the final.

## Language

**Scoreboard**:
What the referee operates: it keeps the bout, also between app launches, remembers the settings, keeps results and gives signals. The Android app, the browser version and the desktop app are its three versions. "App" stays the word for the Android app as the thing installed, launched and sent to the background. HEMA Scorepad is its name, and "scoreboard" stays the word for the thing.
_Avoid_: App as a name for what the referee operates, scorepad as a word for the scoreboard, session

**Desktop app**:
The scoreboard as an app for a computer running Windows, macOS or Linux, installed from an `.msi`, a `.dmg`, a `.deb` or an `.AppImage`, or built from a release's source. It draws the same screen as the Android app, in a window, and differs where a computer does: no vibration, no volume buttons, and no Film a bout. On Linux it hosts judges, spectators and joined scoreboards over Bluetooth, through BlueZ, but cannot judge or follow a bout or join a tournament; on Windows and macOS it hosts none of them. On every system it can open a spectator window beside its main window, the one the referee scores in, whose minimising is an interruption.
_Avoid_: Desktop version, PC version, computer app, desktop edition

**Edition**:
A variant of the Android app that installs as an app of its own. There are two: the main edition, from F-Droid and GitHub Releases, and the Play edition, from Google Play, which has no Deluxe. On a TV the main edition alone starts on the list of Follow a bout and only follows; the Play edition starts there as on a phone. A phone can hold both, each with its own bout and settings.
_Avoid_: Version as a name for an edition, flavour, variant, Play version, free app

**Bout**:
One sparring match between two fencers, with its own score and bout timer. It ends when a fencer reaches the point cap, when the doubles reach the double limit, when the exchanges reach the exchange limit, when a fencer's warnings reach the warning limit or, in a pool or an elimination, the warning limit across bouts, when a fencer's score reaches the losing score, or when the last exchange finishes, whichever comes first. Under a ruleset with hit points, a fencer with no hit points left ends it in place of the point cap. An elimination bout whose time runs out on equal scores can go on in an extra time, which ends when an entry parts the scores.
_Avoid_: Match, fight, round

**Exchange**:
One continuous engagement between the fencers, from the referee's start call to the halt. The scoreboard records the points an exchange produces, and under a ruleset with hits also the hits they were worked out from.
_Avoid_: Pass, phrase, rally

**Hit**:
What a fencer landed in an exchange, with a value set by the ruleset. The referee enters the hits and the scoreboard works out the points from them. With judges connected, each judge enters the hits they saw as well.
_Avoid_: Touch, strike, score as a name for a hit

**Double**:
An exchange in which, by the referee's call, both fencers hit each other at the same moment, neither hit an answer to the other. It gives both fencers the same, as the ruleset says: under Points only and Nordic 3–2, no points; a custom ruleset can give both fencers from 0 to 9 points, or under hit points take from 0 to 9 hit points from both. A bout has one count of doubles, not one per fencer. The scoreboard records doubles only with the doubles switch on, and it is off until the referee switches it on.
_Avoid_: Double hit, mutual hit, simultaneous hit, double kill, afterblow as a name for a double

**Double limit**:
The number of doubles, set by a custom ruleset, after which the bout ends, lost by both fencers. Only the doubles that stand in the point log count.
_Avoid_: Doubles cap, max doubles

**Warning limit**:
The number of a fencer's warnings in a bout, set by a custom ruleset, at which the bout ends, lost by that fencer. Only the warnings that stand in the point log count. The ruleset sets whether the fencer then only loses the bout or is disqualified: in a pool, a disqualified fencer's bout is recorded as lost by them, and the scoreboard asks whether to withdraw them.
_Avoid_: Black card, red card, exclusion

**Warning limit across bouts**:
The number of a fencer's warnings in their pool's recorded bouts that count, with the pool bout on the scoreboard, set by a custom ruleset, at which the bout ends, lost by that fencer, who is disqualified: the scoreboard asks whether to withdraw them. Only the warnings that stand in each bout's point log count. Those warnings are the fencer's **count across bouts**, which the pool table shows under their name. In a tournament the count carries into the elimination, where the fencer's elimination bouts, the final and the bronze match add to it.
_Avoid_: Tournament warning limit, card accumulation, black card

**Exchange limit**:
The number of exchanges, set by a custom ruleset with hits, after which the bout ends. Only the exchanges that stand in the point log count: each exchange confirmed with a hit, and each double.
_Avoid_: Exchange cap, max exchanges

**Afterblow**:
A hit a fencer lands just after being hit, in answer to it. The scoreboard does not record which hit was an afterblow: under Nordic 3–2 it enters as a hit like any other.
_Avoid_: Double as a name for an afterblow

**Ruleset**:
The rules a bout is scored by: what the referee enters for an exchange, how that becomes points, what a double gives, when the last exchange is called, and the default bout length and point cap. Points only and Nordic 3–2 are built in, and Points only is the default. The referee can create others, each a custom ruleset.
_Avoid_: Preset, mode, format, rules

**Points only**:
The ruleset with no hits: the referee awards each point directly.
_Avoid_: Plain, simple, default ruleset

**Nordic 3–2**:
The ruleset where a hit is worth 3 or 2, and an exchange gives the higher hit minus the lower to the fencer with the higher one. Equal hits give nothing, and who struck first does not matter. Its defaults are a bout length of 3:00 and a point cap of 10.
_Avoid_: Nordic alone, NHFL, deductive afterblow as a name for the ruleset

**Custom ruleset**:
A ruleset the referee created and named, its name unique on the device among all rulesets, the built-in ones included. The referee enters points directly under it, as under Points only, or hits of one to three values from 1 to 9. With hits, an exchange gives the higher hit minus the lower, as under Nordic 3–2, or each fencer's hit counts: each fencer gains their own hit, or each hit takes hit points: each fencer's hit takes its value from the other fencer's hit points, or the lower hit loses the difference: when both fencers hit, the fencer with the lower hit loses the higher hit minus the lower and the other gains nothing, and the ruleset can have an exchange limit. Every custom ruleset says what a double gives and can have a double limit. A bout keeps a copy of its custom ruleset, so editing or deleting the ruleset changes no bout in progress.
_Avoid_: Own ruleset, user ruleset

**Way**:
How a custom ruleset with hits turns an exchange's hits into points: one of "Higher hit minus lower", "Each fencer's hit counts", "Each hit takes hit points" and "Lower hit loses the difference". A ruleset with points entered directly keeps its way unused, other than "Each hit takes hit points" and "Lower hit loses the difference", which need hits and become "Higher hit minus lower", so Hits after Points brings back "Each fencer's hit counts" where the ruleset had it.
_Avoid_: Mode, scoring type, method

**Shared ruleset**:
The text a referee sends to share a custom ruleset with another device, and that the other device adds by paste. It holds the ruleset only. A ruleset with hit points, double rules or an exchange limit is shared in a form that releases before them refuse as needing a newer release.
_Avoid_: Ruleset code, ruleset file

**Shared pool**:
The text a referee sends to hand one pool of a tournament to another scoreboard, or to hand its scores back. A joined scoreboard is given the same text over Bluetooth, and sends it back with its scores in the same way, with nothing to paste and nobody sending it.
_Avoid_: pool code, pool file

**Last exchange**:
The final exchange of a bout, called by the referee when ten seconds remain on the bout timer, or the time a custom ruleset sets, 15 or 20 seconds, or that long before the bout length when it counts up. It is fought to its finish, whether that comes before or after the bout timer reaches zero. Each extra time has its own, called the same time before its end.
_Avoid_: Final pass, overtime, sudden death

**Extra time**:
One more minute on the bout timer for an elimination bout whose time has run out on equal scores, started by the referee, with the score and the point log going on. The first point, exchange, deduction or warning that costs points made in it that parts the scores ends the bout. One that runs out on equal scores can be followed by another, "Extra time 2". None starts once a limit has ended the bout, or with the bout timer off.
_Avoid_: Overtime, sudden death, extension

**Bout length**:
The time the bout timer counts down from, or up towards, chosen by the referee before the bout. It is at least 30 seconds. An extra time is no part of it, and lasts 1:00 whatever it is. With the bout timer off, there is no countdown and no last exchange is signalled.
_Avoid_: Duration, time limit

**Point cap**:
The score at which a bout ends, chosen by the referee before the bout. It is at least 1. With the point cap switched off, scores are not limited. Under a ruleset without hits no fencer is awarded a point above it; after one fencer reaches it, the other can still be awarded points up to it, unless that decided an extra time, and a bout where both reach it is a tie. Under a ruleset with hits the exchange that reaches it can take the score past it, and after that neither fencer is awarded points. Under any ruleset a double that gives points can take a score past it. Under a ruleset with hit points, its value is the hit points each fencer starts with, and it has no switch.
_Avoid_: Target score, max points, first-to

**Losing score**:
The score below 0, from −1 to −9, set by a custom ruleset whose scores go below 0, at which the bout ends: when an entry takes a fencer's score to it or below it. The scoreboard names no winner, and a pool counts the bout by its recorded scores.
_Avoid_: Minus limit, floor, minimum score

**Settings**:
The simple mode switch, the ruleset, the bout length, the count-up switch, the point cap, the flash switch, the sound switch, the volume buttons switch, the Clicker switch, the pause switch, the doubles switch, the warnings switch and the theme as the referee has chosen them. The bout length and the point cap can each be switched off on its own and keep their value while off, and choosing a ruleset sets both to that ruleset's defaults. They are remembered between bouts and between app launches. A change applies to the current bout while it has not begun, and from the next new bout otherwise. The flash switch, the sound switch, the volume buttons switch, the Clicker switch, the pause switch and the theme are the exceptions: they take effect at once. While a pool or a tournament is open, the simple mode switch, the ruleset, the bout length, the point cap and the doubles switch are fixed at their values when it started, the bout length and the point cap from Start elimination at the elimination's. The Judges and Spectators switches, in the desktop app and the Android app, and the Spectator window switch, there and in the browser version on a computer, show in the settings too, and are not remembered: they are off at every app launch, and in the browser version whenever the page loads. "Scoreboards can join" is off at every app launch too, and shows in Pool, not in the settings. My name, the name a judge's device sends the scoreboard it judges, a referee's phone with Judges on sends the judges holding a place, and a scoreboard sends the one whose tournament it joins, is a setting too, remembered between app launches and visits. The browser version shows it only with Judge a bout, in a browser with Web Bluetooth, and sends it to the scoreboard it judges and to the one whose tournament it joins. Like the flash switch, it takes effect at once, also during a bout and while a pool is open: for the scoreboard a phone judges from the next join, and for a referee's judges with the next bout sent, within one second.
_Avoid_: Preferences, options

**Simple mode**:
A setting, on for a new scoreboard, that hides every setting but the bout length and the point cap and fences the bout under Points only with doubles, warnings, the flash, the sound, the volume buttons, the Clicker, the pause switch and the count-up switch off, keeping the referee's own choices for when it is switched off. It is not a ruleset or a theme.
_Avoid_: Basic mode, easy mode, beginner mode

**Theme**:
How the display looks: its shades, its background and its font. Standard is the theme the scoreboard has always had, light digits on black; Light and Fencer colours are the others and come with Deluxe. A theme never changes which fencer a colour stands for: Red stays red and Blue stays blue. A flash still tells a point, which lights one half, from every other signal, which lights the whole display.
_Avoid_: Skin, colour scheme, dark mode, mode

**Deluxe**:
The extras a Deluxe code unlocks, in every version of the scoreboard: today the themes Light and Fencer colours. Deluxe changes only how the scoreboard looks or feels, never what it scores, times or signals; everything a referee needs to run a bout is free. Whatever Deluxe gains later comes with the Deluxe code a referee already has.
_Avoid_: Deluxe version, deluxe edition, pro, premium

**Deluxe code**:
The code that unlocks Deluxe outside Play: a referee buys it from the shop, or gets it with the Deluxe app on Play, and enters it once. It is the same for every buyer and works in the Android app outside Play, in the browser version and in the desktop app. On Play, Deluxe is its own app instead.
_Avoid_: Licence key, unlock key, serial, theme code

**Fencer**:
One of the two people sparring in a bout, identified as Red or Blue, and by a name when the referee enters one. The name belongs to the bout: New bout clears it.
_Avoid_: Player, fighter, left/right fencer

**Red / Blue**:
The two fencer identities. A fencer keeps their colour for the whole bout, whichever side of the display they appear on.
_Avoid_: Left/right, fencer 1/fencer 2

**Referee**:
The person operating the scoreboard from the sideline while watching the fencers, shown to the judges by the name under My name when their device has one. Where the table or a tournament manager operates the scoreboard, what the documents and the display say of the referee's actions applies to them. Referee is also one of the three roles.
_Avoid_: User, scorekeeper

**Role**:
What the person at a scoreboard is in a pool or tournament, chosen before it starts: Referee, Table or Tournament manager. It names the person and changes no control. It is kept with the pool or tournament, and sent only by a scoreboard that joins a tournament, to the scoreboard that hosts it. A plain bout has none. The roles a scoreboard advertises over Bluetooth are something else: whether its Judges, Spectators and "Scoreboards can join" switches are on.
_Avoid_: Mode, permission, account, pool manager

**Table**:
The role of a person who enters what the referee and the judges announce. It is not the pool table and not a table order.
_Avoid_: Scorekeeper, scorer, desk

**Tournament manager**:
The role of a person who runs a tournament without refereeing or scoring at a table, such as one who hands every pool over and collects the scores. Offered for a tournament only.
_Avoid_: Organiser, admin, pool manager

**Judge**:
An assistant to the referee who follows the bout on their own device, connected to the referee's scoreboard over Bluetooth once the referee accepts them, and enters a call for each exchange. A judge does not run the bout: the referee's device holds it. Under a ruleset with hits. A judge is known by a number, and by the name under My name when their device has one. A judge whose device drops out keeps their number until they join again or the referee removes them.
_Avoid_: Assistant referee, corner judge, second display as a name for a judge's device

**Waiting judge**:
A judge whose device has asked to join the referee's scoreboard and whom the referee has not yet accepted or refused. A waiting judge holds no number and no place, and gets no bout. The scoreboard gives them a two-digit code, 10 to 99, that both devices show, so the referee can tell which phone is asking: "Asking to join: 37" on the referee's device, "Waiting for the referee · Code 37" on the judge's. The code is not a Deluxe code, and it lasts only while the judge waits.
_Avoid_: Pending judge, join request as a name for the judge, PIN or pairing code for the code

**Spectator**:
A person who follows the bout on their own device, connected to the referee's scoreboard over Bluetooth, with no controls. The device can be a TV that shows the bout to the hall. Between a tournament's bouts their device shows the tournament view. A spectator does not hold a judge's place and enters nothing.
_Avoid_: Viewer, audience, follower, score board view

**Spectator window**:
A view of the bout, and between a tournament's bouts of the tournament, with no controls, for a screen the fencers and the people watching can see, opened by the Spectator window switch: in the desktop app a second window, in the Android app a second screen connected to the phone or tablet, and in the browser version on a computer a second browser window. It is not a spectator: it needs no Bluetooth and is not counted under Spectators.
_Avoid_: Second display, TV view, external display, mirror, audience view

**Joined scoreboard**:
A scoreboard that another one, which runs a tournament, has accepted into it over Bluetooth, at its request and under the role its person chose. It is the Android app or, in a browser with Web Bluetooth, the browser version. It holds one of four places, also while its link is down, until it leaves, is removed or the tournament's scoreboard stops letting scoreboards join, and can be given one pool of the tournament at a time, which it runs as its own and sends back by itself at each change. It then holds that pool: its scores are taken from no other scoreboard. It connects again by itself after its link dropped. It goes on with its own bout, judges and spectators. It is not a judge or a spectator.
_Avoid_: Client, slave, second scoreboard, joined device, station

**Judge link**:
What a referee's scoreboard and the devices of its judges and spectators, and the scoreboards that join its tournament, send each other over Bluetooth: the scoreboard's number, the bout, for spectators also the bout on deck, the open tournament and whether the bout has begun, the waiting codes, the calls, the requests of scoreboards to join, the pools given to them, and those pools on their way back with their scores. A release speaks one judge link. A device shows a scoreboard that speaks another as "Different release" and does not join it.
_Avoid_: Protocol, connection, pairing, judge connection

**Video**:
The film of a bout that an Android phone, or the browser version in a browser that can follow, makes under Film a bout, following the referee's scoreboard as a spectator's phone does, from its rear camera, or in the browser version its only camera where it has no rear one, with the microphone's sound and a strip with the names, the scores and the bout timer drawn in. It is kept in the phone's Movies folder, and in the browser version saved as a download.
_Avoid_: Recording, clip, footage, stream

**Strip**:
The bar along the bottom edge of a video and of the filming phone's picture: each fencer's name, or the word Red or Blue, and score, around the bout timer's reading, in the side arrangement. While the filming phone does not follow the scoreboard it reads "Scoreboard disconnected".
_Avoid_: Overlay, banner, ticker, score bug

**Filming phone**:
The Android phone, or the device running the browser version in a browser that can follow, that makes a video under Film a bout, on a tripod for example, apart from the referee's. Its screen shows the picture, the rear camera's view, or in the browser version its only camera's where it has no rear one, with the strip as the video has it, and below it Start filming and Swap.
_Avoid_: Camera phone, recorder, camera operator

**Call**:
The hits one person enters for an exchange, the referee's or a judge's: each fencer's hit, or no hit. With judges connected, the scoreboard combines the calls when the referee confirms the exchange: each fencer's hit is the one more than half of the calls give, and the referee's where no hit does.
_Avoid_: Vote, verdict, entry (an entry is in the point log)

**Point**:
One unit of score. Under a ruleset without hits the referee awards it directly to a fencer and the scoreboard does not know why; under a ruleset with hits the scoreboard works it out.
_Avoid_: Touch, hit as a name for a point

**Hit points**:
Under a custom ruleset whose way is "Each hit takes hit points", what a fencer has in place of a score: each fencer starts the bout with the point cap's value, and each hit takes its value from the other fencer's. They never go below 0, and the bout ends when a fencer has none left. The half shows them where it shows a score.
_Avoid_: Health, HP, lives, life points

**Deduction**:
One point the referee takes off a fencer's score, recorded in the point log. A score never goes below 0, except under a custom ruleset whose scores go below 0. Under a ruleset with hit points it takes one hit point, and one that takes the last ends the bout. An exchange under a custom ruleset where the lower hit loses the difference is recorded as a deduction too, of the points it took, with its hits: "Red −2". It gives the exchange's signal, not the deduction signal.
_Avoid_: Penalty, minus point, negative point

**Warning**:
A mark the referee gives one fencer for conduct, outside any exchange, recorded in the point log. It changes no score, except under a custom ruleset whose warnings cost points: each of that fencer's warnings then also takes the points the ruleset sets for that warning, the 1st, the 2nd, the 3rd or each after, or as many hit points, as a deduction does. Under a custom ruleset with a warning limit, the warning that brings a fencer's warnings to it ends the bout (see Warning limit). Under a custom ruleset with a warning limit across bouts, a pool or elimination bout's warnings also count towards it (see Warning limit across bouts). The scoreboard records warnings only with the warnings switch on, which is off until the referee switches it on.
_Avoid_: Card, caution, penalty

**Point log**:
The list of entries that still stand in a bout: each point awarded, each deduction, each double, each warning and, under a ruleset with hits, each exchange with its hits and the points it gave, or under a custom ruleset where the lower hit loses the difference the points it took. Every entry has the bout timer reading at that moment and the score after it. The line "Extra time" stands above the first entry made in one, and is no entry. An undone entry is not in it, so it always matches the score.
_Avoid_: History, event log, score history

**Undo**:
Taking back the most recent entry in the point log, whole, as if it had never been made. It can be repeated until the point log is empty, cannot be reversed, and does not change the bout timer, except that a settings change waiting for the next new bout applies once undo leaves the bout not begun.
_Avoid_: Revert, correction, remove point

**Signal**:
Something the scoreboard gives to tell the referee what happened without them reading the display. There are six: a Red point, a Blue point, a deduction, a double, the last exchange, and the end of the bout when a fencer reaches the point cap or the losing score, the doubles reach the double limit, the exchanges reach the exchange limit or an entry decides an extra time. Under a ruleset with hit points, a Red point means Red's hit took hit points from Blue, and the end of the bout comes when a fencer has none left. Each is given as a vibration and, with the flash switched on, as a flash. With the sound switched on, the last exchange and the end of the bout are also given as a sound.
_Avoid_: Alert, notification, haptic

**Announcement**:
What the scoreboard tells a screen reader, in words, after a change to the bout: a point, a deduction, an exchange, a double, undo or the end of the bout, with the score after it, as "Red gains a point. Red 3, Blue 2". It is not a signal: it adds no vibration, flash or sound.
_Avoid_: Notification, alert, signal

**Pulse**:
One vibration within a signal. A Red point is one pulse, a Blue point two, a deduction three, a double two medium pulses, the last exchange one long pulse and the end of the bout three medium ones. The pulses and the gaps between them are the signal's rhythm, and a flash and a sound follow it: a point flashes its first pulse only.
_Avoid_: Buzz, beat, tick

**Signal queue**:
The signals given while another plays, waiting to play one after another, oldest first. At most three wait behind the one playing; a further signal takes the place of the oldest one waiting.
_Avoid_: Signal buffer, backlog

**Flash**:
The form of a signal on the display: the fencer's half or the whole display lighting up for a moment. It is off until the referee switches it on.
_Avoid_: Blink, highlight, visual signal

**Sound**:
The form of a signal the fencers can hear, from the phone's speaker: one tone per pulse, for the last exchange and the end of the bout only. It is off until the referee switches it on.
_Avoid_: Buzzer, beep, alert

**Bout timer**:
A countdown from the bout length, or with the count-up switch a count from 0:00 that runs on past the bout length and pauses at each point, exchange or double entered during the last exchange. It keeps running while points are awarded otherwise, until the referee pauses it or the scoreboard leaves the foreground, unless the pause switch is on, which pauses it at each entry in the point log and each hit entered. While it is paused, the referee can correct its reading in steps of 5 seconds, between 0:00 and the bout length; a count-up reading past the bout length can only be stepped down. In an extra time it counts from or towards 1:00 in place of the bout length, and once an entry has decided the extra time it cannot be started, until a deduction or an undo opens the bout again. Once a score has reached the point cap or the losing score, or under hit points a fencer has none left, or the doubles have reached the double limit, it cannot be started, until a deduction or an undo opens the bout again: every score back below the point cap and above the losing score, or under hit points every fencer with some left, and the doubles below the double limit. A bout brought back at the next app launch has it paused.
_Avoid_: Clock, stopwatch

**Timer**:
A timer apart from the bout timer that the referee starts from the point log, while the bout timer is not running, and uses as they want: for an injury or a gear malfunction, for example. It counts up from 0:00 until the referee stops it, changes nothing in the bout, and is no entry in the point log.
_Avoid_: Injury break, break, stopwatch, clock

**Timer correction**:
Moving the reading of the paused bout timer by 5 seconds with the steps either side of it, "−5" and "+5", shown while the bout timer is paused. It stops at 0:00 and at the bout length, or in an extra time at 1:00, is not an entry in the point log, and undo does not take it back.
_Avoid_: Adjustment, timer edit

**Half**:
The part of the display that belongs to one fencer. It shows that fencer's score and their name, or the word Red or Blue when they have none, in their colour, and the referee deducts a point by touching and holding it. Under a ruleset without hits the referee awards a point by tapping anywhere on it; under a ruleset with hits it also holds that fencer's zones. A half is a fencer's and a side is a place: the Red half is on the left side or the right side of the display, and swap sides moves it to the other.
_Avoid_: Side as a name for a fencer's half, panel, zone or column as a name for a half

**Zone**:
The part of a half, under a ruleset with hits, where the referee enters one hit value for that fencer: under Nordic 3–2 a half has a 3 zone and a 2 zone. The zone of the hit entered is lit. While a hit is entered, the confirm control between the halves ends the exchange.
_Avoid_: Button, target, area

**Volume buttons**:
The two buttons on the edge of the phone that raise and lower its volume. In the Android app, with the volume buttons switch on and under a ruleset without hits, each stands for the half on one side of the display: a press awards that fencer a point and a hold deducts one. The switch is off until the referee switches it on.
_Avoid_: Volume keys, hardware keys, side buttons, rocker

**Clicker**:
A presentation clicker, page turner or keyboard whose Page Up and Page Down or left and right arrow keys score with the Clicker switch on, under a ruleset without hits, and whose F5, Escape, B or "." key starts and pauses the bout timer under every ruleset, and whose Backspace undoes as Undo does. Page Up and left stand for the half on the left side of the display.
_Avoid_: Remote, presenter, keyboard shortcuts

**Divider**:
The line on the display between the two halves.
_Avoid_: Separator, centre line, border

**Double control**:
The control on the divider at the top of the display that records a double, shown with the doubles switch on. It reads "Double" and the bout's count of doubles. It is not in the control bar.
_Avoid_: Double button, double counter

**Warning control**:
The control at the top corner of each half, on the outer side, that records a warning for that half's fencer, shown with the warnings switch on. It reads "Warning" and that fencer's count of warnings, and moves with its half. It is not in the control bar.
_Avoid_: Warning button, warning counter, card button

**Control bar**:
The controls below the bout timer: Undo, Log, Swap, New bout, Next bout while a pool or elimination bout is on the scoreboard, Record score in its place on the last bout with no recorded score, and the settings control (⚙). It takes a second row when its controls do not fit one.
_Avoid_: Toolbar, menu, button row

**Side arrangement**:
Which side of the display Red and Blue each appear on.
_Avoid_: Layout, orientation

**Swap sides**:
Exchanging which side of the display Red and Blue appear on, without changing their scores.
_Avoid_: Mirror, flip

**New bout**:
Clearing the score, the point log, the bout timer and the fencers' names once the referee confirms, so the next bout can start, and keeps the bout's result once it has begun. The side arrangement and the settings are kept.
_Avoid_: Reset, restart, clear

**Result**:
The final score of a bout that had begun, with the fencers' names, kept on the device when a new bout is confirmed. Under a ruleset with hit points it keeps each fencer's hit points left, marked as such. When the bout had warnings on, it keeps each fencer's count of warnings. A bout of a pool or of the elimination keeps where it was fenced: "Pool" for a single pool, a tournament's pool as "Pool B", or its elimination round, as "Semifinals". A plain bout keeps none.
_Avoid_: History, record, match

**Begun**:
A bout has begun once an entry stands in its point log, or its bout timer has run or its reading has been corrected away from the bout length. A new bout has not begun. Undo can take a bout whose bout timer has not run back to not begun, and so can a correction of the paused bout timer to the full bout length while the point log is empty. A bout in an extra time has always begun.
_Avoid_: Started, in progress, underway

**Fiore the Boar**:
The mascot of HEMA Scorepad: a boar's head with a red cap and a yellow feather. Fiore is on the icon and in the README, and is not on the display.
_Avoid_: Maestro Porco as a name for the mascot (it is the name of the sketch Fiore was drawn from), logo

**Icon**:
The picture that stands for the scoreboard in the Android launcher, on a home screen and in the store listing: Fiore's head on black.
_Avoid_: Logo, app icon

**Banner**:
The picture a TV lists the Android app by: the icon's artwork beside the name "HEMA Scorepad", or "Test Scorepad" on the test build.
_Avoid_: Logo, tile, TV icon

**Highlight**:
The mark on a TV of the control that OK on the remote chooses: the control filled with the text colour. The remote's arrows move it.
_Avoid_: Cursor, selection, pointer

**Store listing**:
What F-Droid shows for the Android app: its name, a short and a full description, the icon and screenshots of the display. It is kept in the repo and read by F-Droid from the source of a release.
_Avoid_: Store page, app description

**Release**:
One published state of the scoreboard, made from a version tag: the Android app, the browser version and the desktop app of the same commit. Its number is the tag without the "v", and the settings show it. A browser version that is open switches to a newer release only at a moment the bout has not begun.
_Avoid_: Version (the Android app, the browser version and the desktop app), update, build (a test build is not a release)

**Test build**:
Any build of the scoreboard that is not a release, for trying a change before it is released. Its settings say "Test build" where a release shows its number. A test build of the Android app is named "Test Scorepad", or "Test Scorepad Play" for the Play edition, and installs next to the released editions as an app of its own: it does not see the bout or the settings they saved. One is made at every push to `development`. The newest is on GitHub Releases as the only file of the `test-build` pre-release, which each such push replaces.
_Avoid_: Preview, nightly, beta, pre-release (the `test-build` pre-release is where GitHub lists the newest test build, not a name for a test build)

**Licences**:
The licence texts of the scoreboard and of the libraries it contains, opened from About, the last group of the settings. The scoreboard is under the MIT licence; the libraries in the Android app, the browser version and the desktop app are under the Apache License, Version 2.0. The desktop app's Licences add the BSD licence of Skia, which its drawing library contains, the MIT licences of dbus-java and SLF4J, which it reaches BlueZ through, and say where the licence texts of its Java runtime are. The camera library of the Android app brings three more texts, which the Licences show in full after that licence: the BSD licence of libyuv, the MIT licence of the Checker Framework's annotations, and the notices of Jakarta Dependency Injection.
_Avoid_: Credits, acknowledgements, open-source notices, about

**Results**:
The list of the results kept on the device, newest first, opened from the settings below the warnings switch. The referee can delete one result or all of them there.
_Avoid_: History, records, bout list

**Pool**:
A group of three to eight fencers in which each fences each of the others once, one bout at a time on one device. The pool keeps each bout's recorded score and totals them in the pool table, and where its ruleset counts warnings across bouts, each recorded bout's warnings. A fencer can be withdrawn while more than two are still in. Opened from the settings below Results.
_Avoid_: Tournament as a name for a pool, round robin, group, poule

**Bout order**:
The order of a pool's bouts, fixed when the pool starts, the fencer named first in each bout on Red. From five fencers no fencer fences two bouts in a row.
_Avoid_: Schedule, fixture list

**Record score**:
Storing the score of the pool or elimination bout on the scoreboard as that bout's score in the pool or the elimination, in place of any recorded before. In the pool, and in the control bar where Next bout does not show. Unlike a result, it is kept only there. An elimination bout is recorded only with a winner. The referee can delete a recorded score while the pool is open, which leaves that bout not fenced.
_Avoid_: Save result, submit

**Next bout**:
Recording the score of the pool bout on the scoreboard and opening the first bout of the bout order with no recorded score, once the referee confirms. In a tournament, when the bout's pool has none left, it opens the first such bout of the first pool, from Pool A, that has one. In the control bar while that bout has begun and another bout has no recorded score. During the elimination it records the elimination bout on the scoreboard and opens the first bout of the elimination, round by round, then the bronze match, then the final, from the semifinals straight to the final where there is no bronze match, or in a double elimination each unbeaten round and the second chance it feeds, then the finals, whose two fencers are known and that has no recorded score; it can be pressed only once the bout has a winner.
_Avoid_: Next match, continue

**On deck**:
The bout that follows the pool or elimination bout on the scoreboard: the one Next bout would open. Shown below the bout timer on the scoreboard and on a spectator's display, and at the top of the tournament view.
_Avoid_: Next up, in the hole

**Pool table**:
A row per fencer of a pool, with the bouts won, tied and lost and the points scored and received and their difference, from the recorded scores that count only (see Withdrawal), its rows following the pool's table order: under Wins, ordered by wins, then points scored minus received, then points scored, then the order the names were entered. Under a custom table order each row also shows its table points. Under a table order with "Fewest doubles", in a pool started with the doubles switch on, each row also counts the fencer's doubles: each recorded bout's one count of doubles, added to both its fencers. A bout recorded after it ended at the double limit is lost by both fencers; its points still count as scored and received. A bout recorded after one fencer reached the warning limit is lost by that fencer and won by the other; where both did, it is lost by both. A withdrawn fencer keeps their row; while their bouts do not count, it goes after every other row.
_Avoid_: Standings, ranking (the ranking is across a tournament's pools), leaderboard

**Table order**:
The way a pool's table is ordered: the table points a win, a tie and a loss give, then up to three keys, then the order the names were entered. The keys are "Wins", "Difference", "Points scored", "Fewest received", "Fewest losses", "Fewest doubles", "Head to head" and "Nothing". "Head to head" counts, among the fencers still level when the order reaches it, each one's head-to-head wins: their recorded bouts that count against another of those fencers, and won. The built-in one is "Wins". A pool takes a copy of the chosen table order at its start, and each pool of a tournament the same copy.
_Avoid_: Standings rules, tiebreakers, scoring system

**Table points**:
The points a table order gives a fencer per bout won, tied or lost; never a **Point** of score.
_Avoid_: Pool points, match points

**Custom table order**:
A table order the referee created, as a **Custom ruleset** is: named, its name unique on the device among all table orders, "Wins" included, and kept on the device apart from the bout. A pool keeps a copy of its custom table order, so editing or deleting the table order changes no open pool or tournament.
_Avoid_: Own table order, user table order

**Shared table order**:
The text a referee sends to share a custom table order with another device, and that the other device adds by paste. It holds the table order only.
_Avoid_: Table order code, table order file

**Withdrawal**:
A fencer leaving an open pool before it ends, by the referee's choice. The withdrawn fencer's bouts not yet fenced are not fenced. While every bout of theirs has a recorded score, all of them count in the pool table; while any has none, none of them counts, for anyone. The referee can return the fencer to the pool while it is open.
_Avoid_: Retire, drop out, forfeit, abandon, scratch

**Question**:
What the scoreboard asks the referee before a change it makes only once they confirm: a title that asks, where needed a text under it saying what the change does, a control that leaves things as they are and a control that confirms. New bout, Record score, Next bout, End pool, Start elimination, a withdrawal and a deletion each ask one.
_Avoid_: Prompt, alert, dialog as a name for a question

**Tournament**:
Two to four pools run together, followed by an elimination: the fencers are dealt into the pools at the start and ranked across them in the ranking, and the top of the ranking go on to the elimination. Its pools share one table order, fixed at its start.
_Avoid_: Competition, event

**Rating**:
A number the referee gives after a fencer's name in Paste names, which orders the names, the highest first, and is not kept.
_Avoid_: Ranking (the ranking is across a tournament's pools), seed, score

**Pool report**:
The text file the referee exports of an open single pool, or of an added shared pool: its pool table from the bouts recorded so far, then its bouts with their recorded scores.
_Avoid_: Results, export file

**Tournament view**:
One picture of an open tournament with no controls but Close: its pools' tables, then its elimination's rounds as columns, then its placings, with the bout on the scoreboard and the bout on deck at the top. Opened from Pool, and shown between bouts, with no control, by the spectator window and by spectators' devices.
_Avoid_: Bracket, overview, dashboard

**Tournament report**:
The text file the referee exports of an open tournament: its placings once they show, then its ranking from the bouts recorded so far, then the bouts of its pools and its elimination with their recorded scores.
_Avoid_: Results, export file

**Elimination**:
The bouts after a tournament's pools, in which the top 4, 8 or 16 of the ranking fence in rounds and the winner of each bout goes on, up to the final. A bout lost by one fencer at a warning limit is won by the other, whatever the score. One whose time runs out on equal scores can go on in an extra time. It is single, a fencer going out at their first lost bout, unless it is a double elimination. It can have its own bout length and point cap, chosen before it starts; its ruleset is the tournament's.
_Avoid_: Bracket, knockout, direct elimination, DE

**Double elimination**:
An elimination in which a fencer goes out only at their second lost bout. A fencer who loses once fences on in the second chance. It has no bronze match. The referee chooses it under "Format" before the elimination starts.
_Avoid_: Double knockout, DE (also read as direct elimination)

**Unbeaten rounds**:
The rounds of a double elimination's fencers who have lost no bout, under the single elimination's headings, "Last 16", "Quarterfinals" and "Semifinals", up to the unbeaten final. Each loser goes on to the second chance.
_Avoid_: Winners' bracket, upper bracket

**Second chance**:
The rounds of a double elimination's fencers who have lost one bout, "Second chance 1", "Second chance 2", … up to "Second chance final", between the unbeaten final's loser and the last second-chance winner. A fencer who loses a second-chance bout is out.
_Avoid_: Losers' bracket, lower bracket, repechage

**Unbeaten final**:
The bout of a double elimination between the last two fencers who have lost no bout. Its winner fences the final; its loser the second-chance final.
_Avoid_: Winners' final, upper final

**Seed**:
A fencer's place among those going on to the elimination, from 1 for the top of the ranking. It fixes the first-round pairs and who is on Red.
_Avoid_: Rank as a name for a seed

**Final**:
The elimination's last bout, between the semifinals' winners. In a double elimination, between the unbeaten final's winner and the second-chance final's winner; if the fencer from the second chance wins it, both have lost once, and a second bout between the same two, "Final, second bout", decides.
_Avoid_: Gold match, final bout, grand final

**Bronze match**:
The bout between the semifinals' losers, for third place. A single elimination has none where the referee switched it off before Start elimination, and a double elimination has none.
_Avoid_: Third-place match, small final, repechage

**Placings**:
The order of a tournament's fencers once the final and the bronze match are recorded: the final's winner and loser, the bronze match's winner and loser, then the fencers out in each earlier round, the latest round first and each round in seed order, then the fencers who did not go on in the order of the ranking. In a single elimination without a bronze match, once the final is recorded: its winner and loser, then the semifinals' losers, both third, in seed order, then from fifth the others as above. In a double elimination, once the final's last bout is recorded: its winner and loser, then the fencers out in each second-chance round, the second-chance final first and each round in seed order, then the fencers who did not go on. A withdrawn fencer is never placed above a fencer of the elimination.
_Avoid_: Results, final standings

**Ranking**:
A row per fencer of a tournament, from the recorded bouts of all its pools, each with the letter of the fencer's pool, the bouts fenced, and their counts from its pool table with the difference, its rows following the tournament's table order with each count per bout fenced: table points per bout fenced, then each key per bout fenced, then the order the names were entered. Under Wins that is bouts won per bout fenced, then points scored minus received per bout fenced, then points scored per bout fenced. A fencer with no bout fenced counts 0 on each. "Head to head" is the head-to-head wins against the fencers still level per bout fenced against them, 0 for a fencer who fenced none of them. Under a custom table order each row also shows its total table points.
_Avoid_: Standings, leaderboard, seeding

**Privacy**:
The privacy text: what the scoreboard does with data, which is to collect none, and where to ask about it. Opened from the settings beside the Licences, and published as the page `privacy.html` of the site. Its one source is `privacy.txt`.
_Avoid_: Privacy policy, data policy, terms

**Manual**:
The manual text: how to use the scoreboard, task by task. Opened from About in the settings after the Licences and the Privacy, and published as the page `manual.html` of the site. Its one source is `manual.txt`.
_Avoid_: User guide, help, handbook

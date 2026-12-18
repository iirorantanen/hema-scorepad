# The desktop app hosts the judge link on Linux

The desktop app of ADR 0041 had no link: Judges and Spectators were in the Android app only (ADR 0011, ADR 0036). On 2026-12-14 the maintainer chose to have the desktop app host judges and spectators one system at a time ([on #315](https://github.com/iirorantanen/hema-scorepad/issues/315#issuecomment-7711391807)), and on 2026-12-17, after a try with BlueZ 5.72 on Linux Mint 22.3, how Linux does it ([on #319](https://github.com/iirorantanen/hema-scorepad/issues/319#issuecomment-7817888353)). Windows is #343 and macOS #346.

**BlueZ over D-Bus, with dbus-java.** On Linux the desktop app speaks to BlueZ over the system D-Bus through dbus-java (`com.github.hypfvieh:dbus-java-core` with `dbus-java-transport-native-unixsocket`, MIT, which logs through SLF4J, MIT). BlueZ calls back into objects the app exports: the GATT application, an `org.freedesktop.DBus.ObjectManager` with the link's service and its five characteristics as the Android scoreboard serves them, and the `LEAdvertisement1`. dbus-java exports Kotlin objects on the bus in pure Java, on the JDK's own Unix sockets, and compiles no native code. The app hosts on the first adapter BlueZ lists that offers `GattManager1` and `LEAdvertisingManager1`, asks nothing of the computer, and never powers the adapter on. `BluezPeripheral` in the desktop module fills in the `Peripheral` of `ScoreboardLink`.

**The local name, with no service data.** BlueZ puts service data in a scan response only in its experimental mode, which distributions ship off, and the 128-bit service UUID leaves no room for it in the advertisement. The Linux scoreboard advertises the service UUID and the local name of ADR 0042, `advertisedName`, with no service data and no scan-response property, and registers the advertisement again whenever the count of judges or the roles change. A v1.9 phone, which lists a scoreboard by its service data alone, does not list it.

**`5 read` to all, and a read for each device.** BlueZ sends a change of a characteristic's value to every device subscribed, and does not say which device subscribed, though each read and write names its device. A `Peripheral` says whether it can notify one device alone. Where it cannot, `ScoreboardLink` notifies `5 read` (ADR 0043) to every subscriber at each change of what any device would be sent, and answers each device's read with that device's own value, worked out where every value is.

**Joining at the write.** Where the peripheral cannot notify one device alone, a device counts as a waiting judge, or as a spectator, at its write to `LINK_JUDGE` or `LINK_SPECTATOR`, not at its subscription, which the scoreboard never learns of. A device that subscribes and writes neither is notified `5 read` and reads nothing.

**Letting go by the drop, `5 full` read first.** Refuse, Remove, a change of ruleset and switching Judges or Spectators off drop the device's link with `Device1.Disconnect`, and send no empty value, which every subscriber would get. A waiting judge let go as full is notified `5 read`, reads `5 full`, and its link drops half a second after that read, or after five seconds with no read. A link that drops shows as `Connected` false on the device's `Device1`, and is taken as Android takes one.

The Android scoreboard says that it can notify one device alone, and behaves exactly as before. `JUDGE_LINK_VERSION` stays 5.

## Considered Options

- **The five bytes in a scan response through BlueZ's experimental properties:** they exist only from BlueZ 5.80, and without the experimental flag BlueZ skips them silently, so the app could not tell whether they went out (the work run's stop [on #319](https://github.com/iirorantanen/hema-scorepad/issues/319#issuecomment-7771676074)).
- **A notification per device through `AcquireNotify`:** it reaches one device alone only from BlueZ 5.76, and before 5.88 one device leaving can silently stop another's notifications.
- **Raise `JUDGE_LINK_VERSION`:** every v1.9 phone would show every scoreboard of the new release as "Different release", Android ones too.
- **JNA to `libdbus-1` or to `sd-bus`, or `busctl`:** the first two would build the exported objects by hand over C callbacks, and `busctl` cannot export objects.
- **The BlueZ peripheral doing the Linux way alone:** the link's rules would be written a second time, beside those of `ScoreboardLink`.
- **A minimum BlueZ version:** what decides whether a phone lists the scoreboard is what the running `bluetoothd` accepts, and the way above needs nothing newer than the 5.72 the maintainer tried.

## Consequences

- On Linux the desktop app's settings show My name, Judges and Spectators under the Android app's rules, but not Judge a bout, Follow a bout or Film a bout. On Windows and macOS they show none of the six.
- A computer with no system D-Bus, no BlueZ, no adapter offering both managers, or where BlueZ or D-Bus refuses the app shows "This computer cannot host judges" or "This computer cannot host spectators". An unpowered or blocked adapter shows "Bluetooth is off".
- Judges and spectators need a release newer than v1.9 to list and follow a Linux scoreboard.
- The `.deb` names no dependency on BlueZ, and no polkit rule or system file is changed.
- Minimising the window, or the computer locking or sleeping, counts as leaving the foreground, as for the bout timer.

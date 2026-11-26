# Building Shatsu

Install JDK 25 and Gradle 9.8.2, as used by the Fabric 26.3 example branch at initialization.

Run `gradle --no-daemon clean build` in the repository root. JARs are in build/libs. A local client launch uses `gradle runClient`.

The workflow uses a versioned Gradle installation, not a checked-in wrapper yet. Loom 1.19-SNAPSHOT is the example branch's current value and may change; pin a verified stable release when available. Dependencies must resolve before claiming a successful build.

The first artifact is only a client entrypoint, not an installable music experience. Test it in an isolated Fabric 26.3 instance first.

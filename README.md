# oasis
Java List and Map implementation that allows storing huge number of items without out of memory error.

## Requirements

- Java 21 or newer (developed and verified against Java 21–25).
- Maven 3.10 or newer (wrapper included: `./mvnw`).
- On JDK 25, Apache Fory (used internally for disk segment storage) needs
  reflective access to `java.lang.invoke` at runtime. Applications running
  on JDK 25 must start the JVM with
  `--add-opens java.base/java.lang.invoke=ALL-UNNAMED`. The flag is
  harmless on JDK 21 and may be omitted there.

## Building

```bash
./mvnw -B clean package
```

This compiles with coverage and Checkstyle gates enforced. To run the
tests under a constrained heap:

```bash
./mvnw -B test -DargLine="-Xmx64m" -Djacoco.skip=true
```

## Upgrading from older releases

Version 2.0.0 drops support for Java versions older than 21: the
bytecode baseline is now Java 21, and the legacy FST serialization
dependency has been replaced with JDK serialization. Applications
on versions older than 21 must upgrade their JDK before adopting 2.0.0.
The public API is otherwise unchanged within this major version.

- Disk segment storage changed from JDK serialization to Apache Fory
  1.7.8. This is an internal storage-format change only; the public API
  is unchanged. Data persisted by older releases remains readable:
  legacy segment files migrate automatically to the new format on first
  access, with no consumer action required.
- Downgrade limitation: segment stores written by this version cannot be
  read by older releases. Let any pending automatic migration complete
  before downgrading.

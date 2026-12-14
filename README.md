# oasis
Java List and Map implementation that allows storing huge number of items without out of memory error.

## Requirements

- Java 21 or newer (developed and verified against Java 21–25).
- Maven 3.10 or newer (wrapper included: `./mvnw`).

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

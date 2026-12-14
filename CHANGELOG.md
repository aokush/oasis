# Changelog

All notable changes to this project will be documented in this file.

## Unreleased

### Changed

- Internal disk segment storage now uses Apache Fory 1.7.8 instead of Java
  Serialization. This is an internal storage-format change only; the public
  API is unchanged within this major version.
- Data stored by older releases remains readable: legacy segment files
  migrate automatically to the new format on first access, with no consumer
  action required.
- Downgrade limitation: segment stores written by this version cannot be
  read by older releases. Let any pending automatic migration complete
  before downgrading.

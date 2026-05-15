# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-05-14

### Added
- D-Pad control mode with power, volume, channel, navigation, and streaming shortcut buttons
- Touchpad control mode with gesture-based navigation (swipe, tap, hold)
- Infrared transmission via `IrTransport` interface wrapping `ConsumerIrManager`
- Support for Sony, Samsung, LG, TCL, Philco, Philips, AOC TV brands
- Multi-set IR code support (fallback across code sets per brand)
- Bilingual UI: Portuguese (Brazil) and English
- Settings screen for language selection and touchpad sensitivity
- Persistent preferences (selected brand, last view mode, sensitivity)
- No-IR device detection with graceful fallback screen
- `GestureCalculator` — pure Kotlin gesture recognition, fully unit-tested
- `ThrottledIrDispatcher` — Mutex-based race-condition-free IR dispatch
- GitHub Actions CI with 4 architectural guards
- F-Droid eligible: GPL-3.0, no proprietary dependencies, no internet permission
- Package `io.github.ruamdev.irremote` (F-Droid compatible namespace)

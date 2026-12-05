# Changelog

All notable changes to Boticaria will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0] - 2026-12-04

### Added

- **Local authentication & demo access:** One-tap sign-in with the demo account (`ana@demo.boticaria` / `demo1234`), local account registration, per-field error validation, and rotation-safe form state. Passwords are hashed locally with PBKDF2-HMAC-SHA256 (`120,000` iterations and 16-byte random salt).
- **Catalog & product detail:** 17 generic sample products across 4 categories (Medicines, Personal care, Wellness, Baby), accent-insensitive search by name or active ingredient, category filter chips, prescription-required badges, and a product detail screen with quantity selector.
- **Cart & checkout:** Support for promotional coupons (`BOTICARIA10`, `SALUD20`, `BIENVENIDA15`, `AHORRO5`), flat `$ 5.000` delivery fee waived from 3 units, 4 sample delivery drivers with rating and vehicle icon (motorcycle or bicycle), cash or card terminal payment on delivery (no card inputs), editable delivery address, and required prescription selection for Rx items.
- **Medical prescriptions:** Camera capture (`TakePicture` + private `FileProvider`) and Android Photo Picker import without dangerous permissions, EXIF-aware auto-rotation, 1600 px JPEG downscaling in app-private storage, explicit consent dialog (Law 1581 of 2012), and lifecycle tracking (`Available`, `Attached to order #N`, `Used`).
- **Live order tracking & history:** Time-based 4-stage order progression (`Received` → `Prepared` → `On the way` → `Delivered`), remaining ETA in minutes, driver dialer shortcut (`ACTION_DIAL`, no phone permission), and detailed order history.
- **Profile & Material 3 theming:** Editable user profile, Automatic / Light / Dark theme selector, "About Boticaria" dialog, and sign-out confirmation that clears the cart.
- **Localization, accessibility & release hardening:** Full English and Spanish localization, 48 dp+ touch targets, TalkBack semantics and live regions, R8 code/resource shrinking with `keep.xml`, disabled cloud backups and device transfers, 172 unit tests with zero lint warnings, release keystore signing via `key.properties`, and MIT license.

### Fixed

- **Snackbar action color:** Added `colorPrimaryInverse`, `colorSurfaceInverse`, and `colorOnSurfaceInverse` theme tokens so Snackbar actions ("View cart") render with brand colors instead of Material's default purple.
- **Light theme card tint:** Disabled Material 3 elevation overlay (`elevationOverlayEnabled = false`) so cards stay pure white (`#FFFFFF`) instead of taking on a pink tint in light mode.
- **Password error icon overlap:** Cleared `app:errorIconDrawable` on the password field in `AuthActivity` so validation errors keep the password visibility toggle eye accessible.
- **Dark theme Snackbar contrast:** Adjusted inverse primary and inverse surface colors in `values-night/colors.xml` to meet AA contrast for Snackbar actions in dark mode.
- **Missing prescription crash:** Avoided unboxing a `null` `Long` prescription ID when attempting to place an order containing prescription-required products without selecting a prescription.

[1.0.0]: https://github.com/y0ner/boticaria/releases/tag/v1.0.0

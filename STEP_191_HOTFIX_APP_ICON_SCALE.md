# Step 191 Hotfix — App Icon Scale

Fixed launcher icon visual scale.

## What changed

The icon image itself was not changed. Instead, launcher resources were regenerated with internal padding.

## Visual scale

`74%`

This means the icon artwork occupies about `74%` of the launcher canvas instead of filling the whole square.

## Updated resources

Mobile and Wear:

- `mipmap-mdpi/ic_launcher.png`
- `mipmap-hdpi/ic_launcher.png`
- `mipmap-xhdpi/ic_launcher.png`
- `mipmap-xxhdpi/ic_launcher.png`
- `mipmap-xxxhdpi/ic_launcher.png`
- `mipmap-anydpi-v26/ic_launcher.xml`
- `drawable/ic_launcher_foreground.png`

## Manifest

Both manifests still use:

- `android:icon="@mipmap/ic_launcher"`
- `android:roundIcon="@mipmap/ic_launcher_round"`

# Step 205 — Profile Pet/User + Settings Rework

## User request

- Remove visible technical texts such as Step 199 / Step 200.
- Move the separate Pet bottom-tab into Profile.
- Inside Profile, create Pet and User tabs.
- Add a Settings button inside Profile.
- Move language, body parameters and gender into Settings.
- Do this as an app update, not an image.

## Changes

### AI screen

Removed visible technical strings:

```text
Step 199
Step 200
```

The Motion Training helper text is now normal user-facing copy.

The AI top header is now dynamic:

- Calories tab: `Food Oracle`
- Motion tab: `Motion Training`

The `Clear` chat button is shown only on the Calories tab.

### Bottom navigation

The separate bottom Pet tab is hidden from bottom navigation.

If an old saved state tries to open `PhoneTab.PET`, it redirects to `PhoneTab.PROFILE`.

### Profile

Profile is now a hub with two tabs:

```text
Pet
User
```

#### Pet tab

Contains the previous pet screen content:

- pet header;
- pet hero;
- vitals;
- evolution;
- customization.

#### User tab

Contains user summary:

- language;
- gender;
- age / height / weight;
- goal;
- target matrix.

### Settings

Profile now has a `Settings` button.

Settings contains:

- language selector;
- dark/light appearance;
- body parameters:
  - age;
  - height;
  - weight;
- gender;
- goal;
- target matrix;
- nutrition split.

## Preserved

- Motion Training.
- Push-up false-count guard.
- CameraX.
- ML Kit Pose Detection.
- Exercise reps → pet state.
- Home Pet State Dashboard.
- Calories AI.
- RPG logic.

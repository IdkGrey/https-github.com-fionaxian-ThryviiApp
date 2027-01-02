# Thryvii

An Android journaling app where you grow a virtual garden. Write or draw in your journal,
complete quests, and spend the coins you earn on plants and decorations.

Built with Kotlin and Jetpack Compose, based on a Figma design.

## Features

- Email and password accounts, with password reset and account deletion
- Coins, garden, journal and quests saved to your account in the cloud
- Garden setup with a starter seed and avatar
- Place, move and remove plants and decorations
- Plants grow from sprouts when watered once a day
- Journal with writing and drawing entries that can be edited and deleted
- A new quote and new journal prompts every day
- Weather and daily quests that pay coins and reset every day
- Shop with plants, decorations and mystery bags

## Running the app

1. Open the project in Android Studio.
2. Set the Gradle JDK to 17 (Settings > Build, Execution, Deployment > Build Tools > Gradle).
3. Sync, then run on a device or emulator with Android 7.0 or newer.

Accounts and saved data use Firebase. To run without it, set `USE_FIREBASE` to `false` in
`AppConfig.kt`, and everything stays on the phone.

## Project structure

- `data/` - models, repositories and saved state
- `di/` - builds the repositories
- `navigation/` - routes between screens
- `ui/` - screens, components, theme and view models

## Not finished yet

- The walking and "send a heart" quests are hidden until they work.
- Only the Hairstyle category has avatar options.
- Visiting gardens, notifications and stickers use sample data.

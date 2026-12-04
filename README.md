# kRations

A stock manager for the household pantry and the medicine cabinet. It keeps track of what you own, when it
expires and what has to be bought again, on Android and iOS from one Kotlin Multiplatform code base.

The app works offline: everything is read and written in a local Room database, and a background engine
reconciles that database with Supabase so the same inventory appears on every device of the account. An
expiration that arrives, a jar that runs out or a shopping reminder are reported by notifications, and the
items that need replacing can be moved to the shopping list without asking.

## What the app does

Core features:

- **Inventory** — products with unit, icon, description, minimum quantity and expiry alert window, grouped
  in categories that are searchable and filterable; the stock of a product is the sum of its batches, and
  each batch carries its own quantity and expiration date.
- **Inventory Tracking** — a notification ahead of every batch expiration and a daily digest of the products
  under their minimum, with the status of each product (In Stock, Low Stock, Out of Stock) shown on the list.
- **Shopping List** — add, edit and remove items, mark them bought with the quantity actually picked up and
  the date printed on the package: what was bought goes straight back into the stock as a new batch.
- **Account and Synchronization** — sign up, sign in and sign out with Supabase email and password; a local
  outbox queues every change, the engine pushes and pulls it against Postgres, and realtime messages keep the
  other devices up to date. A row the server refuses is repaired instead of blocking the others.

Enhancements:

- **Automations** — items under their minimum and batches close to expiring are added to the shopping list on
  their own; a batch that went past its date stops counting as usable stock, so the product drops to Out of
  Stock by itself and an **Unusable** filter in the inventory shows exactly what has to be thrown away.
- **Other Alerts** — a separate critical alert for the products that are already expired or finished, and a
  reminder with a chosen date for the items still on the shopping list.

## Architecture

Every feature is a package split into `ui` (Compose screens and ViewModels), `domain` (models, repository
interfaces and use cases) and `data` (Room DAOs, entities, Supabase repositories and mappers), with `di`
holding the Koin module of the feature; `core` holds what the features share: the database, the synchronization
engine, the navigation shell, the theme and the reusable widgets.

The ViewModels expose a single immutable `...UiState` through a `StateFlow`, the screens are stateless and
receive the state and the callbacks, and the repositories are the only place that touches Room or Supabase.
Writes are soft deletes stamped with `deletedAt`, so a removal can reach the remote side and survive the next
reconciliation. The synchronization is owned by one holder per user, so the header always reports the pass that
is really running.

## Technology

- Kotlin Multiplatform with Compose Multiplatform for the shared UI, and one `shared` module compiled for
  Android and iOS (`androidApp` and `iosApp` are thin shells)
- Room 3 for the local database, with the schema generated under `shared/schemas`
- Supabase for authentication and the Postgres database, including realtime subscriptions
- Koin for dependency injection, kotlinx-datetime for the dates, Alarmee for the scheduled notifications

## Run the project

### What you need

- Android Studio with the Android SDK 37 (the project compiles and targets API 37, it runs from API 24) and
  the JDK it bundles
- for the iOS target, a macOS machine with Xcode and a signing Team ID

### 1. Configure Supabase

The app reads two values at build time from `local.properties` in the project root, which is not committed:

```
SUPABASE_URL=https://<your-project>.supabase.co
SUPABASE_PUBLISHABLE_KEY=<your publishable key>
```

Without them the build stops with `SUPABASE_URL is missing from local.properties`.

The remote side of the app is created by [docs/database/supabase-schema.sql](docs/database/supabase-schema.sql):
run that file in the SQL editor of your Supabase project before the first sign in. It holds the four tables,
their check constraints and the row level security policies the synchronization relies on. The local write path
validates the same rules before a row is saved, so a value the server would refuse never reaches it.

### 2. Android

Run the `androidApp` configuration from Android Studio, or from a terminal:

```
./gradlew :androidApp:assembleDebug     # builds the debug apk
./gradlew :androidApp:installDebug      # installs it on the connected device or emulator
```

The first launch asks for the notification permission, which the expiration, low stock, critical and shopping
reminders need.

### 3. iOS

Open `iosApp/iosApp.xcodeproj` in Xcode, put your Team ID in `TEAM_ID` inside
`iosApp/Configuration/Config.xcconfig` (the bundle id is built from it), then run on a simulator or a device.
The shared Kotlin framework is produced by the Gradle task the project already invokes
(`:shared:embedAndSignAppleFrameworkForXcode`), so nothing else has to be built by hand.

### 4. Checks

```
./gradlew :shared:testAndroidHostTest              # unit tests of the shared module
./gradlew :shared:compileKotlinIosSimulatorArm64    # the iOS side of the shared module
```

### 5. Sign in

An account is needed to store anything: every row belongs to a user, so without a session the lists stay empty
and nothing is synchronized. Sign up from the app with an email and a password, or use the test account whose
credentials are given in the Project Submission Worksheet.

## Project structure

The project packages are structured as follows:

- `{package_name}/{feature_name}/ui` - contains the UI KMP compose code and the ViewModels for the feature
- `{package_name}/{feature_name}/data` - contains the data layer for the feature, including the repository and the data sources
- `{package_name}/{feature_name}/domain` - contains the domain layer for the feature, including the use cases and the models
- `{package_name}/{feature_name}/di` - contains the dependency injection module for the feature
- `{package_name}/core` - contains the core module for the project, including the common code and utilities used across the features

## Commit instructions

- `main` - used for releases, when a release is accepted gets merged from develop to the main branch
- `develop` - used as the main branch to release the various features or fixes corresponding to the tasks. It's also the starting branch to create the feature branches
- `feature/X-NameOfTheFeature` - where X is the number related to that feature and NameOfTheFeature is the name of the task, it basically means that all the feature branches will be contained in the feature folder and then, when they get closed, they get merged into develop
- Whenever you finish a feature you should create a pull request that includes "Closes #X" as a description, so that the issue gets automatically closed, for example if the issue number is 5 you should write Closes #5

## Team

Samuele Giovanni Leoni, Luca Carlo, Marco Torres — CSE 499 group project.

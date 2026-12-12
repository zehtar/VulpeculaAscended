# Vulpecula Ascended

A NeoForge mod for Minecraft 1.21.1 focused on making foxes reliable companions without replacing their natural vanilla behavior.

## Development environment

- Minecraft: 1.21.1
- NeoForge: 21.1.268
- Java: 21
- Mod ID: `vulpecula_ascended`

## Current status

The repository currently contains the initial mod skeleton. It registers the mod entry point and logs common setup and server startup events. No fox mechanics have been implemented yet.

## Build

On Windows:

```powershell
.\gradlew.bat build
```

## Run the development client

```powershell
.\gradlew.bat runClient
```

## Design direction

The implementation will build on vanilla fox behavior wherever practical. Taming, ownership, commands, variants, breeding, and companion interactions will be added in small, independently testable stages. Server-side game state will remain authoritative; client-side code will be reserved for presentation.

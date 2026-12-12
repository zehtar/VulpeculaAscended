# Vulpecula Ascended

A NeoForge mod for Minecraft 1.21.1 that adds tameable fox companions while retaining the vanilla fox entity and its natural AI.

## Development environment

- Minecraft: 1.21.1
- NeoForge: 21.1.268
- Java: 21
- Mod ID: `vulpecula_ascended`

## Implemented

- Wild fox taming through feeding and gradual familiarity.
- Persistent owner data stored on the vanilla fox entity.
- Owner-only companion commands: FOLLOW, SIT, and ROAM.
- A craftable Fox Whistle that calls the owner's foxes within 32 blocks and switches them to FOLLOW.
- Safe-position teleport attempts when a following fox falls more than 24 blocks behind.
- Additional AI goals are registered without removing vanilla fox goals.

## Controls and items

- Right-click a tamed fox with an empty hand to cycle FOLLOW -> SIT -> ROAM.
- Craft the Fox Whistle with one iron ingot, one copper ingot, and one string.
- Use the whistle to call owned foxes in the same dimension within 32 blocks.

## Testing notes

The companion goals deliberately yield to sleeping, panic, fire, water, breeding, and combat states. Actual interaction with the full vanilla AI still needs in-game testing, especially berry gathering, item pickup, hunting, sleeping, and pathfinding around obstacles.

## Build

On Windows:

```powershell
.\\gradlew.bat build
```

## Run the development client

```powershell
.\\gradlew.bat runClient
```

## Design direction

The mod extends the vanilla fox rather than replacing it with a separate pet entity. Server-side game state remains authoritative; client-side code is reserved for presentation.

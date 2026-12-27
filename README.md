# Lumi the Moonling

A small moon fox for Minecraft servers. On full-moon nights she may appear and lead whoever follows
her gently to something she buried. She works for Java and Bedrock players on the same server.

> **Made with AI.** The idea, the decisions and the in-game feedback are a person's. The code, the artwork
> and the drafts of her story were made by an AI, Claude. No image generator was used: her shape, coat
> and Moonstone are drawn by the code in this repository, box by box and pixel by pixel. No other
> artist's work or other mod was knowingly copied. But AI models learn from things real people made,
> and it's fair to have feelings about that.

**Spoiler warning:** if you play on a server where Lumi lives, the code contains her whole story and
every treasure.

## What's here

| Folder or file | What it is |
|---|---|
| `plug/` | The Paper plugin: visits, walking, treasure, story, Moonstone |
| `ext/` | A small Geyser extension, so Bedrock players see her own body |
| `makepack.py`, `makejava.py`, `moonstone.py` | Draw her and write the Bedrock and Java packs |
| `Preview.java` | Draws a picture of her without starting the game |
| `tests/` | The scripts and pretend player used to test her. Written for one particular setup, so expect to change paths |

## Building her

Made for Paper 26.3 and Geyser 2.12.2, with Java 25.

    bash build.sh /path/to/your/paper-server

Then copy, inside your server folder:

| File | Goes in |
|---|---|
| `Moonling.jar` | `plugins/` |
| `MoonlingBedrock.jar` | `plugins/Geyser-Spigot/extensions/` |
| `moonling.mcpack` | `plugins/Geyser-Spigot/packs/` |
| `moonstone_mapping.json` | `plugins/Geyser-Spigot/custom_mappings/` |

Restart the server. In `plugins/Moonling/config.yml`, turn on `natural-visits`, and set `java-pack-url`
to a web address where Java players can download **your** `moonling-java.zip`. It must be the exact file
from the same build as your plugin; otherwise Java players see a plain baby fox. Type `/moonling` as an
operator to call her.

## Using it

Free to use, change and share under the [MIT License](LICENSE). Redraw her, rewrite her story, make a
friend for her. Not affiliated with Mojang, Microsoft, PaperMC or GeyserMC, whose work she runs on.

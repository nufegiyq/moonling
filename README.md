# Lumi the Moonling

A small moon fox for Minecraft servers. On full-moon nights she may appear and lead whoever follows
her gently to something she buried. She works for Java and Bedrock players on the same server.

> **Made with AI.** I came up with the idea, wrote most of her story, made the decisions and tested her
> in game. Claude Code, an AI, wrote the code and drew her. No image generator was used. Her shape, coat
> and Moonstone are drawn by the code in this repository, box by box and pixel by pixel. I didn't
> knowingly copy any other artist's work or any other mod. I can't help that AI models were trained on
> things real people made, and I get why that bothers some people.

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

## Lookalikes

If you think she looks like someone's work, please open an issue here. I'll credit the artist and reach
out to ask their permission.

## Redraws

Want to redraw her? I'd love that. Send it my way and it can go in the game with your name on it.

## License

The code is free to use, change and share under the [MIT License](LICENSE). That covers her artwork and
story too, so redraw her, rewrite her story, or make a friend for her. Not affiliated with Mojang,
Microsoft, PaperMC or GeyserMC, whose work she runs on.

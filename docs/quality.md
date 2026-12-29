# How detailed things are

Not everything has to be equally fine, but nothing may look as if it came from another game. The more often and the closer something is looked at, the more work goes into it.

| Rank | What | Pictures | Shape |
|---|---|---|---|
| 1 | What a player fights with, wears and wants: weapons, armour, sect emblems, techniques, star ship, leaders' regalia | 128 and more | own models, light and glow |
| 2 | What a player looks for, collects and reads: herbs, ores, crystals, beast cores, manuals, scrolls, plans, arrays | 64 | own models in the world, inventory pictures taken from them where possible |
| 3 | What lives and stands around: beasts, people, furniture, chests, workshops | two pixels to one of the game (skins 128, blocks 32 to 64) | cuboids, round where it matters |
| 4 | What everything is built of: roofs, walls, floors, pillars, doors | 32 | plain blocks, real light and shadow in the picture |
| 5 | Small things in large numbers: pills, talismans, coins, spirit stones | 32 | flat |
| 6 | Background: rock, soil, ash, light, things from the game itself | 16 to 32 | plain |

Rules:

- One step more or less than the rank says is allowed, two are not.
- Colours of a place stay as they are when its pictures become finer.
- Something better or older has to be recognisable without reading its name: gold at the rim, more of it, a glow.
- What cannot be seen must not cost anything (see `client/OreModel.java`).
- Walls stay calm. Detail there competes with the people in front of them.

Where the pictures are made (`mod/tools`): herbs `flora.py`, building blocks `facade.py`, ores and crystals `wonders.py`, single items `keepsakes.py`, beasts `beasts.py` and `wild.py`, finer skins `finer.py`, weapons and armour `relics.py`, `raiment.py`.

# Endless Heavens

A cultivation mod for Minecraft 1.21.1 (NeoForge). You start as a nobody in a murim world, climb from sect servant to legend, and then learn that your whole world was the smallest one.

## Start
1. Create a world. The world type **Jianghu** is chosen for you.
2. Press **V** to meditate and **K** for your cultivation and the guide. The handbook in your inventory opens the guide too.
3. After your first stage you get a letter that points the way to the sects.

| Key | Does |
|---|---|
| V | Meditate |
| R, G, X, Z | Techniques |
| Left Alt | Movement technique |
| C | Guard and parry |
| B | Breakthrough |
| H | Ride your sword (Golden Core) |
| J | Leave your body (Nascent Soul) |
| K | Cultivation screen |

All keys can be changed in the controls menu.

## What is in it
- **Six realms** with three stages each, heavenly tribulations, foundations, 12 meridians opened in a ritual, Qi deviation. You may break through too early, if you accept the risk
- **Spirit roots** with grade and elements, shown by the testing stones of towns, cities and sects. Sects run after a Heaven root and laugh at a Waste root, until it wins
- **Constitutions:** eleven kinds of body, from mortal to primal chaos, that wake as you train
- **Techniques** learned from scrolls, each with its own seal, that grow with practice and with your realm, parrying, sword flight, soul travel and domains
- **Spirit weapons and armor** that never break, grow with you and show their grade: runes wake, light flows, and in the end arrays turn around them
- **The Jianghu:** six regions, spirit veins, shrines, tombs, bandit forts, spirit beasts
- **Villages, towns, great cities and capitals** in many styles, with citizens, guards, inns, shops, palaces and auction houses. The higher the realm, the larger the city, and each has a name and a history of its own
- **Twelve births:** poor, modest or rich, in a random village, town or city, and now and then in the Spirit World, each with a story, a home, belongings and family
- **A story that depends on you:** eleven chapters, seven endings, and more than twenty encounters in the streets. Disasters can be prevented, and powerful people remember who insulted them
- **Treasure halls** in cities and sects, throne halls and living quarters for those who rule them
- **Building blocks** in their own creative tab: curved tile roofs in five colours, pillars, brackets, lanterns, marble, furniture, sect emblems and monuments
- **Six sects** with trials, ranks, missions, libraries, tournaments and war
- **Ranks you can see:** tokens, capes, crowns and the shining sign of the sect
- **Alchemy, smithing and arrays** as ways of life: games that can be easy or very hard, four qualities, six ranks, orders, masterpieces and secrets to find
- **Talismans, formations, merchants and auctions**, paid with spirit stones of four grades
- **Go and chess** against the people of a town, other players or alone, also for stones
- **Tombs** below the ground, with traps and the bones of cultivators who still guard them
- **Seals** made of turning rings, on old chests, on the four chains of the Sealed Gate, and on your own chests
- **Arrays** that gather Qi, ward, heal, hide, bind, kill or shield, and **teleportation arrays** between cities, sects and your home
- **City life**: work from notice boards and citizens, a reputation in every town, rivals from the auction house, houses to buy and improve, and four festivals
- **Clans**: six great families with manors, stores and lessons, and heirs who become rivals, friends or enemies
- **Secret realms**: every few days a gate to one of four hidden lands opens for a quarter of an hour, with three trials and a treasure to choose
- **A world that does not wait**: people who work, meet at the inn and sleep, a night watch with lanterns, roads with milestones and tea houses, travellers with tempers, caravans to guard, news of what really happened, and ten great cultivators who rise and fall
- **Beasts that choose you**: win their trust, ride them, fly with a crane; nests, and beast tides with a warning
- **Herbs that grow old**, medicinal baths, and strong spirit veins that belong to somebody, perhaps to you
- **A master of your own**, chosen for character and not for strength, with nine lessons, trust that can be lost, and a day when you are needed
- **Intent**: a peak, a river, falling leaves, a fire, the rain or the moon changes how your techniques behave
- **Inner demons** that remember what you did, and **guild exams** with badges for alchemists, smiths and array masters
- **Cracks in space** that lead to broken land between the worlds, for ten minutes
- **The Spirit World** behind that gate: floating islands, four regions, and people who find you weak
- **The Star Sea** above it: six kinds of stars with their own weight and sky, reached by star ship, with harbour cities where nobody has heard of you, and the realm of the Saint
- **Open Heaven** beyond the last star: four lands under one law each, the city of people who carry worlds, and the realm of the World Creator. Build a small world of your own from what you collected in all the others, hold it together while it is born, and carry it with you
- **Your own sect:** raise a banner, take in disciples, build five halls, survive raids, invite friends
- English and German

## Commands
- `/sect rename <name>` renames your own sect.
- `/cultivation set <realm 1-6> <stage 1-3>`, `fill`, `root <element>`, `grade <grade>`, `birth` (choose a new life), `story` (what is waiting happens now), `story <scene>`, `realm <garden|swords|moon|star>` (its gate opens next to you), `reset` are for testing and need cheats.

## Settings
`serverconfig/endlessheavens-server.toml` in the world folder: cultivation speed, damage between realms, tribulation damage, and how new characters are born (`RANDOM`, `CHOOSE`, `OFF`), whether the story is told, how often space cracks, how many days lie between two secret realms, whether towns have days and nights and thieves, how many travellers and caravans are on the way, whether new land gets roads, whether there are news, how many beasts roam, how many days lie between two beast tides, how fast herbs grow old, whether strong veins have owners, whether great cultivators take on disciples, and whether inner demons remember. `config/endlessheavens-client.toml` holds what only concerns you: how many particles are shown.

## For development
| Script (in `mod/`) | Does |
|---|---|
| `python tools/gen_assets.py` | Makes all textures, texts, buildings and world files. With `texts` only the texts |
| `bash tools/check.sh` | Builds, runs the tests and a scripted playthrough with screenshots |
| `bash tools/tests.sh` | Only builds and runs the tests, in about a minute |
| `bash tools/multi.sh` | Two real games that play together |
| `bash tools/worlds.sh <folder> <sheet.png> "<seed>:<places>" ...` | Tours several worlds at once. `find` as the place only measures distances |
| `python tools/sites.py <name>` | Rebuilds one village, city or sect |
| `bash tools/release.sh <version> "<what is new>"` | Saves a finished version |

`main` is always the last finished version, `dev` is where work happens, and every version has a tag and a jar in `releases/`.

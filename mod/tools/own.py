"""A player's own sect: halls, banner, blueprints, handbook. Also the advancements. Run through gen_assets.py."""
import math
from build import *
from common import A, D, write_json
from structures import table
from interiors import dormitory, library, put, tea, candle
M = "endlessheavens:"
OWN = TOWN

def ground(b, w, d, path="stone_bricks"):
    """Puts a hall on its own piece of courtyard."""
    out = Build(b.size[0], b.size[1], b.size[2] + 2, clear=False)
    out.fill(0, 0, 0, out.size[0] - 1, 0, out.size[2] - 1, ["stone_bricks", "stone_bricks", "andesite", "cracked_stone_bricks", "mossy_stone_bricks"])
    out.paste(b, 0, 0, 0)
    return out

def quarters():
    return ground(hall(13, 9, OWN, 4, furnish=dormitory("red", None)), 13, 9)

def training():
    b = Build(17, 9, 17, clear=False); b.fill(0, 0, 0, 16, 0, 16, ["stone_bricks", "andesite", "stone_bricks"]); b.fill(0, 1, 0, 16, 8, 16, "air")
    b.fill(3, 0, 3, 13, 0, 13, ["coarse_dirt", "packed_mud", "packed_mud"]); b.ring(2, 0, 2, 14, 14, "polished_andesite")
    b.ring(0, 1, 0, 16, 16, "dark_oak_fence"); b.fill(6, 1, 16, 10, 1, 16, "air")
    for x, z in ((0, 0), (16, 0), (0, 16), (16, 16), (5, 16), (11, 16)): b.fill(x, 1, z, x, 4, z, "stripped_dark_oak_log", axis="y"); b.set(x, 5, z, M + "gray_tile_slab", type="bottom", waterlogged="false"); b.lantern(x, 6, z, hanging=False) if z == 0 else None
    for x in (4, 8, 12): b.set(x, 1, 3, "hay_block", axis="y"); b.set(x, 2, 3, "carved_pumpkin", facing="south"); b.set(x, 1, 2, "dark_oak_fence")
    for x, t in ((2, 1), (2, 2)): pass
    for z, t in ((6, 1), (8, 2), (10, 3), (12, 2)): b.fill(2, 1, z, 2, t, z, "stripped_dark_oak_log", axis="y")                # posts to balance on
    b.set(14, 1, 6, "anvil", facing="north"); b.set(14, 1, 8, "smithing_table"); b.set(14, 1, 10, "target"); b.set(14, 2, 10, "target")
    for x in (1, 15): b.set(x, 1, 1, "decorated_pot", facing="south", cracked="false", waterlogged="false")
    return b

def books(): return ground(hall(11, 11, OWN, 5, upper=(3, 3), furnish=library(None, "red")), 11, 11)

def garden():
    b = Build(17, 8, 15, clear=False); b.fill(0, 0, 0, 16, 0, 14, "stone_bricks"); b.fill(0, 1, 0, 16, 7, 14, "air")
    b.ring(0, 1, 0, 16, 14, "dark_oak_fence"); b.fill(7, 1, 14, 9, 1, 14, "air"); b.fill(7, 0, 0, 9, 0, 14, "gravel")
    for i, (x0, z0) in enumerate(((2, 2), (10, 2), (2, 8), (10, 8))):
        b.fill(x0, 0, z0, x0 + 4, 0, z0 + 4, "moss_block"); b.ring(x0 - 1, 0, z0 - 1, x0 + 5, z0 + 5, "polished_andesite"); b.set(x0 + 2, 0, z0 + 2, "water", level="0")
        for x in range(x0, x0 + 5):
            for z in range(z0, z0 + 5):
                if (x, z) != (x0 + 2, z0 + 2) and (x + z) % 2 == 0: b.set(x, 1, z, M + ("spirit_grass", "moon_orchid", "jade_shoot", "fire_lily")[i])
    for x, z in ((0, 0), (16, 0), (0, 14), (16, 14), (6, 14), (10, 14)): b.fill(x, 1, z, x, 3, z, "stripped_cherry_log", axis="y"); b.lantern(x, 4, z, hanging=False)
    b.set(8, 1, 2, M + "alchemy_cauldron"); b.set(7, 1, 1, "composter", level="0"); b.set(9, 1, 1, "barrel", facing="up", open="false")
    return b

def pool():
    b = Build(17, 14, 17, clear=False)
    b.fill(0, 0, 0, 16, 0, 16, ["stone_bricks", "polished_andesite"]); b.fill(0, 1, 0, 16, 13, 16, "air")
    for x in range(17):
        for z in range(17):
            r = math.hypot(x - 8, z - 8)
            if r < 4.4: b.set(x, 0, z, "water", level="0")
            elif r < 5.5: b.set(x, 0, z, "chiseled_stone_bricks" if (x + z) % 3 == 0 else "smooth_quartz")
            elif 6.4 < r < 7.3 and not (z > 8 and abs(x - 8) < 2): b.set(x, 1, z, "stone_brick_slab", type="bottom", waterlogged="false")
    b.set(8, 0, 8, "amethyst_block"); b.set(8, 1, 8, "amethyst_block"); b.set(8, 2, 8, "amethyst_cluster", facing="up", waterlogged="false")
    for x, z in ((6, 6), (10, 7), (9, 11)): b.set(x, 1, z, "lily_pad")
    for x, z in ((2, 2), (14, 2), (2, 14), (14, 14)): b.fill(x, 1, z, x, 6, z, OWN.pillar, axis="y"); b.set(x, 1, z, "chiseled_stone_bricks")
    b.ring(2, 7, 2, 14, 14, "stripped_dark_oak_log", axis="x"); b.roof(0, 8, 0, 16, 16, M + "gray_tile", layers=4)
    b.ring(3, 11, 3, 13, 13, M + "gray_tiles")
    for x in range(4, 13):                                       # open to the sky in the middle
        for z in range(4, 13): [b.set(x, y, z, "air") for y in range(8, 14)]
    return b

def art(item, canvas, shade, save):
    # The banner: a pole with a long cloth
    img, d = canvas(32)
    d.rectangle((0, 0, 31, 31), fill=(150, 30, 38, 255))
    for y in range(32):
        for x in range(16): d.point((x, y), fill=shade((166, 34, 42), 1 + .08 * math.sin(x * 1.3 + y * .4)))
    d.rectangle((0, 0, 15, 1), fill=(226, 184, 84, 255)); d.rectangle((0, 30, 15, 31), fill=(226, 184, 84, 255)); d.line((0, 0, 0, 31), fill=(226, 184, 84, 255)); d.line((15, 0, 15, 31), fill=(226, 184, 84, 255))
    d.ellipse((3, 6, 12, 15), outline=(244, 214, 120, 255)); d.pieslice((3, 6, 12, 15), 90, 270, fill=(244, 214, 120, 255))
    d.line((7, 18, 7, 27), fill=(244, 214, 120, 255)); d.line((4, 20, 11, 20), fill=(244, 214, 120, 255)); d.line((5, 24, 10, 24), fill=(244, 214, 120, 255))
    d.rectangle((16, 0, 23, 31), fill=(74, 48, 34, 255)); d.line((18, 0, 18, 31), fill=(100, 68, 46, 255)); d.rectangle((24, 0, 31, 31), fill=(226, 184, 84, 255)); d.rectangle((24, 16, 31, 31), fill=(110, 112, 122, 255))
    save(img, "textures/block/sect_banner.png")
    def cube(a, b, uv, cloth=False):
        faces = {f: {"texture": "#t", "uv": uv} for f in ("up", "down", "north", "south", "east", "west")}
        if cloth: faces = {"north": {"texture": "#t", "uv": [0, 0, 8, 16]}, "south": {"texture": "#t", "uv": [0, 0, 8, 16]}, **{f: {"texture": "#t", "uv": [0, 0, .5, 16]} for f in ("east", "west", "up", "down")}}
        return {"from": a, "to": b, "faces": faces}
    parts = [cube([4, 0, 4], [12, 3, 12], [12, 8, 16, 16]), cube([7, 3, 7], [9, 32, 9], [8, 0, 12, 16]), cube([-1, 28, 7.4], [17, 29.5, 8.6], [8, 0, 12, 4]), cube([6.5, 31, 6.5], [9.5, 32, 9.5], [12, 0, 16, 8]),
             cube([1, 6, 6.2], [15, 28, 6.9], None, True), cube([1, 6, 9.1], [15, 28, 9.8], None, True)]
    write_json(A + "models/block/sect_banner.json", {"parent": "minecraft:block/block", "textures": {"t": M + "block/sect_banner", "particle": "#t"}, "elements": parts})
    write_json(A + "blockstates/sect_banner.json", {"variants": {"": {"model": M + "block/sect_banner"}}})
    write_json(A + "models/item/sect_banner.json", {"parent": M + "block/sect_banner", "display": {"gui": {"rotation": [15, 25, 0], "translation": [0, -4, 0], "scale": [.5, .5, .5]}, "ground": {"scale": [.4, .4, .4]}, "fixed": {"translation": [0, -5, 0], "scale": [.6, .6, .6]}, "thirdperson_righthand": {"translation": [0, 2, 1], "scale": [.4, .4, .4]}, "firstperson_righthand": {"rotation": [0, 30, 0], "translation": [0, -2, 0], "scale": [.4, .4, .4]}}})
    write_json(D + "recipe/sect_banner.json", {"type": "minecraft:crafting_shaped", "category": "misc", "pattern": ["SGS", "WCW", "SPS"], "key": {"S": {"item": M + "spirit_stone"}, "G": {"item": "minecraft:gold_block"}, "W": {"item": "minecraft:red_wool"}, "C": {"item": M + "beast_core"}, "P": {"tag": "minecraft:logs"}}, "result": {"id": M + "sect_banner", "count": 1}})
    write_json(D + "recipe/handbook.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:book"}, {"item": M + "spirit_grass"}], "result": {"id": M + "handbook", "count": 1}})

def milestones(add):
    """name: (parent, icon, frame, english, german). The code gives those without a trigger."""
    have = lambda *i: {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": list(i)}]}}
    pills = [M + p + "_pill" for p in ("qi_gathering", "healing", "clear_mind", "body_tempering", "spirit_ascent", "raging_blood", "heaven_ward", "marrow_cleansing", "bone_forging")]
    rows = [
        ("first_breath", None, M + "handbook", "task", ("Endless Heavens", "Gather your first Qi: meditate with [V]"), ("Endless Heavens", "Sammle dein erstes Qi: meditiere mit [V]"), None),
        ("qi_awakening", "first_breath", M + "spirit_stone", "task", ("Struck by Heaven", "Survive the tribulation and reach Qi Awakening"), ("Vom Himmel getroffen", "Überlebe die Prüfung und erreiche das Qi-Erwachen"), None),
        ("meridians", "qi_awakening", "minecraft:amethyst_shard", "task", ("Twelve Rivers", "Open all twelve meridians"), ("Zwölf Flüsse", "Öffne alle zwölf Meridiane"), None),
        ("qi_transformation", "meridians", "minecraft:feather", "task", ("Light as a Leaf", "Reach Qi Transformation and run up a wall"), ("Leicht wie ein Blatt", "Erreiche die Qi-Wandlung und lauf eine Wand hoch"), None),
        ("golden_core", "qi_transformation", M + "spirit_sword", "goal", ("A Sun Within", "Form your Golden Core"), ("Eine Sonne im Innern", "Forme deinen goldenen Kern"), None),
        ("heavenly_foundation", "qi_awakening", "minecraft:nether_star", "challenge", ("Without a Flaw", "Earn a Heavenly foundation"), ("Ohne Makel", "Erlange ein himmlisches Fundament"), None),
        ("gate", "golden_core", M + "gate_seal", "goal", ("The Seal Breaks", "Defeat the guardian of the Sealed Gate"), ("Das Siegel bricht", "Besiege den Wächter des versiegelten Tores"), None),
        ("spirit_world", "gate", "minecraft:cherry_sapling", "goal", ("Out of the Well", "Arrive in the Spirit World"), ("Aus dem Brunnen", "Erreiche die Geisterwelt"), None),
        ("nascent_soul", "spirit_world", "minecraft:totem_of_undying", "goal", ("Know Yourself", "Defeat your inner demon and reach Nascent Soul"), ("Erkenne dich selbst", "Besiege deinen inneren Dämon und erreiche die Werdende Seele"), None),
        ("domain_lord", "nascent_soul", "minecraft:beacon", "challenge", ("My World, My Rules", "Become a Domain Lord"), ("Meine Welt, meine Regeln", "Werde Domänenherr"), None),
        ("star_sea", "domain_lord", M + "star_ship", "goal", ("An Ant Among Stars", "Sail to the Star Sea"), ("Ameise unter Sternen", "Fahre ins Sternenmeer"), None),
        ("star_kinds", "star_sea", M + "star_iron", "goal", ("Six Ways to Weigh", "Set foot on every kind of star"), ("Sechsmal gewogen", "Betritt jede Art von Stern"), None),
        ("saint", "star_sea", M + "void_pearl", "challenge", ("Here and There", "Become a Saint"), ("Hier und Dort", "Erreiche die siebte Stufe"), None),
        ("open_heaven", "saint", "minecraft:sunflower", "goal", ("Somebody Else's Sky", "Sail to where the stars end"), ("Der Himmel der anderen", "Fahre dorthin, wo die Sterne enden"), None),
        ("all_laws", "open_heaven", M + "law_stone", "challenge", ("Four Different Answers", "Be given all four laws of Open Heaven"), ("Vier verschiedene Antworten", "Erhalte alle vier Gesetze des Offenen Himmels"), None),
        ("world_creator", "open_heaven", M + "world_cradle", "challenge", ("Let There Be", "Make a world and hold it together"), ("Es werde", "Erschaffe eine Welt und halte sie zusammen"), None),
        ("world_grown", "world_creator", "minecraft:cherry_sapling", "challenge", ("Room for Everybody", "Let your world grow as large as it can"), ("Platz für alle", "Lass deine Welt so groß werden, wie sie kann"), None),
        ("dragon", "spirit_world", "minecraft:dragon_head", "challenge", ("It Cares Now", "Defeat the Azure Sky Dragon"), ("Jetzt kümmert es ihn", "Besiege den Azurnen Himmelsdrachen"), None),
        ("sect", "first_breath", M + "sect_letter", "task", ("Sweep the Courtyard", "Pass a trial and join a sect"), ("Feg den Hof", "Bestehe eine Prüfung und tritt einer Sekte bei"), None),
        ("core_disciple", "sect", "minecraft:golden_helmet", "goal", ("Known by Name", "Become a Core Disciple"), ("Man kennt deinen Namen", "Werde Kernschüler"), None),
        ("sect_leader", "core_disciple", M + "sect_banner", "challenge", ("The Highest Chair", "Become the leader of a sect"), ("Der höchste Stuhl", "Übernimm die Leitung einer Sekte"), None),
        ("treasure_found", "first_breath", M + "void_shard", "goal", ("A Hand into Nothing", "Find a treasure behind a hidden array"), ("Ein Griff ins Nichts", "Finde einen Schatz hinter einer verborgenen Formation"), None),
        ("small_world", "treasure_found", "minecraft:cherry_leaves", "goal", ("Folded Like a Letter", "Enter a small world"), ("Gefaltet wie ein Brief", "Betritt eine kleine Welt"), None),
        ("divine_beast", "small_world", M + "vermilion_feather", "challenge", ("It Opened Its Eyes", "Defeat a divine beast"), ("Es öffnete die Augen", "Besiege eine göttliche Bestie"), None),
        ("tested", "first_breath", M + "testing_stone", "task", ("What Heaven Gave", "Lay your hand on a testing stone"), ("Was der Himmel gab", "Lege die Hand auf einen Prüfstein"), None),
        ("constitution", "tested", M + "bone_forging_pill", "goal", ("More Than Flesh", "Awaken a special constitution"), ("Mehr als Fleisch", "Erwecke eine besondere Konstitution"), None),
        ("proved", "tested", "minecraft:rooted_dirt", "challenge", ("Waste, They Said", "Beat a sect's best disciple with a Waste root"), ("Abfall, sagten sie", "Besiege mit einer Abfallwurzel den besten Schüler einer Sekte"), None),
        ("heaven_root", "tested", M + "soul_lotus", "challenge", ("The Stone Forgets to Stop", "Own a Heaven root"), ("Der Stein hört nicht auf", "Besitze eine Himmelswurzel"), None),
        ("own_sect", "first_breath", M + "sect_banner", "goal", ("Raise the Banner", "Found or join a sect of your own"), ("Hisse das Banner", "Gründe eine eigene Sekte oder tritt einer bei"), None),
        ("great_sect", "own_sect", "minecraft:gold_block", "challenge", ("Known Under Heaven", "Bring your own sect to level 5"), ("Unter dem Himmel bekannt", "Bringe deine eigene Sekte auf Stufe 5"), None),
        ("pill", "first_breath", M + "healing_pill", "task", ("Trust the Cauldron", "Get hold of a pill"), ("Vertrau dem Kessel", "Nimm eine Pille in Besitz"), have(*pills)),
        ("weapon", "first_breath", M + "spirit_spear", "task", ("It Knows Your Hand", "Get hold of a spirit weapon"), ("Sie kennt deine Hand", "Nimm eine Geistwaffe in Besitz"), have(*(M + "spirit_" + k for k in ("sword", "spear", "fan", "saber", "glaive", "dagger", "hammer", "staff", "flute")))),
        ("robe", "weapon", M + "tide_chestplate", "task", ("Dressed for Heaven", "Get hold of a piece of spirit armor"), ("Für den Himmel gekleidet", "Nimm ein Teil einer Geistrüstung in Besitz"), have(*(M + s + "_" + k for s in ("cloud", "tide", "mountain") for k in ("helmet", "chestplate", "leggings", "boots")))),
        ("array", "first_breath", M + "gathering_array", "task", ("The First Line", "Finish a figure at an array table"), ("Die erste Linie", "Vollende am Formationstisch eine Figur"), None),
        ("portal", "array", M + "teleport_array", "goal", ("One Step, a Thousand Li", "Travel with a teleportation array"), ("Ein Schritt, tausend Li", "Reise mit einer Teleportformation"), None),
        ("city_job", "first_breath", M + "parcel", "task", ("Somebody Has to Do It", "Do a job for the people of a town"), ("Jemand muss es ja tun", "Erledige eine Arbeit für die Leute einer Stadt"), None),
        ("festival", "city_job", M + "sky_lantern", "task", ("Too Much Soup", "Win a prize at a festival"), ("Zu viel Suppe", "Gewinne einen Preis auf einem Fest"), None),
        ("own_house", "city_job", M + "house_plaque", "goal", ("A Gate to Shut", "Buy a house in a city"), ("Ein Tor zum Zumachen", "Kaufe ein Haus in einer Stadt"), None),
        ("honoured", "own_house", M + "notice_board", "challenge", ("Carved into the Gate", "Become an honorary citizen"), ("Ins Tor gemeißelt", "Erlange die Ehrenbürgerschaft"), None),
        ("clan_friend", "city_job", M + "shen_emblem", "task", ("A Bowl Is Set for You", "Become a friend of a great family"), ("Ein Platz am Tisch", "Befreunde dich mit einem der großen Häuser"), None),
        ("clan_kin", "clan_friend", M + "ancestor_tablets", "challenge", ("Written into the Book", "Be counted among the kin of a great family"), ("Im Familienbuch", "Werde in einem der großen Häuser zur Familie gezählt"), None),
        ("heir_beaten", "city_job", M + "clan_banner", "task", ("Do You Know Who My Father Is?", "Defeat the heir of a great family"), ("Weißt du, wer mein Vater ist?", "Besiege jemanden, der ein großes Haus erben wird"), None),
        ("heir_friend", "heir_beaten", M + "tea_table", "goal", ("This Is Not an Apology", "Turn a rival into a friend"), ("Das ist keine Entschuldigung", "Mach aus einem Streit eine Freundschaft"), None),
        ("hidden_entered", "qi_awakening", M + "trial_stone_heart", "task", ("Not Your Sky", "Enter a secret realm"), ("Nicht dein Himmel", "Betritt ein geheimes Reich"), None),
        ("hidden_heart", "hidden_entered", M + "realm_heart", "goal", ("Only One Thing", "Take a treasure from the heart of a secret realm"), ("Nur eines", "Nimm einen Schatz aus dem Herzen eines geheimen Reiches"), None),
        ("hidden_all", "hidden_heart", M + "star_marrow", "challenge", ("Four Other Skies", "Open the hearts of all four secret realms"), ("Vier andere Himmel", "Öffne die Herzen aller vier geheimen Reiche"), None),
        ("traveller", "first_breath", M + "milestone", "task", ("Well Met", "Talk to somebody on the way"), ("Sei gegrüßt", "Sprich unterwegs mit jemandem"), None),
        ("fireside", "traveller", "minecraft:campfire", "task", ("A Circle of Light", "Sit by a stranger's fire"), ("Ein Kreis aus Licht", "Setz dich an ein fremdes Feuer"), None),
        ("road_duel", "traveller", "minecraft:iron_sword", "task", ("Exchanging Pointers", "Win a friendly fight on the road"), ("Unter Kundigen", "Gewinne unterwegs einen freundschaftlichen Kampf"), None),
        ("escort", "city_job", "minecraft:lead", "goal", ("Every Single Bale", "Bring a caravan safely to its town"), ("Jeder einzelne Ballen", "Bringe eine Karawane sicher in ihre Stadt"), None),
        ("met_master", "traveller", M + "tea_table", "goal", ("One of the Ten", "Meet a great cultivator"), ("Eine Person von den Zehn", "Triff eine große Berühmtheit"), None),
        ("among_the_ten", "met_master", "minecraft:nether_star", "challenge", ("It Is Windy Up There", "Take the place of a great cultivator"), ("Es ist windig dort oben", "Nimm einen der zehn großen Plätze ein"), None),
        ("companion", "first_breath", M + "beast_whistle", "goal", ("It Chose You", "Win the trust of a spirit beast"), ("Es hat dich gewählt", "Gewinne das Vertrauen einer Geistbestie"), None),
        ("ride", "companion", "minecraft:saddle", "task", ("No Saddle Needed", "Ride on the back of your beast"), ("Kein Sattel nötig", "Reite auf dem Rücken deiner Bestie"), None),
        ("companion_grown", "companion", M + "beast_core", "goal", ("Side by Side", "Be there when your beast reaches a new realm"), ("Seite an Seite", "Sei dabei, wenn deine Bestie ein neues Reich erreicht"), None),
        ("tide", "companion", "minecraft:goat_horn", "challenge", ("Like a Rock", "Stop a beast tide"), ("Wie ein Fels", "Halte eine Bestienflut auf"), None),
        ("old_herbs", "pill", M + "purple_lingzhi", "goal", ("Worth the Wait", "Brew pills from old herbs"), ("Das Warten wert", "Braue Pillen aus alten Kräutern"), None),
        ("bath", "pill", M + "bath_tub", "task", ("Soup of the Day", "Sit in a medicinal bath"), ("Suppe des Tages", "Sitz in einem medizinischen Bad"), None),
        ("vein", "qi_awakening", M + "vein_stone", "goal", ("This Is My Spot", "Hold a spirit vein of your own"), ("Das ist mein Platz", "Halte eine eigene Geistader"), None),
        ("disciple", "qi_awakening", M + "jade_slip", "goal", ("I Count Badly", "Become the disciple of a great cultivator"), ("Ich zähle schlecht", "Lerne bei einer der großen Berühmtheiten"), None),
        ("master_saved", "disciple", "minecraft:shield", "goal", ("Do Not Come", "Come anyway"), ("Komm nicht", "Komm trotzdem"), None),
        ("taught", "disciple", "minecraft:writable_book", "challenge", ("What Do You Fight For?", "Finish all nine lessons"), ("Wofür kämpfst du?", "Schließe alle neun Lektionen ab"), None),
        ("intent", "qi_transformation", "minecraft:heart_of_the_sea", "goal", ("What Stands Behind It", "Find your intent"), ("Was dahinter steht", "Finde deine Absicht"), None),
        ("intent_deep", "intent", "minecraft:nautilus_shell", "challenge", ("No Longer a Technique", "Embody your intent"), ("Keine Technik mehr", "Verkörpere deine Absicht"), None),
        ("demon_laid", "qi_awakening", "minecraft:soul_lantern", "goal", ("It Sits Down Beside You", "Lay a memory to rest during a breakthrough"), ("Es setzt sich neben dich", "Bring bei einem Durchbruch eine Erinnerung zur Ruhe"), None),
        ("badge", "city_job", M + "smithing_badge", "task", ("Three Heads Nod", "Pass an exam of the guilds"), ("Drei Köpfe nicken", "Bestehe eine Prüfung der Gilden"), None),
        ("badge_best", "badge", M + "arrays_badge", "challenge", ("Who Examines the Examiners?", "Pass the highest exam of a guild"), ("Wer prüft die Prüfenden?", "Bestehe die höchste Prüfung einer Gilde"), None),
        ("rift", "qi_transformation", M + "void_shard", "challenge", ("Between the Worlds", "Find your way out of broken space"), ("Zwischen den Welten", "Finde den Weg aus dem zerbrochenen Raum"), None),
        ("manual", "first_breath", M + "cultivation_manual", "task", ("A Better Path", "Find a cultivation manual"), ("Ein besserer Weg", "Finde eine Kultivierungsschrift"), have(M + "cultivation_manual")),
    ]
    for name, parent, icon, frame, en, de, trigger in rows:
        add("path.endlessheavens.", {name: (en[0], de[0]), name + ".text": (en[1], de[1])})
        display = {"icon": {"id": icon}, "title": {"translate": f"path.endlessheavens.{name}"}, "description": {"translate": f"path.endlessheavens.{name}.text"}, "frame": frame, "show_toast": parent is not None, "announce_to_chat": frame != "task"}
        if not parent: display["background"] = "minecraft:textures/block/deepslate_tiles.png"
        write_json(D + f"advancement/path/{name}.json", {**({"parent": M + "path/" + parent} if parent else {}), "display": display, "criteria": {"reached": trigger or {"trigger": "minecraft:impossible"}}})

def run(item, canvas, shade, save):
    for n, f in (("quarters", quarters), ("training", training), ("library", books), ("garden", garden), ("pool", pool)): f().save(D + f"structure/own_{n}.nbt")
    art(item, canvas, shade, save)

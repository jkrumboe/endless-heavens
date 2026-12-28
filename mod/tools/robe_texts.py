"""Names and texts of the armor, its recipes and tags."""
from common import *

M = "endlessheavens."
SETS = {"cloud": ("Drifting Cloud", "ziehenden Wolke", {"helmet": ("Crown", "Krone der"), "chestplate": ("Robe", "Robe der"), "leggings": ("Skirt", "Rock der"), "boots": ("Shoes", "Schuhe der")}),
        "tide": ("Tidescale", "Gezeitenschuppen", {"helmet": ("Helmet", "Helm der"), "chestplate": ("Coat", "Panzer der"), "leggings": ("Tassets", "Beinschutz der"), "boots": ("Boots", "Stiefel der")}),
        "mountain": ("Unmoved Mountain", "unbewegten Berges", {"helmet": ("Helm", "Helm des"), "chestplate": ("Bulwark", "Bollwerk des"), "leggings": ("Greaves", "Beinplatten des"), "boots": ("Treads", "Stiefel des")})}
TREASURES = {
    "cloud_treading_mantle": (("Cloud-Treading Mantle", "Mantel des Wolkengängers"), ("Its first owner walked off a cliff in it, and was late for dinner.", "Wer ihn als Erstes trug, trat damit von einer Klippe und kam zu spät zum Essen."), ("Quick steps", "Schnelle Schritte")),
    "veil_of_nights": (("Veil of a Thousand Nights", "Schleier der tausend Nächte"), ("Nobody remembers who wove it. Somebody made sure of that.", "Niemand weiß mehr, wer ihn gewebt hat. Dafür hat jemand gesorgt."), ("Quick and quiet when sneaking", "Schnell und leise beim Schleichen")),
    "moonblood_cuirass": (("Moonblood Cuirass", "Mondblut-Harnisch"), ("On clear nights it is warm, as if somebody had just taken it off.", "In klaren Nächten ist er warm, als hätte ihn gerade jemand abgelegt."), ("Harder blows", "Härtere Schläge")),
    "mountain_heart_plate": (("Heart-of-the-Mountain Plate", "Panzer aus dem Herzen des Berges"), ("It was not forged. Somebody asked the mountain, and waited.", "Er wurde nicht geschmiedet. Jemand hat den Berg gefragt und gewartet."), ("More life", "Mehr Leben")),
    "evergreen_vestment": (("Evergreen Vestment", "Immergrünes Gewand"), ("It has to be watered. It says so itself.", "Man muss es gießen. Das sagt es selbst."), ("Wounds close by themselves", "Wunden schließen sich von selbst")),
    "ninth_dawn_robe": (("Robe of the Ninth Dawn", "Robe der neunten Dämmerung"), ("Eight suns were cut from this cloth. This is what was left.", "Aus diesem Stoff wurden acht Sonnen geschnitten. Das hier blieb übrig."), ("Techniques burn brighter", "Techniken brennen heller"))}
GUARD = {"helmet": ("Helmet", "Helm"), "chestplate": ("Coat", "Panzer"), "leggings": ("Tassets", "Beinschutz"), "boots": ("Boots", "Stiefel")}

def run(add):
    for s, (en, de, pieces) in SETS.items(): add("item." + M, {f"{s}_{k}": (f"{en} {a}", f"{b} {de}") for k, (a, b) in pieces.items()})
    for n, (name, text, gift) in TREASURES.items(): add("item." + M, {n: name, n + ".text": text, n + ".gift": gift})
    add("item." + M, {"iron_guard_" + k: (f"Guard's {a}", f"{b} der Stadtwache") for k, (a, b) in GUARD.items()})
    add("robe." + M, {"cloud": ("Light. Techniques flow through it.", "Leicht. Techniken fließen hindurch."), "cloud.full": ("All four: stronger techniques, and you fall softly.", "Alle vier: stärkere Techniken, und du fällst sanft."),
        "tide": ("Balanced, and sharp at every edge.", "Ausgewogen und an jeder Kante scharf."), "tide.full": ("All four: whoever strikes you cuts themselves.", "Alle vier: Wer dich schlägt, schneidet sich selbst."),
        "mountain": ("Heavy. Blows hardly move you.", "Schwer. Schläge bewegen dich kaum."), "mountain.full": ("All four: every blow is weaker by an eighth.", "Alle vier: Jeder Schlag ist um ein Achtel schwächer.")})
    add("tooltip." + M, {"robe_level": ("Level %s / %s", "Stufe %s / %s")})
    add(f"guide.{M}58.", {"title": ("Spirit Armor", "Geistrüstung"), "text": ("A spirit forge also makes armor. Drifting Cloud is light and helps techniques, Tidescale cuts whoever strikes it, Unmoved Mountain is heavy. All four pieces together do more.\nArmor has qualities and grades like weapons and never breaks. It learns from your victories while you wear it. Hold a ripe piece at the forge to raise its grade.\nFrom Earth Grade on, light flows over weapons and armor. At Heaven Grade arrays turn around the blade, and behind the back of whoever wears a whole set. Every great sect also has a robe that is one of a kind.",
        "In der Geistschmiede entstehen auch Rüstungen. Die ziehende Wolke ist leicht und hilft Techniken, die Gezeitenschuppen schneiden jeden, der zuschlägt, der unbewegte Berg ist schwer. Alle vier Teile zusammen können mehr.\nRüstungen haben Qualitäten und Stufen wie Waffen und zerbrechen nie. Sie lernen aus deinen Siegen, solange du sie trägst. Halte ein reifes Teil an der Schmiede in der Hand, um es zu erhöhen.\nAb der Erdstufe fließt Licht über Waffen und Rüstungen. Auf der Himmelsstufe drehen sich Formationen um Klingen und hinter jedem ganzen Satz. Jede große Sekte hat ein einzigartiges Gewand.")})

def data():
    slots = {"helmet": "head_armor", "chestplate": "chest_armor", "leggings": "leg_armor", "boots": "foot_armor"}; I = "endlessheavens:"
    for k, tag in slots.items(): write_json(D.replace("endlessheavens", "minecraft") + f"tags/item/{tag}.json", {"values": [I + f"{s}_{k}" for s in (*SETS, "iron_guard")] + ([I + n for n in TREASURES] if k == "chestplate" else [])})
    for k, p in {"helmet": ["III", "L L"], "chestplate": ["I I", "LIL", "III"], "leggings": ["ILI", "I I", "I I"], "boots": ["I I", "L L"]}.items():
        write_json(D + f"recipe/iron_guard_{k}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": p, "key": {"I": {"item": "minecraft:iron_ingot"}, "L": {"item": "minecraft:leather"}}, "result": {"id": I + f"iron_guard_{k}", "count": 1}})

"""All texts of the mod as key: (English, German). Run gen_assets.py to write the language files."""
T = {}

def add(prefix, table):
    for k, v in table.items():
        T[prefix + k] = v if isinstance(v, tuple) else (v, v)

M = "endlessheavens."
add("entity." + M, {"rogue_cultivator": ("Rogue Cultivator", "Abtrünniger Kultivator"), "meditation_seat": "Meditation"})
add("item." + M, {"rogue_cultivator_spawn_egg": ("Rogue Cultivator Spawn Egg", "Abtrünniger-Kultivator-Spawn-Ei"),
    "cultivation_manual": ("Cultivation Manual", "Kultivierungsschrift")})
T["itemGroup.endlessheavens"] = ("Endless Heavens",) * 2
T["key.categories.endlessheavens"] = ("Endless Heavens",) * 2
add("key." + M, {"meditate": ("Meditate", "Meditieren"), "technique1": ("Technique 1", "Technik 1"), "technique2": ("Technique 2", "Technik 2"),
    "technique3": ("Technique 3", "Technik 3"), "technique4": ("Technique 4", "Technik 4"), "movement": ("Movement Skill", "Bewegungstechnik"), "guard": ("Guard / Parry", "Blocken / Parieren"),
    "breakthrough": ("Attempt Breakthrough", "Durchbruch versuchen"), "screen": ("Cultivation Screen", "Kultivierungsmenü")})
add("realm." + M, {"body_tempering": ("Body Tempering", "Körperstählung"), "qi_awakening": ("Qi Awakening", "Qi-Erwachen"),
    "qi_transformation": ("Qi Transformation", "Qi-Wandlung")})
add("stage." + M, {"0": "%s I", "1": "%s II", "2": "%s III"})
add("density." + M, {"0": ("Thin", "Dünn"), "1": ("Normal", "Normal"), "2": ("Rich", "Reich"), "3": ("Dense", "Dicht"), "4": ("Overflowing", "Überströmend")})
add("stat." + M, {"health": ("%s Health", "%s Leben"), "attack": ("%s Attack", "%s Angriff"), "speed": ("%s Speed", "%s Tempo"),
    "armor": ("%s Toughness", "%s Zähigkeit"), "max_qi": ("%s Maximum Qi", "%s Maximales Qi"), "qi_regen": ("%s Qi Recovery", "%s Qi-Erholung"),
    "technique_damage": ("%s Technique Damage", "%s Technikschaden"), "cooldown": ("%s Faster Techniques", "%s Schnellere Techniken"),
    "cultivation": ("%s Cultivation Speed", "%s Kultivierungstempo"), "body_gain": ("%s Body Training", "%s Körpertraining"),
    "insight_gain": ("%s Insight Gain", "%s Einsicht"), "calm": ("%s Calm Mind", "%s Ruhiger Geist")})
add("meridian." + M, {"crown": ("Crown Gate", "Scheiteltor"), "throat": ("Throat Vessel", "Kehlgefäß"), "heart": ("Heart Meridian", "Herzmeridian"),
    "lung": ("Lung Meridian", "Lungenmeridian"), "liver": ("Liver Meridian", "Lebermeridian"), "spleen": ("Spleen Meridian", "Milzmeridian"),
    "dantian": ("Dantian", "Dantian"), "right_arm": ("Right Arm Vessel", "Rechtes Armgefäß"), "left_arm": ("Left Arm Vessel", "Linkes Armgefäß"),
    "kidney": ("Kidney Meridian", "Nierenmeridian"), "right_leg": ("Right Leg Vessel", "Rechtes Beingefäß"), "left_leg": ("Left Leg Vessel", "Linkes Beingefäß")})
add("root." + M, {"none": ("None", "Keine"), "fire": ("Fire", "Feuer"), "water": ("Water", "Wasser"), "wood": ("Wood", "Holz"), "metal": ("Metal", "Metall"),
    "earth": ("Earth", "Erde"), "lightning": ("Lightning", "Blitz"), "ice": ("Ice", "Eis"), "shadow": ("Shadow", "Schatten")})
add("grade." + M, {"mortal": ("Mortal", "Sterblich"), "earth": ("Earth", "Erde"), "heaven": ("Heaven", "Himmel"), "divine": ("Divine", "Göttlich")})
add("foundation." + M, {"flawed": ("Flawed", "Fehlerhaft"), "solid": ("Solid", "Solide"), "perfect": ("Perfect", "Perfekt"), "heavenly": ("Heavenly", "Himmlisch")})
add("manual." + M, {"breathing_basics": ("Breathing Basics", "Atemgrundlagen"), "flowing_river": ("Flowing River Art", "Kunst des fließenden Flusses"),
    "blazing_sun": ("Blazing Sun Art", "Kunst der lodernden Sonne"), "crimson_battle": ("Crimson Battle Art", "Purpurne Kampfkunst"),
    "stone_body": ("Stone Body Art", "Steinkörperkunst"), "heaven_swallowing": ("Heaven Swallowing Scripture", "Himmelsverschlinger-Schrift"),
    "nine_phoenix": ("Nine Phoenix Scripture", "Schrift der neun Phönixe")})
add("tooltip." + M, {"manual": ("Right-click to follow this art", "Rechtsklick, um dieser Kunst zu folgen"), "grade": ("Grade: %s", "Rang: %s"),
    "combat_progress": ("%s times the progress from fights", "%s-facher Fortschritt durch Kämpfe"),
    "stable": ("Better foundations", "Bessere Fundamente"), "unstable": ("Worse foundations", "Schlechtere Fundamente")})
add("hud." + M, {"qi": "Qi %s / %s", "progress": ("Progress %s%%", "Fortschritt %s%%"), "bottleneck": ("Bottleneck", "Engpass"), "density": ("Qi here: %s", "Qi hier: %s")})
add("message." + M, {
    "welcome": ("You feel a faint warmth in your body: Qi. Press [%s] to meditate, [%s] to strike with your palm and [%s] to look within yourself.",
        "Du spürst eine schwache Wärme in dir: Qi. Drücke [%s] zum Meditieren, [%s] für einen Handflächenschlag und [%s], um in dich hineinzublicken."),
    "cannot_meditate": ("You need to stand calmly on solid ground to meditate", "Zum Meditieren musst du ruhig auf festem Boden stehen"),
    "meditation_broken": ("Your meditation was broken! Your Qi is in turmoil", "Deine Meditation wurde unterbrochen! Dein Qi ist in Aufruhr"),
    "not_enough_qi": ("Not enough Qi", "Nicht genug Qi"),
    "advanced": ("You have reached %s!", "Du hast %s erreicht!"),
    "bottleneck": ("You have reached a bottleneck. Press [%2$s] to see what you still need, then [%1$s] under the open sky to face the heavenly tribulation.",
        "Du hast einen Engpass erreicht. Mit [%2$s] siehst du, was dir noch fehlt. Drücke dann unter freiem Himmel [%1$s], um dich der Himmelsprüfung zu stellen."),
    "ready": ("You are ready. Face the tribulation under the open sky.", "Du bist bereit. Stelle dich unter freiem Himmel der Prüfung."),
    "not_ready": ("Keep cultivating to complete this stage", "Kultiviere weiter, um diese Stufe zu vollenden"),
    "need_body": ("Your body is too weak. Fight to harden it", "Dein Körper ist zu schwach. Kämpfe, um ihn zu stählen"),
    "need_insight": ("You lack insight. Explore new lands and defeat strong enemies", "Dir fehlt Einsicht. Erkunde neue Länder und besiege starke Gegner"),
    "need_meridians": ("All twelve meridians must be open", "Alle zwölf Meridiane müssen geöffnet sein"),
    "need_full_qi": ("Your Qi must be full to attempt a breakthrough", "Für einen Durchbruch muss dein Qi voll sein"),
    "need_sky": ("The heavens must see you. Stand under the open sky", "Der Himmel muss dich sehen. Stelle dich unter freien Himmel"),
    "tribulation": ("The heavens notice you. Survive %s lightning strikes!", "Der Himmel bemerkt dich. Überlebe %s Blitzschläge!"),
    "tribulation_failed": ("The tribulation has broken you. Half of your progress is lost.", "Die Himmelsprüfung hat dich gebrochen. Die Hälfte deines Fortschritts ist verloren."),
    "suppressed": ("Your attack barely scratches them. Their realm is above yours!", "Dein Angriff kratzt sie kaum. Ihre Stufe liegt über deiner!"),
    "world_limit": ("You stand at the peak of this world. And yet, far above, something looks down on you as if you were an ant...",
        "Du stehst am Gipfel dieser Welt. Und doch blickt hoch oben etwas auf dich herab, als wärst du eine Ameise ..."),
    "discovery": ("A new land broadens your mind", "Ein neues Land erweitert deinen Geist"),
    "root": ("Your spirit root awakens: %s", "Deine Geistwurzel erwacht: %s"),
    "foundation": ("Your new foundation is %s.", "Dein neues Fundament ist %s."),
    "meridian_realm": ("You must first awaken your Qi", "Du musst zuerst dein Qi erwecken"),
    "meridian_insight": ("You do not have enough insight for this meridian", "Dir fehlt die Einsicht für diesen Meridian"),
    "manual_known": ("You already follow this art", "Du folgst dieser Kunst bereits"),
    "manual_learned": ("You now follow the %s.", "Du folgst nun: %s."),
    "backlash": ("Qi deviation! Your energy tears through your own body.", "Qi-Abweichung! Deine Energie reißt durch deinen eigenen Körper."),
    "deviation_warning": ("Your Qi is unstable. Meditate in peace", "Dein Qi ist instabil. Meditiere in Ruhe"),
    "realm.1": ("You can now sense Qi itself. Pillars of light mark hidden spirit veins, and your meridians can be opened.",
        "Du kannst nun das Qi selbst spüren. Lichtsäulen zeigen verborgene Geistadern, und deine Meridiane lassen sich öffnen."),
    "realm.2": ("Your Qi changes its nature. Few in this land have come this far.", "Dein Qi verändert sein Wesen. Nur wenige in diesem Land sind so weit gekommen."),
})
add("screen." + M, {"title": ("Cultivation", "Kultivierung"), "tab.overview": ("Overview", "Übersicht"), "tab.meridians": ("Meridians", "Meridiane"), "tab.guide": ("Guide", "Hilfe"),
    "breakthrough": ("Attempt breakthrough", "Durchbruch versuchen"), "qi": "Qi", "progress": ("Progress", "Fortschritt"), "body": ("Body", "Körper"),
    "insight": ("Insight", "Einsicht"), "deviation": ("Deviation", "Abweichung"), "root": ("Spirit root", "Geistwurzel"), "root_unknown": ("Not yet awakened", "Noch nicht erwacht"),
    "manual": ("Cultivation art", "Kultivierungskunst"), "density": ("Qi here", "Qi an diesem Ort"), "foundation": ("Foundations", "Fundamente"), "none_yet": ("None yet", "Noch keine"),
    "opened": ("Open: %s of %s", "Offen: %s von %s"), "meridians_locked": ("Reach Qi Awakening to sense your meridians.", "Erreiche Qi-Erwachen, um deine Meridiane zu spüren."),
    "select_meridian": ("Choose a point on the body. All twelve must be open before you can enter Qi Transformation.", "Wähle einen Punkt am Körper. Alle zwölf müssen offen sein, bevor du Qi-Wandlung erreichen kannst."),
    "cost_qi": ("Costs %s Qi", "Kostet %s Qi"), "needs_insight": ("Needs %s Insight", "Benötigt %s Einsicht"), "choice_permanent": ("Choose one effect. The choice is permanent.", "Wähle eine Wirkung. Die Wahl ist endgültig."),
    "help.qi": ("Energy for techniques. Recovers on its own, and much faster while meditating.", "Energie für Techniken. Erholt sich von selbst, beim Meditieren viel schneller."),
    "help.progress": ("Fills by meditating and by defeating enemies. Places with dense Qi are faster.", "Füllt sich durch Meditation und besiegte Gegner. Orte mit dichtem Qi sind schneller."),
    "help.body": ("Grows when you take and deal blows. Adds health.", "Wächst, wenn du Schläge einsteckst und austeilst. Gibt Leben."),
    "help.insight": ("Grows by discovering new lands and defeating enemies of your realm or above.", "Wächst durch neue Länder und Gegner deiner Stufe oder höher."),
    "help.deviation": ("Turmoil in your Qi. Broken meditation raises it, calm meditation lowers it. Above 60 it becomes dangerous.", "Aufruhr in deinem Qi. Unterbrochene Meditation erhöht sie, ruhige senkt sie. Ab 60 wird es gefährlich.")})
add("technique." + M, {
    "qi_palm": ("Qi Palm", "Qi-Handfläche"), "qi_palm.text": ("A blast of Qi that throws back everything in front of you.", "Ein Qi-Stoß, der alles vor dir zurückwirft."),
    "flash_step": ("Flash Step", "Blitzschritt"), "flash_step.text": ("Dash in the direction you move. Nothing can hit you for a moment.", "Ein Sprint in deine Laufrichtung. Für einen Moment trifft dich nichts."),
    "sword_wave": ("Sword Wave", "Schwertwelle"), "sword_wave.text": ("A flying crescent that cuts through several enemies.", "Eine fliegende Sichel, die durch mehrere Gegner schneidet."),
    "iron_body": ("Iron Body", "Eisenkörper"), "iron_body.text": ("Qi hardens your skin. You take much less damage for a while.", "Qi härtet deine Haut. Du nimmst eine Zeit lang viel weniger Schaden."),
    "dragon_uppercut": ("Dragon Uppercut", "Drachenaufwärtshaken"), "dragon_uppercut.text": ("A rising blow that launches you and your enemies into the air.", "Ein aufsteigender Schlag, der dich und deine Gegner in die Luft wirft."),
    "needle_rain": ("Needle Rain", "Nadelregen"), "needle_rain.text": ("A storm of hidden needles. Deadly up close.", "Ein Sturm verborgener Nadeln. Aus der Nähe tödlich."),
    "petal_blades": ("Falling Petal Blades", "Fallende Blütenklingen"), "petal_blades.text": ("Petals circle you and cut everything that comes near.", "Blüten kreisen um dich und schneiden alles, was dir nahe kommt."),
    "lions_roar": ("Lion's Roar", "Löwengebrüll"), "lions_roar.text": ("A shout filled with Qi that hurts, slows and weakens all around you.", "Ein Schrei voller Qi, der alle um dich verletzt, verlangsamt und schwächt.")})
add("mastery." + M, {"0": ("Beginner", "Anfänger"), "1": ("Skilled", "Geübt"), "2": ("Perfected", "Vollendet"), "3": ("One With It", "Eins damit")})
add("item." + M, {"technique_scroll": ("Technique Scroll", "Technikrolle"), "technique_scroll.of": ("Scroll: %s", "Rolle: %s")})
add("tooltip." + M, {"requires": ("Requires %s", "Benötigt %s")})
add("hud." + M, {"guard": ("Guard", "Deckung")})
add("message." + M, {"technique_realm": ("Your realm is too low for this technique", "Deine Stufe ist zu niedrig für diese Technik"), "technique_known": ("You already know this technique", "Du kennst diese Technik bereits"),
    "technique_learned": ("You have learned %s!", "Du hast %s erlernt!"), "mastery": ("%s: you are now %s.", "%s: Du bist jetzt %s."), "guard_broken": ("Your guard breaks! Not enough Qi", "Deine Deckung bricht! Nicht genug Qi")})
add("screen." + M, {"tab.techniques": ("Techniques", "Techniken"), "technique_cost": ("%s Qi, every %s s", "%s Qi, alle %s s"), "technique_damage": ("Damage: %s", "Schaden: %s"),
    "technique_unknown": ("You have not learned this. Look for scrolls. Requires %s.", "Noch nicht erlernt. Suche nach Rollen. Benötigt %s."), "assign": ("Put on key:", "Auf Taste legen:")})
add("generator." + M, {"jianghu": ("Jianghu", "Jianghu")})
add("biome." + M, {"cloud_pillars": ("Cloud Pillar Mountains", "Wolkensäulenberge"), "bamboo_sea": ("Bamboo Sea", "Bambusmeer"), "plum_valley": ("Plum Blossom Valley", "Pflaumenblütental"),
    "jade_lakes": ("Jade Lakes", "Jadeseen"), "ashen_wasteland": ("Ashen Wasteland", "Aschenödland"), "blood_marsh": ("Blood Marsh", "Blutsumpf")})
add("place." + M, {"shrine": ("Forgotten Shrine", "Vergessener Schrein"), "tomb": ("Tomb of a Fallen Master", "Grab eines gefallenen Meisters"), "bandit_fort": ("Bandit Fort", "Banditenfestung"),
    "town": ("Jianghu Town", "Stadt im Jianghu"), "giant_sword": ("Sword of an Unknown Giant", "Schwert eines unbekannten Riesen")})
HERB_NAMES = {"spirit_grass": ("Spirit Grass", "Geistgras"), "moon_orchid": ("Moon Orchid", "Mondorchidee"), "jade_shoot": ("Jade Shoot", "Jadespross"), "cloud_ginseng": ("Cloud Ginseng", "Wolkenginseng"),
    "blood_lotus": ("Blood Lotus", "Blutlotus"), "fire_lily": ("Fire Lily", "Feuerlilie")}
add("block." + M, {**HERB_NAMES, "spirit_stone_ore": ("Spirit Stone Ore", "Geiststeinerz"), "deepslate_spirit_stone_ore": ("Deepslate Spirit Stone Ore", "Tiefenschiefer-Geiststeinerz")})
BEASTS = {"spirit_fox": ("Spirit Fox", "Geistfuchs"), "mist_tiger": ("Mist Tiger", "Nebeltiger"), "ironback_boar": ("Ironback Boar", "Eisenrücken-Eber"), "qilin": ("Qilin", "Qilin")}
add("entity." + M, BEASTS)
add("item." + M, {k + "_spawn_egg": (en + " Spawn Egg", de + "-Spawn-Ei") for k, (en, de) in BEASTS.items()})
add("item." + M, {"spirit_stone": ("Spirit Stone", "Geiststein"), "beast_core": ("Beast Core", "Bestienkern")})
add("tooltip." + M, {"qi": ("Restores %s Qi", "Stellt %s Qi wieder her"), "progress": ("+%s Progress", "+%s Fortschritt"), "deviation": ("+%s Deviation", "+%s Abweichung")})
add("message." + M, {"qi_full": ("Your Qi is already full", "Dein Qi ist bereits voll"), "corrupted": ("Blood Qi seeps into your mind. Do not stay long", "Blut-Qi sickert in deinen Geist. Bleib nicht lange"),
    "new_region": ("A new land broadens your mind", "Ein neues Land erweitert deinen Geist"), "new_place": ("You have discovered this place", "Du hast diesen Ort entdeckt"),
    "qilin_blessing": ("The qilin lowers its head. For a moment you understand the world a little better.", "Das Qilin senkt den Kopf. Für einen Moment verstehst du die Welt ein wenig besser."),
    "qilin_again": ("The qilin enjoys the herb", "Das Qilin genießt das Kraut"), "qilin_killed": ("You have killed a sacred beast. Your heart is in turmoil", "Du hast ein heiliges Wesen getötet. Dein Herz ist in Aufruhr")})
GUIDE = [
    (("The Path", "Der Weg"), ("Every realm has three stages. Fill your progress to move up.\nMeditate where the Qi is dense, or fight: strong enemies teach you more than patience does.",
        "Jede Stufe hat drei Abschnitte. Fülle deinen Fortschritt, um aufzusteigen.\nMeditiere, wo das Qi dicht ist, oder kämpfe: Starke Gegner lehren dich mehr als Geduld.")),
    (("Body, Qi, Insight", "Körper, Qi, Einsicht"), ("A new realm needs more than Qi. Your Body hardens in battle. Your Insight grows when you discover new lands and beat worthy enemies.\nBoth must be at least half full before a breakthrough.",
        "Eine neue Stufe braucht mehr als Qi. Dein Körper stählt sich im Kampf. Deine Einsicht wächst durch neue Länder und würdige Gegner.\nBeide müssen vor einem Durchbruch mindestens halb voll sein.")),
    (("Breakthrough", "Durchbruch"), ("With full Qi and under the open sky, call down the heavenly tribulation and survive it. Wear armour and eat first.\nIf you die, you lose half of your progress.",
        "Rufe mit vollem Qi unter freiem Himmel die Himmelsprüfung herab und überlebe sie. Trage Rüstung und iss vorher.\nStirbst du, verlierst du die Hälfte deines Fortschritts.")),
    (("Foundation", "Fundament"), ("How you break through stays with you forever. Train Body and Insight beyond the minimum, lose little health and keep deviation low for a Perfect or Heavenly foundation.",
        "Wie du durchbrichst, bleibt für immer. Trainiere Körper und Einsicht über das Minimum hinaus, verliere wenig Leben und halte die Abweichung niedrig, um ein perfektes oder himmlisches Fundament zu erhalten.")),
    (("Meridians and Roots", "Meridiane und Wurzeln"), ("In Qi Awakening your spirit root shows its element, and you can open twelve meridians. Each asks you to choose one of two effects.\nYou also begin to see pillars of light: spirit veins, the best places to meditate.",
        "Im Qi-Erwachen zeigt deine Geistwurzel ihr Element, und du kannst zwölf Meridiane öffnen. Bei jedem wählst du eine von zwei Wirkungen.\nAußerdem siehst du Lichtsäulen: Geistadern, die besten Orte zum Meditieren.")),
    (("Fighting", "Kämpfen"), ("Learn techniques from scrolls and put them on your keys in the Techniques tab. Using them well raises your mastery, and the last level changes the technique.\nRaise your guard just before a hit to parry it completely. Flash Step avoids any blow. From Qi Transformation on, sprint to run up walls and across water.",
        "Lerne Techniken aus Rollen und lege sie im Reiter Techniken auf deine Tasten. Übung erhöht deine Meisterschaft, und die letzte Stufe verändert die Technik.\nHebe die Deckung kurz vor einem Treffer, um ihn ganz zu parieren. Der Blitzschritt weicht jedem Schlag aus. Ab Qi-Wandlung läufst du sprintend Wände hoch und über Wasser.")),
    (("The Jianghu", "Das Jianghu"), ("The Jianghu world type holds six regions. Mountains and forests are rich in Qi, the Ashen Wasteland is thin, and the Blood Marsh is dense but poisons the mind.\nTowns, shrines, tombs and bandit forts hide manuals, scrolls and spirit stones. The farther you travel, the stronger those you meet.",
        "Der Welttyp Jianghu hat sechs Regionen. Berge und Wälder sind reich an Qi, das Aschenödland ist karg, und der Blutsumpf ist dicht, vergiftet aber den Geist.\nStädte, Schreine, Gräber und Festungen bergen Schriften, Rollen und Geiststeine. Je weiter du reist, desto stärker sind alle, die du triffst.")),
    (("Spirit Beasts", "Geistbestien"), ("Foxes and boars leave you alone until you strike. Mist tigers hunt you. Their cores hold Qi, but raw power brings deviation.\nShould you ever meet a qilin, offer it a spirit herb.",
        "Füchse und Eber lassen dich in Ruhe, bis du zuschlägst. Nebeltiger jagen dich. Ihre Kerne enthalten Qi, doch rohe Kraft bringt Abweichung.\nTriffst du je ein Qilin, biete ihm ein Geistkraut an.")),
    (("Those Above You", "Die über dir"), ("A higher realm shrugs off your blows. If an enemy's realm shows ???, run.\nRogue cultivators sometimes carry manuals. A better art changes everything.",
        "Eine höhere Stufe spürt deine Schläge kaum. Zeigt ein Gegner ??? als Stufe, dann lauf.\nAbtrünnige Kultivatoren tragen manchmal Schriften bei sich. Eine bessere Kunst ändert alles.")),
]
add("endlessheavens.configuration.", {"title": ("Endless Heavens Settings", "Endless-Heavens-Einstellungen"),
    "section.endlessheavens.server.toml": ("World Settings", "Welteinstellungen"), "section.endlessheavens.server.toml.title": ("World Settings", "Welteinstellungen"),
    "cultivationSpeed": ("Cultivation Speed", "Kultivierungstempo"), "weakerDamageFactor": ("Damage Factor Against Higher Realms", "Schadensfaktor gegen höhere Stufen"),
    "strongerDamageBonus": ("Damage Bonus Against Lower Realms", "Schadensbonus gegen niedrigere Stufen"), "tribulationDamage": ("Tribulation Damage", "Schaden der Himmelsprüfung"),
    "powerfulMobsHaveRealms": ("Powerful Mobs Have Realms", "Starke Kreaturen haben Stufen")})

def finish():
    for i, (title, text) in enumerate(GUIDE):
        T[f"guide.{M}{i}.title"] = title
        T[f"guide.{M}{i}.text"] = text
    return T

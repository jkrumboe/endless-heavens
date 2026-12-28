"""All texts of the mod as key: (English, German). Run gen_assets.py to write the language files."""
import arrays_texts, city_texts, artisan, pastimes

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
    "bottleneck_seated": ("You feel the bottleneck. Press [%s] to face the heavens without standing up", "Du spürst den Engpass. Drücke [%s], um dich im Sitzen dem Himmel zu stellen"),
    "tribulation_seated": ("Stay seated: a calm mind takes 15%% of the force out of the lightning", "Bleib sitzen: Ein ruhiger Geist nimmt den Blitzen 15%% ihrer Kraft"),
    "breath.0": ("There is nothing to see yet but your own breath. In this realm Qi only hardens the body and leaves no trace outside.", "Noch ist nichts zu sehen außer deinem eigenen Atem. Auf dieser Stufe härtet Qi nur den Körper und hinterlässt draußen keine Spur."),
    "breath.1": ("For the first time your Qi reaches beyond your skin. It draws a plain circle on the ground: the border between you and the world.", "Zum ersten Mal reicht dein Qi über deine Haut hinaus. Es zeichnet einen einfachen Kreis auf den Boden: die Grenze zwischen dir und der Welt."),
    "breath.2": ("Twelve open gates give the circle an order. Eight trigrams appear in it: heaven, earth and everything that moves between them.", "Zwölf offene Tore geben dem Kreis eine Ordnung. Acht Trigramme erscheinen darin: Himmel, Erde und alles, was sich zwischen ihnen bewegt."),
    "breath.3": ("Your core never rests, and neither does what it writes. Old characters run around the trigrams. Nobody has taught you them.", "Dein Kern ruht nie, und was er schreibt, auch nicht. Alte Schriftzeichen laufen um die Trigramme. Niemand hat sie dir beigebracht."),
    "breath.4": ("In the middle of the seal a lotus opens. Someone small sits in it and breathes when you breathe.", "In der Mitte des Siegels öffnet sich ein Lotus. Jemand Kleines sitzt darin und atmet, wenn du atmest."),
    "breath.5": ("The seal is no longer below you. The ground has learned it by heart and holds it for you.", "Das Siegel liegt nicht mehr unter dir. Der Boden kennt es auswendig und hält es für dich."),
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
    "select_meridian": ("Choose a point on the body. Every closed one makes the step to Qi Transformation more dangerous.", "Wähle einen Punkt am Körper. Jeder verschlossene macht den Schritt zur Qi-Wandlung gefährlicher."),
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
add("tooltip." + M, {"requires": ("Requires %s", "Benötigt %s"), "scroll": ("Right-click to unroll it", "Rechtsklick zum Aufrollen")})
add("screen." + M, {"scroll_study": ("Study it", "Studieren"), "scroll_close": ("Roll it up", "Zusammenrollen")})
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
# --- Sects ---
add("sect." + M, {"azure_cloud": ("Azure Cloud Sword Sect", "Schwertsekte der Azurwolke"), "thousand_shadows": ("Thousand Shadows Pavilion", "Pavillon der tausend Schatten"), "crimson_moon": ("Crimson Moon Cult", "Kult des Purpurmonds")})
add("place." + M, {"azure_cloud": T["sect.endlessheavens.azure_cloud"], "thousand_shadows": T["sect.endlessheavens.thousand_shadows"], "crimson_moon": T["sect.endlessheavens.crimson_moon"]})
add("rank." + M, {"servant": ("Servant", "Diener"), "outer": ("Outer Disciple", "Äußerer Schüler"), "inner": ("Inner Disciple", "Innerer Schüler"), "core": ("Core Disciple", "Kernschüler")})
add("role." + M, {"disciple": ("Disciple", "Schüler"), "elder": ("Elder", "Ältester"), "master": ("Sect Master", "Sektenmeister")})
add("entity." + M, {"sect_member": ("Sect Disciple", "Sektenschüler"), "wanted": ("Wanted Cultivator", "Gesuchter Kultivator")})
add("item." + M, {"sect_letter": ("Letter of the Jianghu", "Brief des Jianghu")})
add("track." + M, {"hunt": ("Wanted cultivator", "Gesuchter Kultivator")})
add("mission." + M, {"rogues": ("Defeat rogue cultivators", "Besiege Abtrünnige"), "any_beast": ("Defeat spirit beasts", "Besiege Geistbestien"), "beasts": ("Defeat %s", "Besiege %s"),
    "gather": ("Bring %s", "Bringe %s"), "hunt": ("Hunt the wanted cultivator", "Jage den Gesuchten")})
add("technique." + M, {"sword_rain": ("Heavenly Sword Rain", "Himmlischer Schwertregen"), "sword_rain.text": ("Swords of light fall on the place you look at.", "Lichtschwerter fallen auf die Stelle, die du ansiehst."),
    "shadow_step": ("Shadow Step", "Schattenschritt"), "shadow_step.text": ("Vanish, appear behind your target and strike.", "Verschwinde, erscheine hinter deinem Ziel und schlage zu."),
    "blood_palm": ("Blood Palm", "Bluthandfläche"), "blood_palm.text": ("Tears life out of your enemies and heals you.", "Reißt deinen Gegnern Leben heraus und heilt dich.")})
add("manual." + M, {"cloud_sword": ("Cloud Piercing Sword Canon", "Kanon des wolkendurchbohrenden Schwerts"), "formless_shadow": ("Formless Shadow Canon", "Kanon des formlosen Schattens"),
    "crimson_moon": ("Crimson Moon Scripture", "Schrift des Purpurmonds")})
add("message." + M, {"sect_joined": ("You are now a servant of the %s. Everyone starts at the bottom.", "Du bist jetzt Diener: %s. Jeder fängt ganz unten an."), "sect_left": ("You no longer belong to the %s.", "Du gehörst nicht mehr dazu: %s."),
    "contribution": ("+%s Contribution", "+%s Beitrag"), "promoted": ("You have been promoted: %s!", "Du wurdest befördert: %s!"), "mission_done": ("Your mission is complete. Report to an elder.", "Deine Mission ist erfüllt. Melde dich bei einem Ältesten."),
    "hunt_found": ("You feel killing intent. Your target is here!", "Du spürst Mordlust. Dein Ziel ist hier!"), "trial_hunt": ("Hunt down the traitor. The mark on your view shows the way.", "Spüre den Verräter auf. Die Markierung zeigt dir den Weg."),
    "trial_endure": ("Survive three waves. Do not leave this ground.", "Überlebe drei Wellen. Verlasse diesen Boden nicht."), "trial_failed": ("The challenge is over. You may try again.", "Die Prüfung ist vorbei. Du darfst es erneut versuchen."),
    "wave": ("Wave %s of %s", "Welle %s von %s"), "duel_start": ("%s bows and raises their guard. The duel begins!", "%s verbeugt sich und geht in Stellung. Das Duell beginnt!"),
    "duel_won": ("You have won! %s bows to you.", "Du hast gewonnen! %s verbeugt sich vor dir."), "duel_lost": ("%s spares you. You have lost.", "%s verschont dich. Du hast verloren."),
    "tournament_next": ("Round %s of %s! Your next opponent steps forward.", "Runde %s von %s! Dein nächster Gegner tritt vor."), "tournament_won": ("%s has won the tournament of the %s!", "%s hat das Turnier gewonnen: %s!"),
    "elder_retreats": ("%s vanishes in a cloud of mist. This will not be forgotten.", "%s verschwindet im Nebel. Das wird nicht vergessen."), "expelled": ("You have killed one of your own. The %s casts you out!", "Du hast einen der Deinen getötet. Du wirst verstoßen: %s!"),
    "letter": ("A stranger pushes a letter into your hand and disappears into the crowd.", "Ein Fremder drückt dir einen Brief in die Hand und verschwindet.")})
add("screen." + M, {"tab.sect": ("Sect", "Sekte"), "no_sect": ("You are a wandering cultivator. The letter you received shows the way to the great sects.", "Du bist ein wandernder Kultivator. Der Brief, den du erhalten hast, zeigt den Weg zu den großen Sekten."),
    "rank": ("Rank", "Rang"), "contribution": ("Contribution", "Beitrag"), "next_rank": ("Next: %s", "Nächster: %s"), "reputation": ("Reputation", "Ansehen"), "mission": ("Mission", "Mission"), "no_mission": ("None. Ask an elder.", "Keine. Frage einen Ältesten.")})
add("dialogue." + M, {
    "option.leave": ("Farewell.", "Lebt wohl."), "option.back": ("Back", "Zurück"), "option.about": ("Tell me about your sect.", "Erzählt mir von eurer Sekte."), "option.join": ("I want to join.", "Ich möchte beitreten."),
    "option.accept_trial": ("I accept the trial.", "Ich nehme die Prüfung an."), "option.trial_done": ("It is done.", "Es ist vollbracht."), "option.trial_waiting": ("(Not finished: %s)", "(Noch offen: %s)"),
    "option.other_sect": ("(You serve the %s)", "(Du dienst bereits: %s)"), "option.spar": ("Would you spar with me?", "Wollt Ihr mit mir üben?"), "option.mission": ("Is there work for me?", "Gibt es Arbeit für mich?"),
    "option.turn_in": ("My mission is complete. (+%s Contribution)", "Meine Mission ist erfüllt. (+%s Beitrag)"), "option.abandon": ("Give up: %s", "Aufgeben: %s"), "option.library": ("Show me the library.", "Zeigt mir die Bibliothek."),
    "option.promotion": ("I am ready to become: %s", "Ich bin bereit für den Rang: %s"), "option.promotion_contribution": ("%s: needs contribution %s / %s", "%s: braucht Beitrag %s / %s"), "option.promotion_realm": ("%s: needs %s", "%s: braucht %s"),
    "option.stipend": ("I have come for my daily spirit stones.", "Ich komme wegen meiner täglichen Geiststeine."), "option.stipend_taken": ("(Stipend already collected today)", "(Heute schon Geiststeine erhalten)"),
    "option.quit": ("I want to leave the sect.", "Ich möchte die Sekte verlassen."), "option.quit_yes": ("Yes. My path leads elsewhere.", "Ja. Mein Weg führt woanders hin."), "option.mission_reward": ("%s (+%s)", "%s (+%s)"),
    "option.buy": ("%s: %s Contribution", "%s: %s Beitrag"), "option.known": ("%s (known)", "%s (bekannt)"), "option.locked": ("%s (from %s)", "%s (ab %s)"),
    "option.tournament": ("I will fight in the tournament.", "Ich trete im Turnier an."), "option.tournament_wait": ("(Next tournament in %s days)", "(Nächstes Turnier in %s Tagen)"), "option.advice": ("What holds me back, Master?", "Was hält mich zurück, Meister?"),
    "option.seek": ("%s: %s", "%s: %s"), "option.stop_tracking": ("Stop following the mark", "Der Markierung nicht mehr folgen"),
    "unwelcome": ("You dare show your face here? Leave, before I forget my manners.", "Du wagst es, dich hier zu zeigen? Geh, bevor ich meine Manieren vergesse."),
    "azure_cloud.style": ("the righteous sword", "das rechtschaffene Schwert"), "thousand_shadows.style": ("needles and secrets", "Nadeln und Geheimnisse"), "crimson_moon.style": ("blood and quick power", "Blut und schnelle Macht"),
    "azure_cloud.greeting": ("You climbed all those stairs? Good. Welcome to the %s, traveller.", "Du hast all die Stufen erklommen? Gut. Willkommen, Reisender: %s."),
    "azure_cloud.about": ("A sword is honest. It shows who trained and who only talked. We protect the common people and hunt the Crimson Moon wherever it rises. Our founder split a mountain. You are standing on the smaller half.",
        "Ein Schwert ist ehrlich. Es zeigt, wer geübt und wer nur geredet hat. Wir schützen das einfache Volk und jagen den Purpurmond, wo immer er aufgeht. Unser Gründer spaltete einen Berg. Du stehst auf der kleineren Hälfte."),
    "azure_cloud.trial": ("Our trial is simple. Cross blades with one of our disciples. No one will die, but your pride might.", "Unsere Prüfung ist einfach. Kreuze die Klinge mit einem unserer Schüler. Niemand wird sterben, außer vielleicht dein Stolz."),
    "azure_cloud.master": ("The clouds part for those who keep climbing. The tournament ground is open, if your heart is steady.", "Die Wolken teilen sich für die, die weiter steigen. Der Turnierplatz ist offen, wenn dein Herz ruhig ist."),
    "azure_cloud.chat.0": ("Ten thousand cuts a day. My arms have stopped complaining. My legs have not.", "Zehntausend Hiebe am Tag. Meine Arme klagen nicht mehr. Meine Beine schon."),
    "azure_cloud.chat.1": ("They say the elders can fly on their swords. I can already fall off mine.", "Man sagt, die Ältesten fliegen auf ihren Schwertern. Von meinem fallen kann ich schon."),
    "azure_cloud.chat.2": ("Have you seen a pillar of light? That is a spirit vein. Sit there, not in your bed.", "Hast du eine Lichtsäule gesehen? Das ist eine Geistader. Setz dich dorthin, nicht in dein Bett."),
    "azure_cloud.chat.3": ("If a name shows you nothing but question marks, bow and walk away.", "Wenn ein Name dir nur Fragezeichen zeigt, verbeuge dich und geh."),
    "thousand_shadows.greeting": ("We heard you three li ago. You breathe like an ox. The %s has noticed you.", "Wir hörten dich schon vor drei Li. Du atmest wie ein Ochse. Man hat dich bemerkt: %s."),
    "thousand_shadows.about": ("The righteous call us thieves. The cult calls us cowards. Both pay us for what we know. We take no side, only the side door.", "Die Rechtschaffenen nennen uns Diebe. Der Kult nennt uns Feiglinge. Beide bezahlen uns für unser Wissen. Wir wählen keine Seite, nur die Seitentür."),
    "thousand_shadows.trial": ("One of ours sold our names. Find the traitor and end it. Then we will know that you can be trusted, or at least that you can be used.", "Einer der Unseren hat unsere Namen verkauft. Finde den Verräter und bring es zu Ende. Dann wissen wir, dass man dir trauen kann. Oder dich wenigstens benutzen."),
    "thousand_shadows.master": ("Good. You came in without knocking. A few of us settle old bets in the ring today. Join them.", "Gut. Du bist eingetreten, ohne zu klopfen. Einige von uns klären heute alte Wetten im Ring. Mach mit."),
    "thousand_shadows.chat.0": ("You never saw me. Neither did my last three teachers.", "Du hast mich nie gesehen. Meine letzten drei Lehrer auch nicht."),
    "thousand_shadows.chat.1": ("Strike from behind. Honour is for people with better armour.", "Schlag von hinten zu. Ehre ist für Leute mit besserer Rüstung."),
    "thousand_shadows.chat.2": ("Raise your guard at the last moment and even a master will stumble.", "Heb deine Deckung im letzten Moment, und selbst ein Meister gerät ins Stolpern."),
    "thousand_shadows.chat.3": ("The auction house in the city buys no secrets. I asked. Twice.", "Das Auktionshaus in der Stadt kauft keine Geheimnisse. Ich habe gefragt. Zweimal."),
    "crimson_moon.greeting": ("Fresh blood. Stand up straight, the %s does not take in beggars.", "Frisches Blut. Steh gerade, hier nimmt man keine Bettler auf: %s."),
    "crimson_moon.about": ("The heavens hoard their power and call it virtue. We take ours. Yes, it hurts. Yes, some lose their minds. The rest of us stand where the patient will never reach.", "Der Himmel hortet seine Macht und nennt es Tugend. Wir nehmen uns unsere. Ja, es schmerzt. Ja, manche verlieren den Verstand. Wir anderen stehen, wo die Geduldigen nie ankommen."),
    "crimson_moon.trial": ("Three waves. No rest between them. If you are still breathing at the end, the moon has accepted you.", "Drei Wellen. Keine Pause dazwischen. Wenn du am Ende noch atmest, hat der Mond dich angenommen."),
    "crimson_moon.master": ("I smell ambition. Good. Break three of my disciples in the ring, and I may remember your name.", "Ich rieche Ehrgeiz. Gut. Brich drei meiner Schüler im Ring, und vielleicht merke ich mir deinen Namen."),
    "crimson_moon.chat.0": ("I gained a stage last night. I also forgot my mother's name. Fair trade.", "Letzte Nacht bin ich eine Stufe aufgestiegen. Den Namen meiner Mutter habe ich vergessen. Fairer Tausch."),
    "crimson_moon.chat.1": ("Meditate in the marsh if you dare. But stop when the whispers start using your voice.", "Meditiere im Sumpf, wenn du dich traust. Aber hör auf, wenn das Flüstern deine Stimme benutzt."),
    "crimson_moon.chat.2": ("The sword sect climbs stairs all day. We simply took the mountain's strength.", "Die Schwertsekte steigt den ganzen Tag Treppen. Wir haben dem Berg einfach die Kraft genommen."),
    "crimson_moon.chat.3": ("Beast cores taste terrible. Eat them anyway.", "Bestienkerne schmecken furchtbar. Iss sie trotzdem."),
    "elder.member": ("You stand here as %s. Your contribution: %s. What do you need?", "Dein Rang: %s. Dein Beitrag: %s. Was brauchst du?"), "elder.missions": ("The sect feeds those who are useful. Choose.", "Die Sekte ernährt, wer nützlich ist. Wähle."),
    "elder.accepted": ("Good. Return when it is done, not before.", "Gut. Kehre zurück, wenn es getan ist, nicht vorher."), "elder.hunt": ("Our scouts have marked the place. Be careful, a cornered rat bites.", "Unsere Späher haben den Ort markiert. Sei vorsichtig, eine Ratte in der Ecke beißt."),
    "elder.library": ("Knowledge is paid for with deeds.", "Wissen bezahlt man mit Taten."), "elder.quit": ("All your contribution will be lost, and we will remember it. Are you certain?", "Dein ganzer Beitrag geht verloren, und wir werden es nicht vergessen. Bist du sicher?"),
    "master.stranger": ("A guest in my hall. Speak with an elder, if you have business here.", "Ein Gast in meiner Halle. Sprich mit einem Ältesten, wenn du hier zu tun hast."), "master.servant": ("The courtyard needs sweeping. Come back when you are more than a servant.", "Der Hof muss gefegt werden. Komm wieder, wenn du mehr als ein Diener bist."),
    "letter": ("\"You have begun to feel it, have you not? You will not get far alone. Five gates may open for you. Choose which one you knock on.\"", "\"Du hast begonnen, es zu spüren, nicht wahr? Allein kommst du nicht weit. Fünf Tore könnten sich dir öffnen. Wähle, an welches du klopfst.\""),
    "letter.tracking": ("The ink moves and forms an arrow. It points to the %s.", "Die Tinte bewegt sich und formt einen Pfeil. Er weist den Weg: %s."), "letter.nothing": ("The ink stays still. They have no home near here.", "Die Tinte bleibt still. In der Nähe haben sie kein Zuhause.")})
# --- Crafting and trade ---
add("block." + M, {"alchemy_cauldron": ("Alchemy Cauldron", "Alchemiekessel"), "spirit_forge": ("Spirit Forge", "Geistschmiede"), "formation_core": ("Formation Core", "Formationskern")})
add("entity." + M, {"merchant": ("Golden Scale Merchant", "Händler der Goldenen Waage")})
add("role." + M, {"merchant": ("Golden Scale Merchant", "Händler der Goldenen Waage"), "auctioneer": ("Auctioneer", "Auktionator")})
add("quality." + M, {"flawed": ("Flawed", "Fehlerhaft"), "common": ("Common", "Gewöhnlich"), "fine": ("Fine", "Hervorragend"), "heavenly": ("Heavenly", "Himmlisch")})
add("grade." + M + "weapon.", {"0": ("Mortal Grade", "Sterbliche Stufe"), "1": ("Spirit Grade", "Geiststufe"), "2": ("Earth Grade", "Erdstufe"), "3": ("Heaven Grade", "Himmelsstufe")})
add("formation." + M, {"gathering": ("Qi Gathering", "Qi-Sammlung"), "protection": ("Protection", "Schutz"), "killing": ("Killing", "Vernichtung")})
PILLS = {"qi_gathering": (("Qi Gathering Pill", "Qi-Sammelpille"), ("Restores half of your Qi.", "Stellt die Hälfte deines Qi wieder her.")),
    "healing": (("Healing Pill", "Heilpille"), ("Closes wounds at once.", "Schließt Wunden sofort.")),
    "clear_mind": (("Clear Mind Pill", "Pille des klaren Geistes"), ("Lowers Qi deviation and gives some insight.", "Senkt die Qi-Abweichung und schenkt etwas Einsicht.")),
    "body_tempering": (("Body Tempering Pill", "Körperstählungspille"), ("Hardens the body.", "Stählt den Körper.")),
    "spirit_ascent": (("Spirit Ascent Pill", "Pille des Geistaufstiegs"), ("Pushes your cultivation forward. Quick, but not clean.", "Treibt deine Kultivierung voran. Schnell, aber nicht sauber.")),
    "raging_blood": (("Raging Blood Pill", "Pille des rasenden Blutes"), ("Great strength and speed for a minute.", "Große Kraft und Schnelligkeit für eine Minute.")),
    "heaven_ward": (("Heaven Ward Pill", "Himmelsschutzpille"), ("Weakens the lightning of your next tribulation.", "Schwächt die Blitze deiner nächsten Prüfung.")),
    "marrow_cleansing": (("Marrow Cleansing Pill", "Knochenmark-Reinigungspille"), ("Gives your spirit root other elements. A heavenly one also lifts a Waste or Yellow root by one grade.", "Gibt deiner Geistwurzel andere Elemente. Eine himmlische hebt Abfall- und Gelbwurzeln auch um einen Rang.")),
    "bone_forging": (("Bone Forging Pill", "Knochenschmiede-Pille"), ("Breaks your body and builds it anew, with another constitution that is never poorer. It hurts.", "Zerbricht deinen Körper und baut ihn neu, mit einer anderen Konstitution, die nie schlechter ist. Es tut weh."))}
for k, (n, d) in PILLS.items(): add("item." + M, {k + "_pill": n}); add("pill." + M, {k: d})
add("item." + M, {"fire_talisman": ("Fire Crow Talisman", "Feuerkrähen-Talisman"), "fire_talisman.text": ("Throws a swarm of burning needles.", "Wirft einen Schwarm brennender Nadeln."),
    "thunder_talisman": ("Thunder Talisman", "Donner-Talisman"), "thunder_talisman.text": ("Calls lightning blades down on the place you look at.", "Ruft Blitzklingen auf die Stelle herab, die du ansiehst."),
    "shield_talisman": ("Golden Bell Talisman", "Talisman der goldenen Glocke"), "shield_talisman.text": ("Protects you from the next blows.", "Schützt dich vor den nächsten Schlägen."),
    "escape_talisman": ("Thousand Li Talisman", "Tausend-Li-Talisman"), "escape_talisman.text": ("Carries you far away in one step.", "Trägt dich mit einem Schritt weit fort."),
    "spirit_sword": ("Spirit Sword", "Geistschwert"), "spirit_sword.text": ("Balanced. It grows with every worthy enemy it defeats.", "Ausgewogen. Es wächst mit jedem würdigen Gegner."),
    "spirit_spear": ("Spirit Spear", "Geistspeer"), "spirit_spear.text": ("Long reach and heavy blows, but slow.", "Große Reichweite und schwere Hiebe, aber langsam."),
    "spirit_fan": ("Spirit Fan", "Geistfächer"), "spirit_fan.text": ("Weak in the hand, but it doubles what your techniques gain.", "Schwach in der Hand, verdoppelt aber den Bonus für deine Techniken.")})
add("tooltip." + M, {"weapon_level": ("Weapon level %s / %s", "Waffenstufe %s / %s"), "weapon_awake": ("Its spirit has awakened and strikes on its own.", "Ihr Geist ist erwacht und schlägt selbst zu."), "weapon_ripe": ("Ready for a higher grade at a spirit forge.", "Bereit für eine höhere Stufe an einer Geistschmiede.")})
add("message." + M, {"warded": ("A golden light settles over you. The heavens will strike softer.", "Ein goldenes Licht legt sich über dich. Der Himmel wird sanfter zuschlagen."),
    "pill_failed": ("The cauldron coughs up black ash. The ingredients are lost.", "Der Kessel spuckt schwarze Asche. Die Zutaten sind verloren."), "pill_made": ("You have refined %s × %s (%s).", "Du hast %s × %s hergestellt (%s)."),
    "forge_failed": ("The metal cracks. The materials are lost.", "Das Metall reißt. Die Materialien sind verloren."), "forged": ("%s is finished: %s.", "%s ist fertig: %s."),
    "weapon_level": ("%s grows stronger: level %s", "%s wird stärker: Stufe %s"), "weapon_ripe": ("%s has reached the limit of its grade (level %s). Take it to a spirit forge.", "%s hat die Grenze ihrer Stufe erreicht (Stufe %s). Bring sie zu einer Geistschmiede."),
    "weapon_awake": ("%s trembles in your hand. A spirit has awakened inside!", "%s zittert in deiner Hand. Ein Geist ist darin erwacht!"), "no_escape": ("There is nowhere to go.", "Es gibt keinen Ausweg."),
    "formation": ("%s formation, %s minutes of Qi left", "Formation: %s, Qi für %s Minuten")})
add("screen." + M, {"minigame.timing": ("Press Space or click when the ring of Qi lies on the green line. Five beats.", "Drücke Leertaste oder klicke, wenn der Qi-Ring auf der grünen Linie liegt. Fünf Schläge."), "time": ("Time", "Zeit"), "purity": ("Purity: %s%%", "Reinheit: %s%%")})
add("dialogue." + M, {"option.pill_hall": ("Show me the pill hall.", "Zeigt mir die Pillenhalle."), "elder.pill_hall": ("Take what you need, and no more.", "Nimm, was du brauchst, und nicht mehr."),
    "shop": ("Honest prices, friend! Well, prices. The goods change every day.", "Ehrliche Preise, Freund! Nun ja, Preise. Die Ware wechselt jeden Tag."), "option.price": ("%s: %s spirit stones", "%s: %s Geiststeine"),
    "option.sell": ("I have something to sell.", "Ich möchte etwas verkaufen."), "sell": ("Let me see what you found. You carry %s spirit stones.", "Zeig, was du gefunden hast. Du hast %s Geiststeine."), "option.sell_for": ("Sell %s for %s", "%s verkaufen für %s"),
    "auction": ("Welcome to the Golden Scale auction. %s lots are left today. You carry %s spirit stones.", "Willkommen zur Auktion der Goldenen Waage. Heute noch %s Lose. Du hast %s Geiststeine."), "auction_over": ("The last hammer has fallen today. Come back tomorrow.", "Für heute ist der letzte Hammer gefallen. Komm morgen wieder."),
    "option.next_lot": ("Show the next lot.", "Zeigt das nächste Los."), "bidding": ("%s\nHighest bid: %s, held by: %s\nYou carry %s spirit stones.", "%s\nHöchstes Gebot: %s, von: %s\nDu hast %s Geiststeine."), "option.bid": ("I bid %s!", "Ich biete %s!"),
    "option.withdraw": ("I withdraw.", "Ich steige aus."), "auction_won": ("Going once, going twice... sold! %s is yours for %s spirit stones.", "Zum Ersten, zum Zweiten... verkauft! %s gehört dir für %s Geiststeine."), "bidder.stranger": ("a masked stranger", "ein maskierter Fremder")})
# --- Golden Core ---
add("realm." + M, {"golden_core": ("Golden Core", "Goldener Kern")})
add("key." + M, {"fly": ("Sword Flight", "Schwertflug")})
add("rank." + M, {"elder": ("Elder", "Ältester")})
add("sect." + M, {"iron_mountain": ("Iron Mountain Hall", "Halle des Eisenbergs"), "hundred_herbs": ("Hundred Herbs Valley", "Tal der hundert Kräuter")})
add("place." + M, {"iron_mountain": T["sect.endlessheavens.iron_mountain"], "hundred_herbs": T["sect.endlessheavens.hundred_herbs"], "sealed_gate": ("Sealed Gate", "Versiegeltes Tor")})
add("entity." + M, {"gate_guardian": ("Guardian of the Sealed Gate", "Wächter des versiegelten Tores")})
add("block." + M, {"gate_seal": ("Gate Seal", "Torsiegel")})
add("mission." + M, {"war": ("Defeat members of the %s", "Besiege Mitglieder: %s")})
add("technique." + M, {"mountain_crush": ("Mountain Crushing Fist", "Bergzermalmende Faust"), "mountain_crush.text": ("Strike the ground. Everything around you is thrown down and slowed.", "Schlag auf den Boden. Alles um dich wird umgeworfen und verlangsamt."),
    "spring_rain": ("Spring Rain", "Frühlingsregen"), "spring_rain.text": ("Heals you and all friends nearby and calms the mind.", "Heilt dich und alle Freunde in der Nähe und beruhigt den Geist."),
    "sword_array": ("Myriad Sword Array", "Formation der zahllosen Schwerter"), "sword_array.text": ("Swords circle above you and hunt down your enemies one by one.", "Schwerter kreisen über dir und jagen deine Gegner, einen nach dem anderen.")})
add("manual." + M, {"mountain_heart": ("Mountain Heart Canon", "Kanon des Bergherzens"), "hundred_herbs": ("Hundred Herbs Scripture", "Schrift der hundert Kräuter")})
add("message." + M, {"realm.3": ("Your Qi condenses into a sun beneath your heart. Press [H] to step onto your sword. Somewhere in this world, an old seal stirs.",
        "Dein Qi verdichtet sich zu einer Sonne unter deinem Herzen. Drücke [H], um auf dein Schwert zu steigen. Irgendwo in dieser Welt regt sich ein altes Siegel."),
    "core": ("Your golden core has formed. Quality: %s", "Dein goldener Kern hat sich geformt. Qualität: %s"), "flight_realm": ("Only a Golden Core can carry you through the sky", "Nur ein goldener Kern trägt dich durch den Himmel"),
    "flight_exhausted": ("Your Qi is spent. The sword sinks", "Dein Qi ist erschöpft. Das Schwert sinkt"), "gate_ignores": ("The seal does not even notice you. It waits for a Golden Core", "Das Siegel bemerkt dich nicht einmal. Es wartet auf einen goldenen Kern"),
    "gate_open": ("The seal is broken. Behind it you feel a Qi so vast that your whole world is a puddle beside it. The way is not steady yet.", "Das Siegel ist gebrochen. Dahinter spürst du ein Qi, so gewaltig, dass deine ganze Welt daneben eine Pfütze ist. Der Weg ist noch nicht gefestigt."),
    "guardian_wakes": ("\"Ten thousand years, and they still send me children. Show me, then.\"", "\"Zehntausend Jahre, und noch immer schicken sie mir Kinder. Dann zeig es mir.\""),
    "guardian_phase_2": ("\"Oh? You do not kneel. Good.\"", "\"Oh? Du kniest nicht. Gut.\""), "guardian_phase_3": ("\"Enough. I will fight you as an equal.\"", "\"Genug. Ich kämpfe mit dir wie mit meinesgleichen.\""),
    "guardian_defeated": ("\"Go, then. But know this: up there, you are at the very bottom again.\"", "\"Dann geh. Aber wisse: Dort oben bist du wieder ganz unten.\""),
    "raid": ("Horns! The %s attacks the sect. Hold this ground!", "Hörner! Ein Angriff auf die Sekte: %s. Halte die Stellung!"), "raid_won": ("The attackers flee. The whole sect speaks your name.", "Die Angreifer fliehen. Die ganze Sekte spricht deinen Namen."),
    "trial_gather": ("Gather the herbs they asked for and bring them back.", "Sammle die gewünschten Kräuter und bring sie zurück.")})
add("screen." + M, {"core": ("Golden core: %s", "Goldener Kern: %s"), "form_core": ("Forming the Golden Core", "Den goldenen Kern formen")})
add("dialogue." + M, {"iron_mountain.style": ("fists and iron", "Fäuste und Eisen"), "hundred_herbs.style": ("healing and alchemy", "Heilung und Alchemie"),
    "iron_mountain.greeting": ("Ha! You made it through the dust. Sit, eat. This is the %s.", "Ha! Du hast es durch den Staub geschafft. Setz dich, iss. Hier bist du richtig: %s."),
    "iron_mountain.about": ("We have no secret arts. We hit a rock until it breaks, and then we find a bigger rock. Whoever still stands after ten years is a master.", "Wir haben keine Geheimkünste. Wir schlagen auf einen Stein, bis er bricht, und suchen dann einen größeren. Wer nach zehn Jahren noch steht, ist ein Meister."),
    "iron_mountain.trial": ("One round with one of ours. Fists, blades, teeth, I do not care. Just do not fall over.", "Eine Runde gegen einen von uns. Fäuste, Klingen, Zähne, mir egal. Fall nur nicht um."),
    "iron_mountain.master": ("You again! Good. The boys need someone new to throw around. The ring is yours.", "Du schon wieder! Gut. Die Jungs brauchen jemand Neues zum Herumwerfen. Der Ring gehört dir."),
    "iron_mountain.chat.0": ("I broke my hand on that stone. Then I broke the stone.", "An dem Stein habe ich mir die Hand gebrochen. Dann habe ich den Stein gebrochen."),
    "iron_mountain.chat.1": ("The sword people talk about clouds. You cannot hit a cloud.", "Die Schwertleute reden von Wolken. Eine Wolke kann man nicht schlagen."),
    "iron_mountain.chat.2": ("Let them hit you a little. It is good for the body. Not too much.", "Lass dich ein wenig treffen. Das ist gut für den Körper. Nicht zu viel."),
    "iron_mountain.chat.3": ("Our forge never goes out. Bring it a ripe weapon and see.", "Unsere Schmiede geht nie aus. Bring ihr eine reife Waffe und sieh selbst."),
    "hundred_herbs.greeting": ("Mind the flower beds, please. Welcome to the %s. Are you hurt?", "Achte bitte auf die Beete. Willkommen: %s. Bist du verletzt?"),
    "hundred_herbs.about": ("Every sect sends us its wounded, so none of them dares to attack us. We heal the righteous and the wicked. The wicked pay double.", "Jede Sekte schickt uns ihre Verwundeten, darum wagt keine, uns anzugreifen. Wir heilen Gute und Böse. Die Bösen zahlen das Doppelte."),
    "hundred_herbs.trial": ("We do not ask you to hurt anyone. Bring us eight herbs, roots and all. It will show us your patience.", "Wir verlangen nicht, dass du jemandem wehtust. Bring uns acht Kräuter mit allen Wurzeln. Das zeigt uns deine Geduld."),
    "hundred_herbs.master": ("A healer must also know how to fight, or who protects the patient? Our friendly matches are open.", "Auch Heiler müssen kämpfen können, wer schützt sonst die Kranken? Unsere freundschaftlichen Kämpfe sind eröffnet."),
    "hundred_herbs.chat.0": ("That one is medicine. That one is poison. They are the same plant. Fun, is it not?", "Das ist Medizin. Das ist Gift. Es ist dieselbe Pflanze. Lustig, nicht wahr?"),
    "hundred_herbs.chat.1": ("Keep the flame calm and the pill will be calm.", "Halte die Flamme ruhig, dann wird die Pille ruhig."),
    "hundred_herbs.chat.2": ("Someone from the cult came in yesterday with no blood left. He was quite proud.", "Gestern kam jemand vom Kult, ganz ohne Blut. Und war auch noch stolz darauf."),
    "hundred_herbs.chat.3": ("If your mind is loud, sit among the orchids for a while.", "Wenn dein Geist laut ist, setz dich eine Weile zwischen die Orchideen."),
    "option.raid": ("The enemy is close. I will defend the sect!", "Der Feind ist nah. Ich verteidige die Sekte!"), "option.gate": ("Master, what lies beyond this world?", "Meister, was liegt jenseits dieser Welt?"), "option.seek_gate": ("Seek the Sealed Gate", "Das versiegelte Tor suchen"),
    "master.gate": ("So you feel it too. There is a gate that no one alive has opened. My own master went there and did not return. I will show you the way, but I will not come with you.", "Du spürst es also auch. Es gibt ein Tor, das niemand geöffnet hat, der noch lebt. Mein eigener Meister ging dorthin und kehrte nicht zurück. Ich zeige dir den Weg, aber ich komme nicht mit."),
    "letter.gate": ("The paper grows heavy. Under the old words new ones appear: \"At last.\" The arrow turns.", "Das Papier wird schwer. Unter den alten Worten erscheinen neue: \"Endlich.\" Der Pfeil dreht sich.")})
# --- The Spirit World ---
add("screen." + M, {"more": ("%s more (point here)", "%s weitere (hierher zeigen)")})
add("realm." + M, {"nascent_soul": ("Nascent Soul", "Werdende Seele"), "domain_lord": ("Domain Lord", "Domänenherr")})
add("key." + M, {"soul": ("Leave the Body", "Körper verlassen")})
add("sect." + M, {"nine_heavens": ("Palace of the Nine Heavens", "Palast der neun Himmel")})
add("place." + M, {"nine_heavens": T["sect.endlessheavens.nine_heavens"], "sky_market": ("Floating Cloud Market", "Wolkenmarkt"), "fallen_palace": ("Fallen Palace", "Gefallener Palast"), "spirit_world": ("The Spirit World", "Die Geisterwelt")})
add("biome." + M, {"heavenly_plains": ("Heavenly Plains", "Himmlische Ebenen"), "maple_sea": ("Maple Sea", "Ahornmeer"), "star_forest": ("Star Forest", "Sternenwald"), "thunder_peaks": ("Thunder Peaks", "Donnergipfel")})
add("entity." + M, {"sky_dragon": ("Azure Sky Dragon", "Azurner Himmelsdrache"), "player_double": ("Empty Body", "Leerer Körper"), "inner_demon": ("Inner Demon", "Innerer Dämon"), "rival_lord": ("Lord of the %s Domain", "Herr der Domäne: %s")})
add("technique." + M, {"star_fall": ("Falling Star", "Fallender Stern"), "star_fall.text": ("Calls a burning star down on the place you look at.", "Ruft einen brennenden Stern auf die Stelle herab, die du ansiehst."),
    "domain": ("Domain", "Domäne"), "domain.text": ("For a while, the ground around you obeys the rules of your spirit root.", "Eine Zeit lang gehorcht der Boden um dich den Regeln deiner Geistwurzel.")})
add("manual." + M, {"nine_heavens": ("Canon of the Nine Heavens", "Kanon der neun Himmel")})
add("message." + M, {"ant_again": ("Here, you are an ant again", "Hier bist du wieder eine Ameise"),
    "arrival.0": ("The Qi here is so thick that you can almost drink it.", "Das Qi ist hier so dicht, dass du es beinahe trinken kannst."),
    "arrival.1": ("A shadow passes over you. Something enormous circles above, and it does not care that you exist.", "Ein Schatten zieht über dich. Etwas Gewaltiges kreist dort oben, und es kümmert sich nicht darum, dass es dich gibt."),
    "arrival.2": ("Down there you were the peak. Here, children carry a Golden Core.", "Dort unten warst du der Gipfel. Hier tragen Kinder einen goldenen Kern."),
    "fallen": ("The clouds close above you. You fall out of heaven, back to where you came from.", "Die Wolken schließen sich über dir. Du fällst aus dem Himmel, zurück dorthin, woher du kamst."),
    "need_spirit_world": ("This world is too small for the next step. Go through the Sealed Gate", "Diese Welt ist zu klein für den nächsten Schritt. Geh durch das versiegelte Tor"),
    "realm.4": ("A small soul opens its eyes inside your core. Press [J] to let it leave your body. Once a day it can also save you from death.", "Eine kleine Seele öffnet in deinem Kern die Augen. Drücke [J], damit sie deinen Körper verlässt. Einmal am Tag kann sie dich auch vor dem Tod retten."),
    "realm.5": ("The world around you listens. Where you stand, your rules apply.", "Die Welt um dich hört zu. Wo du stehst, gelten deine Regeln."),
    "inner_demon": ("The thunder falls silent. Someone steps out of your shadow. It has your face, and it knows everything you know.", "Der Donner verstummt. Jemand tritt aus deinem Schatten. Es hat dein Gesicht und weiß alles, was du weißt."),
    "rival_lord": ("\"There is no room for two under this sky.\" Defeat the rival inside their domain!", "\"Unter diesem Himmel ist kein Platz für zwei.\" Besiege den Rivalen in seiner Domäne!"),
    "soul_realm": ("Your soul is not strong enough to leave the body", "Deine Seele ist noch nicht stark genug, den Körper zu verlassen"), "soul_calm": ("You must stand calmly on the ground to let your soul go", "Du musst ruhig auf dem Boden stehen, um deine Seele gehen zu lassen"),
    "soul_out": ("Your soul leaves the body. Do not go too far", "Deine Seele verlässt den Körper. Geh nicht zu weit fort"), "soul_hurt": ("Something strikes your body! You are torn back", "Etwas trifft deinen Körper! Du wirst zurückgerissen"),
    "soul_saved": ("Your body fails, but your soul refuses. It will need a day to recover.", "Dein Körper versagt, doch deine Seele weigert sich. Sie braucht einen Tag, um sich zu erholen.")})
add("dialogue." + M, {"nine_heavens.style": ("the sky itself", "der Himmel selbst"), "letter.above": ("The old ink is gone. A single golden line remains: \"You climbed out of the well, little frog. Now look at the sky.\"", "Die alte Tinte ist fort. Nur eine goldene Zeile bleibt: \"Du bist aus dem Brunnen geklettert, kleiner Frosch. Nun sieh dir den Himmel an.\""),
    "nine_heavens.greeting": ("Another one from the puddle below? You still smell of dust. This is the %s. Do not touch anything.", "Noch jemand aus der Pfütze dort unten? Du riechst noch nach Staub. Fass nichts an. Du stehst hier: %s."),
    "nine_heavens.about": ("The founders you worship down there? Three of them swept this courtyard. One was dismissed. We watch over the nine layers of the sky, and you have reached the first.", "Die Gründer, die ihr dort unten verehrt? Drei von ihnen haben diesen Hof gefegt. Einer wurde entlassen. Wir wachen über die neun Schichten des Himmels, und du hast die erste erreicht."),
    "nine_heavens.trial": ("We do not take in stray dogs. But if you can stand against one of our gatekeepers, you may carry water.", "Wir nehmen keine Streuner auf. Doch wenn du gegen einen unserer Torwächter bestehst, darfst du Wasser tragen."),
    "nine_heavens.master": ("I have seen ten thousand like you arrive. Nine remained. Show me in the ring whether I should learn your name.", "Zehntausend wie dich habe ich ankommen sehen. Neun sind geblieben. Zeig mir im Ring, ob ich mir deinen Namen merken soll."),
    "nine_heavens.chat.0": ("You were the strongest of your world? So was everyone here.", "Du warst die stärkste Person deiner Welt? Das waren hier alle."),
    "nine_heavens.chat.1": ("Do not strike the dragon. No, really. We had a brave one last spring.", "Schlag nicht nach dem Drachen. Nein, wirklich. Letztes Frühjahr hatten wir jemand Mutiges."),
    "nine_heavens.chat.2": ("If you fall off the edge, you land where you came from. Embarrassing, but not deadly.", "Wenn du über den Rand fällst, landest du dort, woher du kamst. Peinlich, aber nicht tödlich."),
    "nine_heavens.chat.3": ("Your inner demon knows every technique you do. So do not learn anything you cannot dodge.", "Dein innerer Dämon kennt jede deiner Techniken. Lerne also nichts, dem du nicht ausweichen kannst.")})
# --- Your own sect ---
add("entity." + M, {"disciple": ("Disciple", "Schüler")})
add("block." + M, {"sect_banner": ("Sect Banner", "Sektenbanner")})
HALLS = {"quarters": (("Disciple Quarters", "Schlafhaus"), ("Room for four more disciples", "Platz für vier weitere Schüler")), "training": (("Training Yard", "Übungsplatz"), ("Training disciples learn half again as fast", "Übende Schüler lernen anderthalbmal so schnell")),
    "library": (("Library", "Bibliothek"), ("Every member can study once a day for Insight", "Jedes Mitglied kann einmal am Tag für Einsicht studieren")), "garden": (("Herb Garden", "Kräutergarten"), ("Four spirit herbs every day", "Jeden Tag vier Geistkräuter")),
    "pool": (("Spirit Pool", "Geistteich"), ("Much denser Qi on the sect's ground", "Viel dichteres Qi auf dem Boden der Sekte"))}
for k, (n, t) in HALLS.items(): add("hall." + M, {k: n, k + ".text": t}); add("item." + M, {"blueprint_" + k: ("Plan: " + n[0], "Bauplan: " + n[1])})
add("item." + M, {"handbook": ("Wanderer's Handbook", "Handbuch des Wanderers"), "blueprint.use": ("Use on the ground: once to look, twice to build", "Auf dem Boden benutzen: einmal zum Ansehen, zweimal zum Bauen")})
add("job." + M, {"train": ("Training", "Übt"), "train.text": ("learns quickly", "lernt schnell"), "guard": ("Guard", "Wache"), "guard.text": ("patrols and fights", "patrouilliert und kämpft"), "mine": ("Mining", "Bergbau"), "mine.text": ("brings spirit stones", "bringt Geiststeine"),
    "gather": ("Gathering", "Sammelt"), "gather.text": ("brings herbs", "bringt Kräuter"), "follow": ("Companion", "Begleitung"), "follow.text": ("travels with you", "reist mit dir")})
add("talent." + M, {"1": ("Ordinary", "Gewöhnlich"), "2": ("Gifted", "Begabt"), "3": ("Genius", "Genie")})
add("screen." + M, {"sect_level": ("Sect level", "Sektenstufe"), "sect_people": ("People", "Leute"), "sect_people.count": ("Members: %s, disciples: %s / %s", "Mitglieder: %s, Schüler: %s / %s"), "sect_stones": ("Spirit stones in store", "Geiststeine im Lager"), "sect_fame": ("Fame: %s", "Ruhm: %s")})
add("message." + M, {"found_realm": ("Only from Qi Transformation on will anyone follow you", "Erst ab der Qi-Wandlung wird dir jemand folgen"), "found_member": ("You already belong to a sect", "Du gehörst schon zu einer Sekte"), "found_near": ("Another sect's ground is too close", "Der Boden einer anderen Sekte ist zu nah"),
    "founded": ("%s has founded a sect: %s!", "%s hat eine Sekte gegründet: %s!"), "dissolved": ("%s is no more.", "%s gibt es nicht mehr."), "member_joined": ("%s has joined %s!", "%s ist %s beigetreten!"), "member_left": ("%s has left %s.", "%s hat %s verlassen."),
    "sect_level": ("%s is now a level %s sect, with room for %s disciples!", "%s ist jetzt eine Sekte der Stufe %s, mit Platz für %s Schüler!"), "pupil_breakthrough": ("Your disciple %s has reached %s!", "Schüler*in %s hat %s erreicht!"),
    "pupil_hurt": ("%s was badly wounded and is carried home to rest.", "%s wurde schwer verwundet und wird zum Ausruhen heimgetragen."), "day_report": ("%s today: %s spirit stones and %s herbs.", "%s heute: %s Geiststeine und %s Kräuter."),
    "own_raid_won": ("The attackers flee! Your sect takes %s spirit stones and everyone hears of it.", "Die Angreifer fliehen! Deine Sekte erbeutet %s Geiststeine, und alle hören davon."), "own_raid_lost": ("Your sect was plundered. %s spirit stones are gone.", "Deine Sekte wurde geplündert. %s Geiststeine sind fort."),
    "hall_built": ("%s has been built.", "%s wurde gebaut."), "hall_no_sect": ("You need a sect of your own", "Du brauchst eine eigene Sekte"), "hall_exists": ("Your sect already has this hall", "Deine Sekte hat diese Halle schon"), "hall_far": ("Too far from your sect banner", "Zu weit von deinem Sektenbanner entfernt"),
    "hall_blocked": ("Something built is in the way", "Etwas Gebautes ist im Weg"), "hall_preview": ("The hall will stand here. Use the plan again to build it", "Hier wird die Halle stehen. Benutze den Plan noch einmal, um sie zu bauen"),
    "rename_failed": ("Only the leader of a sect can rename it", "Nur wer eine Sekte leitet, kann sie umbenennen"), "renamed": ("Your sect is now called %s.", "Deine Sekte heißt jetzt %s.")})
add("dialogue." + M, {"option.own_sect": ("You have a sect of your own", "Du hast eine eigene Sekte")})
add("dialogue." + M + "own.", {"visitor": ("The banner of %s, led by %s. Level %s.", "Das Banner von %s, geleitet von %s. Stufe %s."),
    "start": ("Level %s. Fame: %s / %s\nDisciples: %s / %s\nIn store: %s spirit stones, %s herbs", "Stufe %s. Ruhm: %s / %s\nSchüler: %s / %s\nIm Lager: %s Geiststeine, %s Kräuter"),
    "disciples": ("Disciples", "Schüler"), "disciples.text": ("Whom do you want to see?", "Wen möchtest du sehen?"), "disciple": ("%s, %s, %s", "%s, %s, %s"), "next": ("More disciples", "Weitere Schüler"),
    "recruit": ("Who is at the door?", "Wer steht vor dem Tor?"), "recruit.none": ("Nobody else is waiting today. A more famous sect attracts more people.", "Heute wartet niemand mehr. Eine berühmtere Sekte zieht mehr Leute an."),
    "recruit.text": ("%s bows and asks to be taken in.\nTalent: %s", "%s verbeugt sich und bittet um Aufnahme.\nTalent: %s"), "recruit.yes": ("Accept (%s spirit stones from the store)", "Aufnehmen (%s Geiststeine aus dem Lager)"), "recruit.full": ("There is no room for more", "Es ist kein Platz mehr"), "recruit.no": ("Send away", "Fortschicken"),
    "halls": ("Build halls", "Hallen bauen"), "halls.text": ("In store: %s spirit stones", "Im Lager: %s Geiststeine"), "hall.built": ("%s (built)", "%s (gebaut)"), "hall.level": ("%s (from sect level %s)", "%s (ab Sektenstufe %s)"), "hall.buy": ("%s (%s spirit stones)", "%s (%s Geiststeine)"),
    "hall.bought": ("Here is the plan: %s. Use it on the ground near the banner. It shows you the outline first.", "Hier ist der Bauplan: %s. Benutze ihn auf dem Boden nahe dem Banner. Er zeigt dir zuerst den Umriss."),
    "storehouse": ("Storehouse", "Lagerhaus"), "storehouse.text": ("Spirit stones: %s\nHerbs: %s", "Geiststeine: %s\nKräuter: %s"), "deposit": ("Give %s spirit stones", "%s Geiststeine geben"), "withdraw": ("Take %s spirit stones", "%s Geiststeine nehmen"), "herbs": ("Take %s herbs", "%s Kräuter nehmen"),
    "study": ("Study in the library", "In der Bibliothek studieren"), "studied": ("You have studied enough for today", "Für heute hast du genug studiert"), "horn": ("Sound the war horn (challenge an enemy)", "Das Kriegshorn blasen (Feinde herausfordern)"),
    "more": ("Members and more", "Mitglieder und mehr"), "more.text": ("Members: %s\nTo rename the sect: /sect rename", "Mitglieder: %s\nUmbenennen: /sect rename"), "quit": ("Leave this sect", "Diese Sekte verlassen"), "invite": ("Invite %s", "%s einladen"), "invite.sent": ("%s is thinking about it.", "%s denkt darüber nach."),
    "invited": ("%s invites you to join %s.", "%s lädt dich ein, %s beizutreten."), "invited.yes": ("Join", "Beitreten"), "invited.no": ("Not now", "Jetzt nicht"), "expel": ("Expel %s", "%s ausschließen"), "robes": ("Change the colour of the robes", "Farbe der Roben ändern"), "robes.changed": ("The robes of %s have a new colour.", "Die Roben von %s haben eine neue Farbe."),
    "dissolve": ("Dissolve the sect", "Sekte auflösen"), "dissolve.sure": ("Dissolve %s? All disciples leave and all fame is lost. The halls stay.", "%s auflösen? Alle Schüler gehen, und aller Ruhm ist verloren. Die Hallen bleiben."), "dissolve.yes": ("Yes, take down the banner", "Ja, das Banner einholen"),
    "pupil": ("\"Master?\"\n%s, %s / %s\nTalent: %s. Task: %s", "\"Ja?\"\n%s, %s / %s\nTalent: %s. Aufgabe: %s"), "pupil.hurt": ("%s is wounded and needs about %s more minutes of rest.", "%s ist verwundet und braucht noch etwa %s Minuten Ruhe."), "pupil.stranger": ("\"I serve %s. Please be respectful.\"", "\"Ich diene hier: %s. Bitte sei respektvoll.\""),
    "teach": ("Teach (40 Qi)", "Unterrichten (40 Qi)"), "taught": ("Already taught today", "Heute schon unterrichtet"), "job": ("%s: %s", "%s: %s"), "dismiss": ("Send away for good", "Für immer fortschicken"), "dismiss.sure": ("Send %s away for good?", "%s für immer fortschicken?"), "dismiss.yes": ("Yes", "Ja")})
# --- Settlements ---
add("place." + M, {"village": ("Farming Village", "Bauerndorf"), "town": ("Walled Town", "Ummauerte Stadt"), "great_city": ("Golden Scale City", "Stadt der Goldenen Waage"), "sky_city": ("City of Ten Thousand Clouds", "Stadt der zehntausend Wolken")})
add("entity." + M, {"citizen": ("Citizen", "Bürger")})
add("role." + M, {"citizen": ("Citizen", "Bürger"), "guard": ("City Guard", "Stadtwache"), "monk": ("Wandering Monk", "Wandermönch"), "child": ("Child", "Kind"), "lord": ("City Lord", "Stadtherr")})
add("dialogue." + M, {
    "option.ask_sect": ("Which sects are near here?", "Welche Sekten gibt es hier?"), "option.ask_city": ("Where is the next great city?", "Wo liegt die nächste große Stadt?"),
    "citizen.lord.0": ("Three generations of my family laid the stones of this wall. Admire it. Do not scratch it.", "Drei Generationen meiner Familie haben die Steine dieser Mauer gelegt. Bewundere sie. Zerkratze sie nicht."),
    "citizen.lord.1": ("The sects bow to me when they need grain. I have learned to enjoy it.", "Die Sekten verbeugen sich vor mir, wenn sie Getreide brauchen. Ich habe gelernt, das zu genießen."),
    "citizen.lord.2": ("You may look at my treasures. The price is written next to them, and it is not a joke.", "Du darfst dir meine Schätze ansehen. Der Preis steht daneben, und er ist kein Scherz."),
    "citizen.lord.3": ("Peace is expensive, cultivator. I pay for it every morning before breakfast.", "Frieden ist teuer, Kultivator. Ich bezahle ihn jeden Morgen vor dem Frühstück."),
    "citizen.way": ("%s? Follow the mark I put on your map, cultivator. And do not travel at night.", "%s? Folge der Markierung, die ich dir zeige, Kultivator. Und reise nicht bei Nacht."),
    "citizen.no_way": ("I have never left this place, honoured cultivator. Ask a merchant.", "Ich habe diesen Ort nie verlassen, werter Kultivator. Frage einen Händler."),
    "citizen.jianghu.0": ("Cultivator! Please, do not fight here. We only just paid for the new roof.", "Kultivator! Bitte kämpfe nicht hier. Wir haben gerade erst das neue Dach bezahlt."),
    "citizen.jianghu.1": ("My nephew was tested last spring. No spirit root at all. He sells dumplings now, and he is happier than any of you.", "Mein Neffe wurde im Frühling geprüft. Gar keine Geistwurzel. Jetzt verkauft er Teigtaschen und ist glücklicher als ihr alle."),
    "citizen.jianghu.2": ("Villages have a merchant if they are lucky. Towns have an inn. But only the great cities have an auction house.", "Dörfer haben mit Glück einen Händler. Städte haben ein Gasthaus. Aber nur die großen Städte haben ein Auktionshaus."),
    "citizen.jianghu.3": ("They say someone from the great city flew past on a sword. My chickens have not laid an egg since.", "Jemand aus der großen Stadt soll auf einem Schwert vorbeigeflogen sein. Seitdem legen meine Hühner nicht mehr."),
    "citizen.jianghu.4": ("Keep away from the red marsh. The Crimson Moon pays well for strong bodies, and not for their work.", "Halte dich vom roten Sumpf fern. Der Purpurmond zahlt gut für starke Körper, und nicht für ihre Arbeit."),
    "citizen.jianghu.5": ("An old man once told me our whole world is a well, and we are the frogs in it. He drank a lot.", "Ein alter Mann sagte mir einmal, unsere ganze Welt sei ein Brunnen und wir die Frösche darin. Er trank viel."),
    "citizen.spirit.0": ("From below, are you? You still walk as if the ground were certain.", "Von unten, ja? Du gehst noch, als wäre der Boden sicher."),
    "citizen.spirit.1": ("I sweep this street. I am also at the Golden Core. Here that is nothing special.", "Ich fege diese Straße. Ich habe auch einen Goldenen Kern. Hier ist das nichts Besonderes."),
    "citizen.spirit.2": ("The auction house sold a phoenix scripture last week. Three families no longer speak to each other.", "Das Auktionshaus hat letzte Woche eine Phönixschrift verkauft. Drei Familien reden seitdem nicht mehr miteinander."),
    "citizen.spirit.3": ("Our children float before they walk. It makes supper difficult.", "Unsere Kinder schweben, bevor sie laufen. Das macht das Abendessen schwierig."),
    "citizen.spirit.4": ("Nine Heavens recruits again. They ask for a soul, so at least bring your own.", "Die Neun Himmel suchen wieder Schüler. Sie verlangen eine Seele, also bring wenigstens deine eigene mit."),
    "citizen.spirit.5": ("There was a palace above the maple sea once. Nobody says who ended it. Nobody asks twice.", "Über dem Ahornmeer stand einst ein Palast. Niemand sagt, wer ihn beendet hat. Niemand fragt zweimal."),
    "citizen.guard.0": ("Keep your sword in its sheath inside these walls.", "Lass dein Schwert in diesen Mauern in der Scheide."),
    "citizen.guard.1": ("Whoever strikes a citizen strikes all of us. Remember that.", "Wer einen Bürger schlägt, schlägt uns alle. Merk dir das."),
    "citizen.guard.2": ("Quiet night. I do not trust quiet nights.", "Ruhige Nacht. Ruhigen Nächten traue ich nicht."),
    "citizen.guard.3": ("The auction house is on the market square. Bring stones, not trouble.", "Das Auktionshaus steht am Marktplatz. Bring Steine mit, keinen Ärger."),
    "citizen.monk.0": ("You hold your breath when you are afraid. Do not. It is the only thing you truly own.", "Du hältst den Atem an, wenn du dich fürchtest. Tu das nicht. Er ist das Einzige, was dir wirklich gehört."),
    "citizen.monk.1": ("A mountain does not hurry, and still it is taller than you.", "Ein Berg eilt nicht, und doch ist er höher als du."),
    "citizen.monk.2": ("Light some incense. It helps nobody, but it smells good.", "Zünde Räucherwerk an. Es hilft niemandem, aber es riecht gut."),
    "citizen.monk.3": ("Demons in the heart are fed by pills and impatience.", "Dämonen im Herzen nähren sich von Pillen und Ungeduld."),
    "citizen.child.0": ("Are you a real cultivator? Fly! Fly now!", "Bist du ein echter Kultivator? Flieg! Flieg jetzt!"),
    "citizen.child.1": ("When I am big I will be a sword saint. Or a baker.", "Wenn ich groß bin, werde ich Schwertheiliger. Oder Bäcker."),
    "citizen.child.2": ("I found a spirit stone once! It was a normal stone.", "Ich habe mal einen Geiststein gefunden! Es war ein normaler Stein."),
    "citizen.child.3": ("Mother says I must not talk to people who glow.", "Mama sagt, ich darf nicht mit Leuten reden, die leuchten.")})

# --- 1.2: spirit roots -------------------------------------------------------------------------
add("root_grade." + M, {"waste": ("Waste", "Abfall"), "yellow": ("Yellow", "Gelb"), "black": ("Black", "Schwarz"), "earth": ("Earth", "Erde"), "heaven": ("Heaven", "Himmel")})
add("root." + M, {"graded": ("%2$s (%1$s grade)", "%2$s (Rang %1$s)")})
add("block." + M, {"testing_stone": ("Testing Stone", "Prüfstein")})
add("item." + M, {"soul_lotus": ("Nine-Leaf Soul Lotus", "Neunblättriger Seelenlotus")})
add("tooltip." + M, {"lotus": ("Washes out your marrow. If you live, your spirit root rises by one grade.", "Wäscht dein Knochenmark aus. Überlebst du, steigt deine Geistwurzel um einen Rang."),
    "lotus_danger": ("Takes about 90% of your life within nine seconds. Eat, heal, and be alone.", "Nimmt dir in neun Sekunden etwa 90 % deines Lebens. Iss, heile dich und sei allein.")})
add("role." + M, {"best_disciple": ("Best Disciple %s", "Bester Schüler %s")})
add("technique." + M, {
    "wildfire": ("Wildfire", "Lauffeuer"), "wildfire.text": ("Wood feeds fire. The ground you look at burns for five seconds.", "Holz nährt Feuer. Der Boden, auf den du blickst, brennt fünf Sekunden lang."),
    "magma_burst": ("Magma Burst", "Magmaausbruch"), "magma_burst.text": ("Fire and earth break open under your enemies and throw them into the air.", "Feuer und Erde brechen unter deinen Gegnern auf und schleudern sie in die Luft."),
    "golden_bell": ("Golden Bell", "Goldene Glocke"), "golden_bell.text": ("Earth bears metal. A bell of Qi pushes everyone away and takes most of the damage.", "Erde gebiert Metall. Eine Glocke aus Qi stößt alle fort und fängt den meisten Schaden ab."),
    "mirror_blades": ("Mirror Blades", "Spiegelklingen"), "mirror_blades.text": ("Metal carries water. Five blades fly out at once, each a reflection of the other.", "Metall trägt Wasser. Fünf Klingen fliegen zugleich, jede ein Spiegelbild der anderen."),
    "verdant_tide": ("Verdant Tide", "Grüne Flut"), "verdant_tide.text": ("Water wakes the wood. Roots hold and poison everyone around you, and their strength flows back to you.", "Wasser weckt das Holz. Wurzeln halten und vergiften alle um dich, und ihre Kraft fließt zu dir zurück.")})
add("message." + M, {
    "stone_busy": ("The runes are still glowing. Wait until they fade", "Die Runen glühen noch. Warte, bis sie verlöschen"),
    "stone_touched": ("The stone is cold. Then something in it answers", "Der Stein ist kalt. Dann antwortet etwas in ihm"),
    "stone_left": ("You took your hand away too early", "Du hast die Hand zu früh weggenommen"),
    "root_tested": ("%s lays a hand on the testing stone: %s", "%s legt die Hand auf den Prüfstein: %s"),
    "root_minor": ("Fainter colours run through it: %s", "Schwächere Farben ziehen sich hindurch: %s"),
    "stone_cracks": ("A crack runs through the stone. It was not made for a root like this. Slowly it closes again.", "Ein Riss läuft durch den Stein. Für so eine Wurzel wurde er nicht gemacht. Langsam schließt er sich wieder."),
    "fusion": ("%s and %s meet within you. A technique opens by itself: %s", "%s und %s treffen in dir aufeinander. Eine Technik öffnet sich von selbst: %s"),
    "technique_fused": ("No scroll can teach this. It opens only in a root that holds both elements", "Das lehrt keine Rolle. Es öffnet sich nur in einer Wurzel mit beiden Elementen"),
    "elder_comes": ("%s has seen the light and comes to you at once.", "%s hat das Licht gesehen und kommt sofort zu dir."),
    "proved": ("The courtyard is silent. Nobody here will speak of your waste root again.", "Im Hof ist es still. Niemand hier spricht je wieder von deiner Abfallwurzel."),
    "lotus_no_root": ("Your spirit root still sleeps. Awaken it first", "Deine Geistwurzel schläft noch. Erwecke sie zuerst"),
    "lotus_heaven": ("Nothing stands above a Heaven root", "Über einer Himmelswurzel steht nichts"),
    "lotus_already": ("Your marrow is already burning", "Dein Knochenmark brennt bereits"),
    "wash_begins": ("The lotus burns through your bones. Stay alive!", "Der Lotus brennt sich durch deine Knochen. Bleib am Leben!"),
    "wash_failed": ("Your body could not bear the lotus. Your root is as it was.", "Dein Körper hat den Lotus nicht ertragen. Deine Wurzel ist, wie sie war."),
    "root_raised": ("Your marrow is new. Your spirit root has risen to the %s grade!", "Dein Knochenmark ist neu. Deine Geistwurzel ist aufgestiegen, Rang: %s!")})
add("screen." + M, {"root_minor": ("Fainter elements: %s", "Schwächere Elemente: %s"), "root_grade": ("Grade: %s", "Rang: %s"),
    "root_untested": ("Grade unknown. Find a testing stone.", "Rang unbekannt. Suche einen Prüfstein."),
    "root_purity.0": ("Pure: a single element", "Rein: ein einziges Element"), "root_purity.1": ("Two elements", "Zwei Elemente"), "root_purity.2": ("Three elements", "Drei Elemente"), "root_purity.3": ("Four elements", "Vier Elemente"), "root_purity.4": ("All five elements", "Alle fünf Elemente"),
    "root_fusion": ("%s + %s: %s", "%s + %s: %s"), "technique_fused": ("Opens by itself in a spirit root that holds both %s and %s.", "Öffnet sich von selbst in einer Geistwurzel, die beides enthält: %s und %s.")})
add("dialogue." + M, {
    "option.join_scorned": ("I want to join. (They do not take Waste roots)", "Ich möchte beitreten. (Abfallwurzeln nimmt man nicht)"),
    "option.challenge_best": ("Then let me fight your best disciple.", "Dann lasst mich gegen euren besten Schüler kämpfen."),
    "option.join_favoured": ("I accept. (Join as Outer Disciple, without a trial)", "Ich nehme an. (Beitritt als Äußerer Schüler, ohne Prüfung)"),
    "bidding_treasure": ("Nobody in the hall is breathing.\n%s\nHighest bid: %s, held by: %s\nYou carry %s spirit stones.", "Niemand im Saal atmet.\n%s\nHöchstes Gebot: %s, von: %s\nDu hast %s Geiststeine."),
    "root.elder.heaven": ("I ran. At my age! A Heaven root, at our gate... Forget the trial. The %s would be honoured to have you.", "Ich bin gerannt. In meinem Alter! Eine Himmelswurzel, vor unserem Tor ... Vergiss die Prüfung. Es wäre uns eine Ehre: %s."),
    "root.elder.mutant": ("The stone cracked, they say. In three hundred years I have seen that twice. Come to the %s, before somebody else asks you.", "Der Stein sei gerissen, sagt man. In dreihundert Jahren habe ich das zweimal gesehen. Komm zu uns, bevor jemand anderes fragt: %s."),
    "root.elder.earth": ("An Earth root. Good, very good. You still have to pass the trial, but I will be watching. Welcome to the %s.", "Eine Erdwurzel. Gut, sehr gut. Die Prüfung musst du trotzdem bestehen, aber ich sehe zu. Willkommen: %s."),
    "root.elder.waste": ("...Hm? Oh, you are still here. The kitchen is around the back. The %s has no use for a Waste root.", "... Hm? Ach, du bist noch da. Zur Küche geht es hintenherum. Eine Abfallwurzel nützt uns nichts: %s."),
    "root.elder.proved": ("You are the one with the Waste root who beat the best of them. I have thrown away my old speech. The %s is listening.", "Du bist das mit der Abfallwurzel, das die Besten geschlagen hat. Meine alte Rede habe ich weggeworfen. Wir hören dir zu: %s."),
    "root.elder.member_waste": ("%s. With a Waste root. Contribution: %s. Take your work and do not stand in the light.", "%s. Mit einer Abfallwurzel. Beitrag: %s. Nimm deine Arbeit und steh nicht im Licht."),
    "root.disciple.heaven.0": ("Senior! I mean... junior? You have been here for a day. What do I call you?", "Älterer Mitschüler! Ich meine ... jüngerer? Du bist seit einem Tag hier. Wie nenne ich dich?"), "root.disciple.heaven.1": ("A Heaven root. I train from dawn to midnight, and you sneeze yourself into the next stage.", "Eine Himmelswurzel. Ich trainiere von früh bis Mitternacht, und du niest dich in die nächste Stufe."),
    "root.disciple.mutant.0": ("Is it true that the stone broke? Please do not touch my sword.", "Stimmt es, dass der Stein gerissen ist? Bitte fass mein Schwert nicht an."), "root.disciple.mutant.1": ("The elders argue about you every evening. Nobody knows how to teach a root like yours.", "Die Ältesten streiten jeden Abend über dich. Niemand weiß, wie man so eine Wurzel lehrt."),
    "root.disciple.earth.0": ("An Earth root, they say. You will be an Inner Disciple before I am.", "Eine Erdwurzel, sagt man. Du wirst vor mir Innerer Schüler."), "root.disciple.earth.1": ("Train with me? Some of that talent might fall off.", "Trainierst du mit mir? Vielleicht fällt etwas Talent ab."),
    "root.disciple.waste.0": ("Oh, it is the Waste root. The broom is over there.", "Ach, die Abfallwurzel. Der Besen steht dort."), "root.disciple.waste.1": ("I would spar with you, but the elders say one should not hit the furniture.", "Ich würde mit dir üben, aber die Ältesten sagen, man soll die Möbel nicht schlagen."),
    "root.disciple.proved.0": ("I was there when you won. I have doubled my training since.", "Ich war dabei, als du gewonnen hast. Seitdem trainiere ich doppelt so viel."), "root.disciple.proved.1": ("My root is Yellow. I always thought that was the end. Then I saw you fight.", "Meine Wurzel ist Gelb. Ich dachte immer, das wäre das Ende. Dann sah ich dich kämpfen."),
    "root.citizen.heaven.0": ("You are the Heaven root! Could you touch my daughter's forehead? For luck.", "Du bist die Himmelswurzel! Könntest du meiner Tochter die Stirn berühren? Das bringt Glück."), "root.citizen.heaven.1": ("Three sects have asked me where you sleep. I said I do not know. You should lock your door.", "Drei Sekten haben mich gefragt, wo du schläfst. Ich sagte, ich weiß es nicht. Schließ deine Tür ab."),
    "root.citizen.mutant.0": ("They say you broke the stone. Who is going to pay for it?", "Man sagt, du hast den Stein zerbrochen. Wer bezahlt das?"), "root.citizen.mutant.1": ("My grandmother would call you a bad omen. My grandmother also liked thunderstorms.", "Meine Großmutter hätte dich ein böses Omen genannt. Meine Großmutter mochte aber auch Gewitter."),
    "root.citizen.earth.0": ("An Earth root in our streets! Eat something, you will need your strength.", "Eine Erdwurzel in unseren Straßen! Iss etwas, du wirst deine Kraft brauchen."), "root.citizen.earth.1": ("Remember us when you are flying around up there.", "Denk an uns, wenn du einmal dort oben herumfliegst."),
    "root.citizen.waste.0": ("Do not listen to them. My brother had no root at all, and he built this whole street.", "Hör nicht auf sie. Mein Bruder hatte gar keine Wurzel, und er hat diese ganze Straße gebaut."), "root.citizen.waste.1": ("A Waste root? The noodle shop is looking for someone. Honest work.", "Eine Abfallwurzel? Der Nudelladen sucht jemanden. Ehrliche Arbeit."),
    "root.citizen.proved.0": ("The children play your duel now. Everybody wants to be the Waste root.", "Die Kinder spielen jetzt deinen Kampf nach. Alle wollen die Abfallwurzel sein."), "root.citizen.proved.1": ("Beaten by a Waste root! The whole market laughed. Your noodles are free today. Well, tomorrow.", "Von einer Abfallwurzel geschlagen! Der ganze Markt hat gelacht. Deine Nudeln sind heute umsonst. Na ja, morgen."),
    "crowd.heaven.0": ("All five runes! All five!", "Alle fünf Runen! Alle fünf!"), "crowd.heaven.1": ("I can see the light through my eyelids.", "Ich sehe das Licht durch die Augenlider."), "crowd.heaven.2": ("Quick, find out their name. Before the sects do.", "Schnell, findet den Namen heraus. Bevor die Sekten es tun."),
    "crowd.mutant.0": ("The stone... it cracked!", "Der Stein ... er ist gerissen!"), "crowd.mutant.1": ("What colour is that supposed to be?", "Was soll das denn für eine Farbe sein?"), "crowd.mutant.2": ("Step back. All of you, step back.", "Zurück. Alle zurück."),
    "crowd.earth.0": ("Four runes. We have not had that in ten years.", "Vier Runen. Das hatten wir seit zehn Jahren nicht."), "crowd.earth.1": ("That one will go far.", "Aus der Person wird etwas."), "crowd.earth.2": ("And my son got one rune and a cold.", "Und mein Sohn bekam eine Rune und einen Schnupfen."),
    "crowd.plain.0": ("Not bad. Not good either.", "Nicht schlecht. Auch nicht gut."), "crowd.plain.1": ("Solid. The world needs solid people.", "Solide. Die Welt braucht solide Leute."), "crowd.plain.2": ("Next!", "Der Nächste!"),
    "crowd.waste.0": ("One rune? Is the stone broken?", "Eine Rune? Ist der Stein kaputt?"), "crowd.waste.1": ("Waste. What a pity. Such honest eyes.", "Abfall. Wie schade. So ehrliche Augen."), "crowd.waste.2": ("Ha! The stone almost fell asleep.", "Ha! Der Stein ist fast eingeschlafen."),
    "crowd.proved.0": ("One rune. And still nobody here is laughing.", "Eine Rune. Und trotzdem lacht hier niemand."), "crowd.proved.1": ("That is the one who beat them all.", "Das ist die Person, die sie alle geschlagen hat."), "crowd.proved.2": ("Perhaps the stone counts wrong.", "Vielleicht zählt der Stein falsch.")})

GUIDE = [
    (("Villages and Cities", "Dörfer und Städte"), ("Villages are small and quiet. Towns have shops and an inn. Great cities have walls, a palace and an auction house with more and finer lots. In the Spirit World everything is larger, and so are the prices.\nTalk to the people: they know the way to sects and cities. Never strike them, or the guards will come.",
        "Dörfer sind klein und ruhig. Städte haben Läden und ein Gasthaus. Große Städte haben Mauern, einen Palast und ein Auktionshaus mit mehr und besseren Losen. In der Geisterwelt ist alles größer, auch die Preise.\nSprich mit den Leuten: Sie kennen den Weg zu Sekten und Städten. Schlage sie nie, sonst kommen die Wachen.")),
    (("The Path", "Der Weg"), ("Every realm has three stages. Fill your progress to move up.\nWhat your Qi writes on the ground while you meditate shows how far you are: nothing at first, then a circle, the eight trigrams, characters and a lotus.\nMeditate where the Qi is dense, or fight: strong enemies teach you more than patience does.",
        "Jede Stufe hat drei Abschnitte. Fülle deinen Fortschritt, um aufzusteigen.\nWas dein Qi beim Meditieren auf den Boden schreibt, zeigt, wie weit du bist: erst nichts, dann ein Kreis, die acht Trigramme, Schriftzeichen und ein Lotus.\nMeditiere, wo das Qi dicht ist, oder kämpfe: Starke Gegner lehren dich mehr als Geduld.")),
    (("Body, Qi, Insight", "Körper, Qi, Einsicht"), ("A new realm needs more than Qi. Your Body hardens in battle. Your Insight grows when you discover new lands and beat worthy enemies.\nBelow half, a breakthrough becomes dangerous.",
        "Eine neue Stufe braucht mehr als Qi. Dein Körper stählt sich im Kampf. Deine Einsicht wächst durch neue Länder und würdige Gegner.\nUnter der Hälfte wird ein Durchbruch gefährlich.")),
    (("Breakthrough", "Durchbruch"), ("Under the open sky, call down the heavenly tribulation and survive it, standing or in meditation. A calm mind makes the lightning weaker. Wear armour and eat first.\nYou may try before you are ready, from 60%% progress in the last stage on. The Overview shows the risk and what causes it. More risk means more and harder lightning, a worse foundation and a greater loss if you die. Madness can even close a meridian again.",
        "Rufe unter freiem Himmel die Himmelsprüfung herab und überlebe sie, im Stehen oder in der Meditation. Ein ruhiger Geist schwächt die Blitze. Trage Rüstung und iss vorher.\nDu darfst es wagen, bevor du bereit bist, ab 60%% Fortschritt im letzten Abschnitt. Die Übersicht zeigt das Risiko und seine Gründe. Mehr Risiko heißt mehr und härtere Blitze, ein schlechteres Fundament und ein größerer Verlust, wenn du stirbst. Wahnsinn kann sogar einen Meridian wieder verschließen.")),
    (("Foundation", "Fundament"), ("How you break through stays with you forever. Train Body and Insight beyond the minimum, lose little health and keep deviation low for a Perfect or Heavenly foundation.",
        "Wie du durchbrichst, bleibt für immer. Trainiere Körper und Einsicht über das Minimum hinaus, verliere wenig Leben und halte die Abweichung niedrig, um ein perfektes oder himmlisches Fundament zu erhalten.")),
    (("Meridians and Roots", "Meridiane und Wurzeln"), ("In Qi Awakening your spirit root shows its element, and you can open twelve meridians. Choose one of two effects, then lead your Qi through the channel with steady pressure and knock on its gate. Insight, a strong body and low deviation make it easier.\nYou also begin to see pillars of light: spirit veins, the best places to meditate.",
        "Im Qi-Erwachen zeigt deine Geistwurzel ihr Element, und du kannst zwölf Meridiane öffnen. Wähle eine von zwei Wirkungen, führe dein Qi dann mit ruhigem Druck durch den Kanal und klopfe an sein Tor. Einsicht, ein starker Körper und wenig Abweichung machen es leichter.\nAußerdem siehst du Lichtsäulen: Geistadern, die besten Orte zum Meditieren.")),
    (("The Testing Stone", "Der Prüfstein"), ("Towns, great cities and sects have a testing stone. Lay your hand on it: the colour shows your elements, the number of runes your grade. Waste, Yellow, Black, Earth or Heaven decides how fast you rise, never how far. A pure root is the fastest. More elements are slower, but two that fit together open a technique of their own. Lightning, ice and shadow crack the stone.\nPeople talk. A Heaven root is welcome everywhere, a Waste root nowhere, until you beat a sect's best disciple.",
        "In Städten und Sekten steht ein Prüfstein. Lege die Hand darauf: Die Farbe zeigt deine Elemente, die Zahl der Runen deinen Rang. Abfall, Gelb, Schwarz, Erde oder Himmel bestimmt, wie schnell du aufsteigst, nie wie weit. Eine reine Wurzel ist am schnellsten. Mehr Elemente sind langsamer, aber zwei passende öffnen eine eigene Technik. Blitz, Eis und Schatten lassen den Stein reißen.\nDie Leute reden. Eine Himmelswurzel ist überall willkommen, eine Abfallwurzel nirgends, bis du den besten Schüler einer Sekte besiegst.")),
    (("Constitution", "Konstitution"), ("The testing stone also looks into flesh and bone. Most people have a mortal body. A few carry something rarer: bones like iron, blood that remembers dragons, marrow that lightning knows.\nA constitution is asleep at first. Train your Body to wake it, and train on to complete it. The Overview tab shows what yours does.",
        "Der Prüfstein blickt auch in Fleisch und Knochen. Die meisten haben einen sterblichen Körper. Wenige tragen etwas Selteneres in sich: Knochen wie Eisen, Blut, das sich an Drachen erinnert, Mark, das der Blitz kennt.\nEine Konstitution schläft zuerst. Stähle deinen Körper, um sie zu wecken, und trainiere weiter, um sie zu vollenden. Die Übersicht zeigt, was deine bewirkt.")),
    (("A Better Root", "Eine bessere Wurzel"), ("A Marrow Cleansing Pill gives you other elements. A heavenly one also lifts a Waste or Yellow root by one grade.\nThe Nine-Leaf Soul Lotus raises any root, but it nearly kills you. It lies in tombs and ruins, a sky dragon guards one, and at great auctions everybody wants it.",
        "Eine Knochenmark-Reinigungspille gibt dir andere Elemente. Eine himmlische hebt eine Abfall- oder Gelbwurzel außerdem um einen Rang.\nDer neunblättrige Seelenlotus hebt jede Wurzel, bringt dich aber fast um. Er liegt in Gräbern und Ruinen, ein Himmelsdrache bewacht einen, und auf großen Auktionen wollen ihn alle.")),
    (("Fighting", "Kämpfen"), ("Unroll a scroll with a right-click and study it to learn its technique, then put it on a key in the Techniques tab. Practice makes it stronger and cheaper, and so does every realm you rise above it. Its last form needs practice.\nRaise your guard just before a hit to parry it completely. Flash Step avoids any blow. From Qi Transformation on, sprint to run up walls and across water.",
        "Rolle eine Schriftrolle mit Rechtsklick auf, studiere sie und lege ihre Technik im Reiter Techniken auf eine Taste. Übung macht sie stärker und billiger, ebenso jede Stufe, die du über ihr stehst. Ihre letzte Form braucht Übung.\nHebe die Deckung kurz vor einem Treffer, um ihn ganz zu parieren. Der Blitzschritt weicht jedem Schlag aus. Ab Qi-Wandlung läufst du sprintend Wände hoch und über Wasser.")),
    (("The Jianghu", "Das Jianghu"), ("The Jianghu world type holds six regions. Mountains and forests are rich in Qi, the Ashen Wasteland is thin, and the Blood Marsh is dense but poisons the mind.\nTowns, shrines, tombs and bandit forts hide manuals, scrolls and spirit stones. The farther you travel, the stronger those you meet.",
        "Der Welttyp Jianghu hat sechs Regionen. Berge und Wälder sind reich an Qi, das Aschenödland ist karg, und der Blutsumpf ist dicht, vergiftet aber den Geist.\nStädte, Schreine, Gräber und Festungen bergen Schriften, Rollen und Geiststeine. Je weiter du reist, desto stärker sind alle, die du triffst.")),
    (("Cities and Their Stories", "Städte und ihre Geschichten"), ("Every village, town and city has a name and a history. Read the chronicle stone near its middle, or ask the people who live there.\nThe size shows the realm: villages are for Body Tempering, great cities for Qi Transformation. The Imperial Capital is a place for Golden Cores, and above the clouds the cities are greater still.",
        "Jedes Dorf und jede Stadt hat einen Namen und eine Geschichte. Lies den Chronikstein nahe der Mitte oder frag die Leute, die dort wohnen.\nDie Größe zeigt die Stufe: Dörfer passen zur Körperstählung, große Städte zur Qi-Wandlung. Die Kaiserliche Hauptstadt ist ein Ort für Goldene Kerne, und über den Wolken sind die Städte noch größer.")),
    (("Where You Were Born", "Wo du geboren wurdest"), ("Heaven decides who you are and in which village, town or city you wake up. It is different in every world, and few are born above. The rich have stones and scrolls, the poor often have the stronger body.\nThose born in the Spirit World begin on a higher realm, among far stronger enemies. The gate lets them pass at any time.\nYour family stays at home. Talk to them if you do not know where to go.",
        "Der Himmel entscheidet, wer du bist und in welchem Dorf oder welcher Stadt du aufwachst. Das ist in jeder Welt anders, und nur wenige werden oben geboren. Die Reichen haben Steine und Schriftrollen, die Armen oft den stärkeren Körper.\nWer in der Geisterwelt geboren wurde, beginnt auf einer höheren Stufe, aber unter viel stärkeren Gegnern. Das Tor lässt dich dann jederzeit durch.\nDeine Familie bleibt zu Hause. Sprich mit ihr, wenn du nicht weiterweißt.")),
    (("Your Story", "Deine Geschichte"), ("In every settlement somebody may come up to you with a golden sign above their head. Talk to them and choose: there is no wrong answer, but every answer has consequences.\nThe Story page of this screen shows what you promised, how much time is left, and everything that has happened. If nothing is going on, ask people what is new.",
        "In jeder Siedlung kann jemand mit einem goldenen Zeichen über dem Kopf auf dich zukommen. Sprich mit ihnen und entscheide dich: Es gibt keine falsche Antwort, aber jede hat Folgen.\nDie Seite \"Story\" in diesem Menü zeigt, was du versprochen hast, wie viel Zeit bleibt und was bisher geschehen ist. Ist nichts los, frag die Leute, was es Neues gibt.")),
    (("Friends and Enemies", "Freunde und Feinde"), ("Some disasters announce themselves. If you do what is asked in time, they never happen. If you do not, be there to defend the city, or it will suffer.\nHouse Luan, the law and the Hollow Court remember what you do. Pay, apologise or fight before their anger grows too large, or knives will come at night.",
        "Manche Katastrophen kündigen sich an. Tust du rechtzeitig, was nötig ist, geschehen sie nie. Wenn nicht, sei da und verteidige die Stadt, sonst leidet sie.\nDas Haus Luan, das Gesetz und der Hohle Hof merken sich, was du tust. Zahle, entschuldige dich oder kämpfe, bevor ihr Zorn zu groß wird, sonst kommen nachts Messer.")),
    (("Spirit Beasts", "Geistbestien"), ("Foxes and boars leave you alone until you strike. Mist tigers hunt you. Their cores hold Qi, but raw power brings deviation.\nShould you ever meet a qilin, offer it a spirit herb.",
        "Füchse und Eber lassen dich in Ruhe, bis du zuschlägst. Nebeltiger jagen dich. Ihre Kerne enthalten Qi, doch rohe Kraft bringt Abweichung.\nTriffst du je ein Qilin, biete ihm ein Geistkraut an.")),
    (("Sects", "Sekten"), ("Use the Letter of the Jianghu to find a sect. Pass its trial, and you begin as a servant. Missions earn contribution, which raises your rank and pays for techniques in the library.\nMeditating on your sect's own grounds is faster. The sword sect and the cult attack each other's disciples on sight.",
        "Mit dem Brief des Jianghu findest du eine Sekte. Bestehst du ihre Prüfung, beginnst du als Diener. Missionen bringen Beitrag, der deinen Rang hebt und Techniken aus der Bibliothek bezahlt.\nAuf dem Boden deiner Sekte meditierst du schneller. Schwertsekte und Kult greifen Schüler der anderen Seite sofort an.")),
    (("Who Stands Before You", "Wer vor dir steht"), ("Look at the clothes. A disciple wears a token on the belt, and its colour shows the realm. An elder wears a crown, a cape and shoulder guards. A sect leader wears a tall crown, and the sign of the sect shines behind them. One, two or three diamonds stand before the names.\nA city lord sits on a dragon throne. Be polite.",
        "Achte auf die Kleidung. Schüler tragen eine Marke am Gürtel, deren Farbe die Stufe zeigt. Älteste tragen Krone, Umhang und Schulterstücke. Wer eine Sekte führt, trägt eine hohe Krone, und dahinter leuchtet das Zeichen der Sekte. Vor den Namen stehen eine, zwei oder drei Rauten.\nWer eine Stadt beherrscht, sitzt auf einem Drachenthron. Sei höflich.")),
    (("Treasure Halls", "Schatzhallen"), ("Sects and cities keep their best pieces on pedestals. Use a pedestal to see what lies there and what it costs. Cities want spirit stones. A sect sells only to its own people, for contribution.\nWhat is sold is gone. In a few days something else lies in its place.",
        "Sekten und Städte zeigen ihre besten Stücke auf Podesten. Benutze ein Podest, um zu sehen, was dort liegt und was es kostet. Städte wollen Geiststeine. Eine Sekte verkauft nur an ihre eigenen Leute, für Beitrag.\nWas verkauft ist, ist weg. In einigen Tagen liegt dort etwas anderes.")),
    (("Alchemy", "Alchemie"), ("Build an alchemy cauldron or use the one in a town. Every ingredient wants its own heat and leans to yin or yang. Add them in an order that keeps the balance, hold the fire, skim off what is impure, and close the ring at the end.\nThe purer the pill, the stronger it is and the less poison it leaves. Pills cause Qi deviation: meditate or take a Clear Mind Pill before it becomes dangerous.",
        "Baue einen Alchemiekessel oder nutze den in einer Stadt. Jede Zutat will ihre eigene Hitze und neigt zu Yin oder Yang. Gib sie so hinein, dass das Gleichgewicht hält, führe das Feuer, schöpfe Unreines ab und schließe am Ende den Ring.\nJe reiner die Pille, desto stärker ist sie und desto weniger Gift bleibt. Pillen verursachen Qi-Abweichung: Meditiere oder nimm eine Pille des klaren Geistes, bevor es gefährlich wird.")),
    (("Spirit Weapons", "Geistwaffen"), ("Made at a spirit forge, they never break. Heat the metal, strike each part as often as its marks say, and quench it at the right moment.\nDefeating worthy enemies raises a weapon's level. A ripe one can be forged to a higher grade, by you or, in a settlement, by a hired smith. Any weapon can be refined. At Heaven Grade its spirit awakens.",
        "In einer Geistschmiede gefertigt, brechen sie nie. Erhitze das Metall, triff jedes Stück so oft, wie seine Zeichen sagen, und schrecke es im rechten Moment ab.\nBesiegte würdige Gegner erhöhen die Stufe einer Waffe. Eine reife kann weiter veredelt werden, von dir oder in einer Siedlung gegen Lohn. Jede Waffe lässt sich verfeinern. Auf Himmelsstufe erwacht ihr Geist.")),
    *artisan.GUIDE, *arrays_texts.GUIDE, *city_texts.GUIDE,
    (("Talismans, Formations, Trade", "Talismane, Formationen, Handel"), ("Talismans hold a finished effect and need no Qi. A formation core runs on spirit stones: use it with an empty hand to choose between gathering Qi, protection and killing.\nMerchants in towns buy and sell for spirit stones, and the auction houses of the great cities offer five lots every day.",
        "Talismane enthalten eine fertige Wirkung und brauchen kein Qi. Ein Formationskern läuft mit Geiststeinen: Mit leerer Hand wählst du zwischen Qi-Sammlung, Schutz und Vernichtung.\nHändler in Städten handeln mit Geiststeinen, und die Auktionshäuser der großen Städte bieten jeden Tag fünf Lose.")),
    (("Golden Core", "Goldener Kern"), ("After Qi Transformation your Qi condenses into a core. When the tribulation ends, strike five times in rhythm: the better your timing, the better the core, forever.\nFrom then on you can ride your sword with [H]. Flying uses up Qi.",
        "Nach der Qi-Wandlung verdichtet sich dein Qi zu einem Kern. Endet die Prüfung, triff fünfmal den Takt: Je besser du triffst, desto besser wird der Kern, für immer.\nVon da an reitest du mit [H] auf deinem Schwert. Fliegen verbraucht Qi.")),
    (("War and the Sealed Gate", "Krieg und das versiegelte Tor"), ("The righteous sects and the Crimson Moon are at war. From Inner Disciple on you can take war missions and defend your sect.\nWith a Golden Core, ask your master or your letter about the Sealed Gate. Four chains hold it, each tied to a stele. Break their seals, then face the guardian.",
        "Die rechtschaffenen Sekten und der Purpurmond liegen im Krieg. Ab dem Rang Innerer Schüler kannst du Kriegsmissionen annehmen und deine Sekte verteidigen.\nMit einem goldenen Kern frage deinen Meister oder deinen Brief nach dem versiegelten Tor. Vier Ketten halten es, jede an einer Stele. Brich ihre Siegel und stelle dich dann dem Wächter.")),
    (("Your Own Sect", "Deine eigene Sekte"), ("From Qi Transformation on, craft a Sect Banner and place it where you want to live. Name it on an anvil first if you like. At the banner you accept disciples, give them work, buy plans for halls and invite friends.\nVictories, halls and strong disciples bring fame. Fame brings enemies too: defend your banner.",
        "Ab der Qi-Wandlung kannst du ein Sektenbanner herstellen und dort aufstellen, wo du leben willst. Am Amboss gibst du ihm vorher einen Namen. Am Banner nimmst du Schüler auf, verteilst Arbeit, kaufst Baupläne und lädst Freunde ein.\nSiege, Hallen und starke Schüler bringen Ruhm. Ruhm bringt auch Feinde: Verteidige dein Banner.")),
    (("The Spirit World", "Die Geisterwelt"), ("Behind the Sealed Gate lies a world of floating islands. Its weakest people carry a Golden Core. Falling off an island takes you back below.\nThe step to Nascent Soul is only possible there, and after the lightning you must defeat your inner demon. It uses the techniques on your own keys.",
        "Hinter dem versiegelten Tor liegt eine Welt aus schwebenden Inseln. Selbst die Schwächsten dort tragen einen goldenen Kern. Wer herunterfällt, landet wieder unten.\nDer Schritt zur Werdenden Seele gelingt nur dort, und nach den Blitzen musst du deinen inneren Dämon besiegen. Er benutzt die Techniken auf deinen eigenen Tasten.")),
    (("Soul and Domain", "Seele und Domäne"), ("A Nascent Soul can leave its body with [J] to scout. Your body stays behind unprotected. Once a day the soul saves you from death.\nA Domain Lord commands the ground itself. What a domain does depends on your spirit root.",
        "Eine Werdende Seele kann mit [J] den Körper verlassen, um zu spähen. Der Körper bleibt schutzlos zurück. Einmal am Tag rettet dich die Seele vor dem Tod.\nDomänenherren gebieten über den Boden selbst. Was eine Domäne bewirkt, hängt von deiner Geistwurzel ab.")),
    (("Those Above You", "Die über dir"), ("A higher realm shrugs off your blows. If an enemy's realm shows ???, run.\nRogue cultivators sometimes carry manuals. A better art changes everything.",
        "Eine höhere Stufe spürt deine Schläge kaum. Zeigt ein Gegner ??? als Stufe, dann lauf.\nAbtrünnige Kultivatoren tragen manchmal Schriften bei sich. Eine bessere Kunst ändert alles.")),
]
add("endlessheavens.configuration.", {"title": ("Endless Heavens Settings", "Endless-Heavens-Einstellungen"),
    "section.endlessheavens.server.toml": ("World Settings", "Welteinstellungen"), "section.endlessheavens.server.toml.title": ("World Settings", "Welteinstellungen"),
    "cultivationSpeed": ("Cultivation Speed", "Kultivierungstempo"), "weakerDamageFactor": ("Damage Factor Against Higher Realms", "Schadensfaktor gegen höhere Stufen"),
    "strongerDamageBonus": ("Damage Bonus Against Lower Realms", "Schadensbonus gegen niedrigere Stufen"), "tribulationDamage": ("Tribulation Damage", "Schaden der Himmelsprüfung"),
    "powerfulMobsHaveRealms": ("Powerful Mobs Have Realms", "Starke Kreaturen haben Stufen"),
    "birth": ("Birth", "Geburt"), "story": ("Tell the Story", "Geschichte erzählen"), "spaceCracks": ("Cracks in Space", "Risse im Raum")})

add("dialogue." + M, {"shop.known": ("You already know this.", "Das kennst du schon."), "shop.rank": ("Only from the rank of %s on.", "Erst ab dem Rang: %s."), "shop.too_few": ("The merchant takes them %s at a time.", "Der Händler nimmt sie nur je %s Stück."),
    "shop.name.library": ("Sect Library", "Bibliothek der Sekte"), "shop.name.pill_hall": ("Pill Hall", "Pillenhalle"), "treasure.city": ("Treasure Pavilion", "Schatzpavillon"), "treasure.sect": ("Treasure Hall: %s", "Schatzhalle: %s"), "treasure": ("A seal lies over it. Pay, and it opens.", "Ein Siegel liegt darüber. Zahle, und es öffnet sich."),
    "treasure.members": ("Only for those who belong to: %s", "Nur für Angehörige von: %s")})
add("message." + M, {"pedestal_empty": ("Sold. Something new will be put here in a few days.", "Verkauft. In einigen Tagen liegt hier etwas Neues.")})
add("screen." + M, {"bonuses": ("Bonuses", "Boni"), "shop.buy": ("Buy", "Kaufen"), "shop.sell": ("Sell", "Verkaufen"), "shop.balance.0": ("Spirit Stones", "Geiststeine"), "shop.balance.1": ("Contribution", "Beitrag"), "shop.each": ("Price", "Preis"), "shop.total": ("Total", "Gesamt"), "shop.owned": ("You have: %s", "Du hast: %s"), "shop.max": ("Max", "Max"),
    "shop.poor": ("You cannot afford this.", "Das kannst du dir nicht leisten."), "shop.nothing_goods": ("Sold out.", "Ausverkauft."), "shop.nothing_wanted": ("You carry nothing the merchant wants.", "Du hast nichts dabei, was der Händler haben will."), "shop.choose": ("Choose something on the left.", "Wähle links etwas aus."), "shop.back": ("Back", "Zurück"), "shop.leave": ("Farewell", "Lebewohl")})
add("item." + M, {"spirit_saber": ("Spirit Saber", "Geistsäbel"), "spirit_saber.text": ("Bites deeper into enemies that are already wounded.", "Beißt tiefer, wenn der Gegner schon verwundet ist."),
    "spirit_glaive": ("Spirit Glaive", "Geistglefe"), "spirit_glaive.text": ("A long arm and a heavy blade.", "Ein langer Arm und eine schwere Klinge."), "spirit_dagger": ("Spirit Dagger", "Geistdolch"), "spirit_dagger.text": ("Quick, and deadly from behind.", "Schnell, und tödlich von hinten."),
    "spirit_hammer": ("Spirit Hammer", "Geisthammer"), "spirit_hammer.text": ("Slow. Armor means nothing to it, it throws people about.", "Langsam. Rüstung hält ihn nicht auf, und er wirft Leute umher."),
    "spirit_staff": ("Spirit Staff", "Geiststab"), "spirit_staff.text": ("Every blow brings back some Qi.", "Jeder Schlag bringt etwas Qi zurück."), "spirit_flute": ("Spirit Flute", "Geistflöte"), "spirit_flute.text": ("Hardly a weapon, but techniques follow its tune. Calms the Qi inside.", "Kaum eine Waffe, doch die Techniken folgen ihrer Melodie. Beruhigt das Qi im Innern."),
    "cloud_parting_sword": ("Cloud-Parting Sword", "Wolkenteiler"), "cloud_parting_sword.text": ("The first patriarch of Azure Cloud cut the sky open with it, to see what was behind.", "Der erste Patriarch der Azurwolke schnitt damit den Himmel auf, um zu sehen, was dahinter liegt."),
    "thousand_night_fang": ("Thousand Night Fang", "Zahn der tausend Nächte"), "thousand_night_fang.text": ("Nobody who has seen it drawn has said so.", "Niemand, der sah, wie er gezogen wurde, hat davon erzählt."),
    "moon_drinker": ("Moon Drinker", "Mondtrinker"), "moon_drinker.text": ("It is only pale after it was cleaned.", "Blass ist er nur, wenn er frisch geputzt wurde."), "mountain_heart": ("Mountain Heart", "Bergherz"), "mountain_heart.text": ("Forged from the last warm stone of a dead volcano.", "Geschmiedet aus dem letzten warmen Stein eines toten Vulkans."),
    "evergreen_fan": ("Evergreen Fan", "Immergrüner Fächer"), "evergreen_fan.text": ("Its leaves have not wilted in three hundred years.", "Seine Blätter sind seit dreihundert Jahren nicht verwelkt."), "ninth_dawn": ("Ninth Dawn", "Neunte Dämmerung"), "ninth_dawn.text": ("Eight suns went out. This is what was left of them.", "Acht Sonnen erloschen. Das ist, was von ihnen blieb."),
    "iron_jian": ("Iron Straight Sword", "Eisernes Schwert"), "iron_dao": ("Iron Saber", "Eiserner Säbel"), "iron_qiang": ("Iron Spear", "Eiserner Speer")})
# --- 1.3: constitutions and the ceremony ----------------------------------------------------------
BODIES = {"mortal": (("Mortal Body", "Sterblicher Körper"), ("Nothing special. Such people learn to work, and learn well.", "Nichts Besonderes. Solche Menschen lernen zu arbeiten, und sie lernen gut.")),
    "iron_bones": (("Iron Bone Body", "Eisenknochenkörper"), ("Dense bones that turn blades aside.", "Dichte Knochen, an denen Klingen abgleiten.")),
    "clear_vessel": (("Clear Vessel Body", "Körper des klaren Gefäßes"), ("Qi finds room everywhere and settles quickly.", "Qi findet überall Platz und sammelt sich schnell.")),
    "swift_wind": (("Swift Wind Body", "Körper des schnellen Windes"), ("Light on the feet, and quick with every technique.", "Leichte Füße, und jede Technik geht schneller von der Hand.")),
    "hundred_poisons": (("Hundred Poisons Body", "Körper der hundert Gifte"), ("No poison harms you, and your blows carry it.", "Kein Gift schadet dir, und deine Schläge tragen es in sich.")),
    "scorching_sun": (("Scorching Sun Body", "Körper der sengenden Sonne"), ("Whoever you strike burns. Fire hardly touches you.", "Wen du triffst, der brennt. Feuer berührt dich kaum.")),
    "cold_moon": (("Cold Moon Body", "Körper des kalten Mondes"), ("Your blows slow the blood. Under the night sky your Qi returns faster.", "Deine Schläge lassen das Blut stocken. Unter dem Nachthimmel kehrt dein Qi schneller zurück.")),
    "thunder_marrow": (("Thunder Marrow Body", "Donnermark-Körper"), ("Lightning knows you. Tribulations hurt far less.", "Der Blitz kennt dich. Prüfungen des Himmels schmerzen viel weniger.")),
    "ember_phoenix": (("Ember Phoenix Body", "Glutphönix-Körper"), ("Close to death your wounds begin to close.", "Dem Tode nah beginnen sich deine Wunden zu schließen.")),
    "dragon_blood": (("Dragon Blood Body", "Drachenblut-Körper"), ("An old drop of blood that remembers how to rule the sky.", "Ein alter Tropfen Blut, der noch weiß, wie man den Himmel beherrscht.")),
    "primal_chaos": (("Primal Chaos Body", "Körper des Urchaos"), ("Qi comes on its own, and some blows pass through you as if you were not there.", "Qi kommt von selbst, und manche Schläge gehen durch dich hindurch, als wärst du nicht da."))}
for k, (n, d) in BODIES.items(): add("constitution." + M, {k: n, k + ".text": d})
add("constitution." + M, {"rarity.0": ("Ordinary", "Gewöhnlich"), "rarity.1": ("Good", "Gut"), "rarity.2": ("Rare", "Selten"), "rarity.3": ("Precious", "Kostbar"), "rarity.4": ("Once in a thousand years", "Einmal in tausend Jahren"),
    "step.0": ("asleep", "schlafend"), "step.1": ("awake", "erwacht"), "step.2": ("complete", "vollendet")})
add("message." + M, {"body_found": ("The stone looks deeper, into flesh and bone: %s (%s)", "Der Stein blickt tiefer, in Fleisch und Knochen: %s (%s)"), "body_forged": ("Your bones have broken and grown together anew: %s (%s)", "Deine Knochen sind gebrochen und neu zusammengewachsen: %s (%s)"),
    "body_step.1": ("Something in your body wakes up: %s!", "Etwas in deinem Körper erwacht: %s!"), "body_step.2": ("Your constitution is complete: %s!", "Deine Konstitution ist vollendet: %s!")})
add("screen." + M, {"ceremony.start": ("The testing stone wakes", "Der Prüfstein erwacht"), "ceremony.rune": ("The runes answer you", "Die Runen antworten dir"), "ceremony.silence": ("Nobody breathes", "Niemand atmet"),
    "ceremony.reveal": ("Your spirit root", "Deine Geistwurzel"), "ceremony.body": ("Your spirit root and your body", "Deine Geistwurzel und dein Körper"), "ceremony.left": ("The light goes out", "Das Licht erlischt"),
    "ceremony.result": ("%2$s \u00b7 %1$s", "%2$s \u00b7 %1$s"), "body_kind": ("Constitution", "Konstitution"), "body_unknown": ("Unknown", "Unbekannt"), "body_step": ("%s (%s)", "%s (%s)"),
    "body_next": ("Grows stronger at %s body training", "Wird bei %s Körperstählung stärker"), "body_untested": ("Only a testing stone can see what you were born with.", "Nur ein Prüfstein kann sehen, womit du geboren wurdest.")})
add("dialogue." + M, {"crowd.body.0": ("Did you see that? Not only the root. The body too!", "Habt ihr das gesehen? Nicht nur die Wurzel. Auch der Körper!"), "crowd.body.1": ("My grandfather told me about bodies like that. I thought he was drunk.", "Mein Großvater hat mir von solchen Körpern erzählt. Ich dachte, er sei betrunken."),
    "crowd.body.2": ("Do not shake %s's hand. You do not know what it does.", "Gebt %s lieber nicht die Hand. Wer weiß, was sie tut.")})

def finish():
    GUIDE.extend(pastimes.GUIDE)
    for i, (title, text) in enumerate(GUIDE):
        T[f"guide.{M}{i}.title"] = title
        T[f"guide.{M}{i}.text"] = text
    return T

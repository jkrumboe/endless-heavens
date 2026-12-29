"""Texts of the wild: beasts that go with people, nests and tides, old herbs, veins with owners and medicinal baths."""
import openheaven, starsea, wild

M = "endlessheavens."

def names(add):
    add("entity." + M, {**wild.BEASTS, **starsea.BEASTS, **openheaven.BEASTS})
    add("entity." + M, {"tide_leader": ("%s, Leader of the Tide", "%s, Haupt der Flut")})
    add("item." + M, {k + "_spawn_egg": (en + " Spawn Egg", de + "-Spawn-Ei") for k, (en, de) in {**wild.BEASTS, **starsea.BEASTS, **openheaven.BEASTS}.items()})
    add("block." + M, wild.HERBS)
    add("block." + M, {"beast_nest": ("Beast Nest", "Bestiennest"), "vein_stone": ("Vein Stone", "Aderstein"), "bath_tub": ("Bath Tub", "Badezuber")})
    add("item." + M, {"beast_whistle": ("Beast Whistle", "Bestienpfeife"), "beast_whistle.text": ("Calls the beasts that have chosen you, or sends them home", "Ruft die Bestien, die dich gewählt haben, oder schickt sie heim"),
        "iron_bone_bath": ("Iron Bone Bath", "Eisenknochenbad"), "snow_lotus_bath": ("Snow Lotus Bath", "Schneelotusbad"), "dragon_blood_bath": ("Dragon Blood Bath", "Drachenblutbad")})
    add("pill." + M, {"iron_bone_bath": ("Pour it into a bath tub and sit down. Trains the body.", "Gieß es in einen Badezuber und setz dich hinein. Übt den Körper."),
        "snow_lotus_bath": ("Pour it into a bath tub and sit down. Calms the Qi, heals, and clears the mind.", "Gieß es in einen Badezuber und setz dich hinein. Beruhigt das Qi, heilt und klärt den Geist."),
        "dragon_blood_bath": ("Pour it into a bath tub and sit down. Trains the body twice as hard, and it hurts.", "Gieß es in einen Badezuber und setz dich hinein. Übt den Körper doppelt so stark, und es tut weh.")})
    add("role." + M, {"traveller.keeper": ("Keeper", "Wache"), "vein_keeper": ("Vein Keeper: %s", "Aderwache: %s"), "vein_challenger": ("Vein Challenger", "Herausforderung um die Ader")})

def herbs(add):
    add("herb." + M, {"name.1": ("Ten-Year %s", "%s (10 Jahre)"), "name.2": ("Hundred-Year %s", "%s (100 Jahre)"), "name.3": ("Thousand-Year %s", "%s (1000 Jahre)"),
        "text.0": ("Young. Planted where Qi is dense, it grows old quickly.", "Jung. In dichtem Qi gepflanzt, wird es schnell alt."),
        "text.1": ("Makes pills a little better", "Macht Pillen etwas besser"), "text.2": ("Makes pills better, and one more of them", "Macht Pillen besser, und eine mehr"),
        "text.3": ("Makes pills much better, and two more of them. A treasure.", "Macht Pillen viel besser, und zwei mehr. Ein Schatz.")})
    add("screen." + M + "craft.", {"old_herbs": ("Old herbs", "Alte Kräuter"), "old_herbs.text": ("On: your oldest herbs go into the cauldron. Better pills, and more of them. Off: the youngest are used.",
        "An: Deine ältesten Kräuter kommen in den Kessel. Bessere Pillen, und mehr davon. Aus: Die jüngsten werden genommen.")})

OFFERS = {
    "spirit_fox": ("It walks around you once, sits down on your shoe and looks up. Apparently it has been decided.", "Es geht einmal um dich herum, setzt sich auf deinen Schuh und schaut hoch. Offenbar ist es beschlossen."),
    "mist_tiger": ("The mist parts. It could have been behind you all this time. It lowers its head, just a little.", "Der Nebel teilt sich. Es hätte die ganze Zeit hinter dir sein können. Der Kopf senkt sich, nur ein wenig."),
    "ironback_boar": ("It snorts and pushes its forehead against your knee. You stay on your feet. That seems to count.", "Es schnaubt und drückt die Stirn gegen dein Knie. Du bleibst stehen. Das scheint zu zählen."),
    "qilin": ("The grass where it stands is not bent. It has looked at many people, and gone on. This time it stays.", "Das Gras unter den Hufen ist nicht geknickt. Es hat viele Menschen angesehen und ist weitergegangen. Diesmal bleibt es."),
    "mirror_tortoise": ("In its shell you see the sky, and yourself in front of it. It has time. It asks whether you do too.", "In seinem Panzer siehst du den Himmel und dich davor. Es hat Zeit. Es fragt, ob du auch welche hast."),
    "cloud_crane": ("It spreads its wings and does not fly away. Something in the way it stands says: get on.", "Es breitet die Flügel aus und fliegt nicht fort. Etwas an seiner Haltung sagt: Steig auf."),
    "star_deer": ("The herd has gone on. This one has stayed, and small lights move in its antlers.", "Die Herde ist weitergezogen. Eines ist geblieben, und in seinem Geweih wandern kleine Lichter."),
    "moon_hare": ("It has eaten from your hand and now sits in your bag. It knows where more of that grows.", "Es hat dir aus der Hand gefressen und sitzt nun in deiner Tasche. Es weiß, wo mehr davon wächst."),
    "frost_wolf": ("It lays its muzzle on the ground before you. Somewhere the pack howls, and it does not answer.", "Es legt die Schnauze vor dir auf den Boden. Irgendwo heult das Rudel, und es antwortet nicht."),
    "marsh_serpent": ("It has wound itself around you once and not squeezed. From a serpent that is a long speech.", "Es hat sich einmal um dich gelegt und nicht zugedrückt. Für eine Schlange ist das eine lange Rede."),
}
GIFTS = {
    "spirit_fox": ("At your side: your Qi comes back faster.", "An deiner Seite: Dein Qi kommt schneller zurück."),
    "mist_tiger": ("At your side: you strike harder when badly hurt.", "An deiner Seite: Schwer verletzt schlägst du härter zu."),
    "ironback_boar": ("At your side: wounded, you can take more.", "An deiner Seite: Verwundet hältst du mehr aus."),
    "qilin": ("At your side: your Qi grows calm.", "An deiner Seite: Dein Qi wird ruhig."),
    "mirror_tortoise": ("At your side: you can breathe under water. It carries you across lakes.", "An deiner Seite: Du kannst unter Wasser atmen. Es trägt dich über Seen."),
    "cloud_crane": ("At your side: you never fall hard. It carries you through the sky.", "An deiner Seite: Du fällst nie hart. Es trägt dich durch den Himmel."),
    "star_deer": ("At your side: your steps are light, as long as nobody fights.", "An deiner Seite: Dein Schritt ist leicht, solange niemand kämpft."),
    "moon_hare": ("At your side: it finds herbs, and a light shows you where.", "An deiner Seite: Es findet Kräuter, und ein Licht zeigt dir, wo."),
    "frost_wolf": ("At your side: you see enemies through walls.", "An deiner Seite: Du siehst Feinde durch Wände."),
    "marsh_serpent": ("At your side: no poison stays in your blood.", "An deiner Seite: Kein Gift bleibt in deinem Blut."),
}

def companions(add):
    d = {f"beast.offer.{k}": v for k, v in OFFERS.items()}
    d.update({f"beast.gift.{k}": v for k, v in GIFTS.items()})
    d.update({
        "beast.too_weak": ("%s trusts you, but does not follow anybody weaker than itself. Come back when you have reached %s.", "%s vertraut dir, folgt aber niemandem, der schwächer ist. Komm wieder, wenn du dies erreicht hast: %s."),
        "beast.too_many": ("%1$s looks at the tracks behind you. %3$s beasts already go with you, and that is enough. You would have to let one go.", "%1$s betrachtet die Spuren hinter dir. Schon %3$s Bestien gehören zu dir, und das ist genug. Du müsstest eine gehen lassen."),
        "beast.page": ("%s\n%s, %s%% of the way to the next realm", "%s\n%s, zu %s%% auf dem Weg zum nächsten Reich"),
        "beast.free": ("Let %s go for good? It will not come back.", "%s für immer gehen lassen? Es kommt nicht zurück."),
        "beast.none": ("You blow, and only the wind answers. No beast has chosen you yet. Offer them what they like to eat, heal them when they are hurt, or defeat them while sneaking, and they will live.",
            "Du pfeifst, und nur der Wind antwortet. Noch hat dich keine Bestie gewählt. Gib ihnen, was sie gern fressen, heile sie, wenn sie verletzt sind, oder besiege sie schleichend, dann bleiben sie am Leben."),
        "beast.list": ("Whom do you call?", "Nach wem pfeifst du?"),
        "beast.line.here": ("%s (%s), at your side", "%s (%s), an deiner Seite"), "beast.line.ready": ("%s (%s), waits for you", "%s (%s), wartet auf dich"),
        "beast.line.rests": ("%s (%s), rests for %s more hours", "%s (%s), ruht noch %s Stunden"),
        "option.beast_take": ("Come with me.", "Komm mit mir."), "option.beast_later": ("Not today.", "Heute nicht."), "option.beast_wait": ("Wait here", "Warte hier"), "option.beast_follow": ("Follow me", "Folge mir"),
        "option.beast_home": ("Go and rest", "Geh dich ausruhen"), "option.beast_call": ("Come to me", "Komm zu mir"), "option.beast_free": ("Let it go for good", "Für immer gehen lassen"), "option.beast_free_yes": ("Farewell.", "Leb wohl.")})
    add("dialogue." + M, d)
    add("message." + M, {
        "beast_taken": ("It already has its person", "Es gehört schon zu jemandem"), "beast_full": ("%s is not hungry right now", "%s hat gerade keinen Hunger"),
        "trust.0": ("%s eats, and does not let you out of its sight", "%s frisst und lässt dich nicht aus den Augen"), "trust.1": ("%s comes a step closer", "%s kommt einen Schritt näher"), "trust.2": ("%s almost trusts you", "%s vertraut dir fast"),
        "beast_joined": ("goes with you from now on", "geht ab jetzt mit dir"), "beast_bound": ("%s has chosen you. Sneak and right-click to talk to it. With the whistle you call it from afar.", "%s hat dich gewählt. Mit Schleichen und Rechtsklick sprichst du mit ihm. Mit der Pfeife rufst du es aus der Ferne."),
        "territory": ("%s growls. Somewhere here is its nest.", "%s knurrt. Hier irgendwo ist das Nest."), "beast_waits_for_you": ("%s will not go further than you", "%s geht nicht weiter als du"),
        "beast_grows": ("%s grows: %s%% to the next realm", "%s wächst: %s%% zum nächsten Reich"), "beast_freed": ("%s looks back once, and is gone.", "%s sieht sich einmal um und ist fort."),
        "beast_fell": ("%s has been badly hurt and has crept home. In half a day it can come again.", "%s wurde schwer verletzt und hat sich heimgeschleppt. In einem halben Tag kann es wiederkommen."),
        "beast_rose": ("your companion has risen", "deine Bestie ist aufgestiegen"), "beast_risen": ("%s has reached a new realm: %s", "%s hat ein neues Reich erreicht: %s"),
        "beast_yields": ("%s gives up. You let it live.", "%s gibt auf. Du lässt es am Leben."),
        "ride": ("You ride. Jump to let it leap, sneak to get off.", "Du reitest. Springen lässt es springen, Schleichen steigt ab."),
        "ride_crane": ("It flies where you look, as long as you hold forward. Sneak to get off, best on the ground.", "Es fliegt, wohin du schaust, solange du nach vorn drückst. Schleichen steigt ab, am besten am Boden."),
        "nest_robbed": ("Something has noticed that", "Das ist nicht unbemerkt geblieben")})
    add("news." + M, {"beast_bound": ("%s has been seen with a beast that nobody holds on a leash: %s.", "%s wurde mit einer Bestie gesehen, die niemand an der Leine führt: %s."), "the_wild": ("the open land", "das offene Land"),
        "tide_won": ("%s has stopped a beast tide. Place: %s.", "%s hat eine Bestienflut aufgehalten. Ort: %s."), "tide_passed": ("A beast tide has swept through. Place: %s. The fields will need a year.", "Eine Bestienflut ist durchgezogen. Ort: %s. Die Felder brauchen ein Jahr.")})

def tides(add):
    add("message." + M, {"tide": ("Beast Tide", "Bestienflut"), "tide_sub": ("the ground trembles", "der Boden bebt"),
        "tide_warning": ("Birds rise, and the ground trembles: a beast tide is coming (%s). Within a minute it will be here. Get ready, or get far away.", "Vögel fliegen auf, und der Boden bebt: Eine Bestienflut kommt (%s). In einer Minute ist sie hier. Mach dich bereit, oder geh weit fort."),
        "tide_warning_town": ("The bell of %2$s is ringing: a beast tide is coming (%1$s)! Within a minute it will be here. Whoever can fight is needed.", "Die Glocke läutet (%2$s): Eine Bestienflut kommt (%1$s)! In einer Minute ist sie hier. Wer kämpfen kann, wird gebraucht."),
        "tide_near": ("They are almost here", "Sie sind fast da"), "tide_wave.1": ("The first ones break out of the dust", "Die ersten brechen aus dem Staub"), "tide_wave.2": ("More are coming", "Es kommen mehr"), "tide_wave.3": ("Their leader is among them", "Ihr Haupt ist unter ihnen"),
        "tide_passed": ("The tide has moved on.", "Die Flut ist weitergezogen."), "tide_won": ("It is quiet again. You have stopped the tide: %s spirit stones, beast cores, and a name people will remember.", "Es ist wieder still. Du hast die Flut aufgehalten: %s Geiststeine, Bestienkerne und ein Name, den man sich merkt."),
        "tide_won_town": ("It is quiet again. %2$s thanks you: %1$s spirit stones, beast cores, and an open door.", "Es ist wieder still. Der Dank kommt von allen (%2$s): %1$s Geiststeine, Bestienkerne und eine offene Tür.")})

def veins(add):
    add("vein." + M, {"nobody": ("nobody", "niemand"), "beast": ("a beast", "eine Bestie"), "grade.1": ("weak vein", "schwache Ader"), "grade.2": ("strong vein", "starke Ader"), "grade.3": ("great vein", "große Ader")})
    add("dialogue." + M, {
        "vein.free": ("A %1$s, and it belongs to nobody. If you put your hand on the stone, it is yours: denser Qi for you, and spirit stones every day. But others will want it too. You can hold up to %2$s.",
            "Hier liegt eine Ader (%1$s), und sie gehört niemandem. Legst du die Hand auf den Stein, gehört sie dir: dichteres Qi für dich und jeden Tag Geiststeine. Aber auch andere werden sie wollen. Du kannst bis zu %2$s halten."),
        "vein.free_weak": ("A %1$s, and it belongs to nobody. Everybody may sit here. To hold it you must have awakened your Qi.", "Hier liegt eine Ader (%1$s), und sie gehört niemandem. Alle dürfen hier sitzen. Um sie zu halten, muss dein Qi erwacht sein."),
        "vein.free_enough": ("A %1$s, and it belongs to nobody. But you already hold %2$s veins, and nobody can be everywhere.", "Hier liegt eine Ader (%1$s), und sie gehört niemandem. Aber du hältst schon %2$s Adern, und niemand kann überall sein."),
        "vein.own": ("Your vein (%s). It knows you, and Qi gathers here faster for you. Spirit stones that have grown: %s.", "Deine Ader (%s). Sie kennt dich, und das Qi sammelt sich hier schneller für dich. Gewachsene Geiststeine: %s."),
        "vein.own_challenged": ("Your vein (%s), and somebody wants to take it from you. They are waiting near the stone. Grown spirit stones: %s.", "Deine Ader (%s), und jemand will sie dir nehmen. Der Kampf wartet beim Stein. Gewachsene Geiststeine: %s."),
        "vein.beast": ("Claw marks in the stone. This vein (%s) belongs to a beast, and it is not far. If it is gone or goes with you, the vein is free.", "Krallenspuren im Stein. Diese Ader (%s) gehört einer Bestie, und sie ist nicht weit. Ist sie fort oder geht sie mit dir, ist die Ader frei."),
        "vein.player": ("This vein (%s) belongs to %s. Better ask first.", "Diese Ader (%s) gehört %s. Frag lieber vorher."),
        "vein.held": ("A seal is on the stone. This vein (%s) belongs to: %s. Strangers pay to sit here, or talk to the keeper.", "Auf dem Stein ist ein Siegel. Diese Ader (%s) gehört: %s. Fremde zahlen, um hier zu sitzen, oder sprechen mit der Wache."),
        "vein.welcome": ("A seal is on the stone. This vein (%s) belongs to: %s. Today you may sit here.", "Auf dem Stein ist ein Siegel. Diese Ader (%s) gehört: %s. Heute darfst du hier sitzen."),
        "vein.paid": ("Good. Until tomorrow nobody will disturb you. (%s)", "Gut. Bis morgen stört dich niemand. (%s)"),
        "vein.keeper": ("This vein belongs to: %s. A day costs %s spirit stones, for everybody. Without that nobody sits here.", "Diese Ader gehört: %s. Ein Tag kostet %s Geiststeine, für alle. Ohne das sitzt hier niemand."),
        "vein.keeper_welcome": ("You are welcome here. (%s) Sit down, I will keep watch.", "Du bist hier willkommen. (%s) Setz dich, ich halte Wache."),
        "vein.challenge": ("You want the vein itself? Then through me. If you win, I will go. But they will remember it: %s.", "Du willst die Ader selbst? Dann an mir vorbei. Gewinnst du, gehe ich. Aber vergessen wird man es dir nicht: %s."),
        "vein.keeper_won": ("That was not enough. Come back tomorrow, or bring spirit stones. (%s)", "Das hat nicht gereicht. Komm morgen wieder, oder bring Geiststeine. (%s)"),
        "vein.keeper_lost": ("Enough. The vein is yours, for as long as you can hold it. I will have to report this. (%s)", "Genug. Die Ader ist dein, solange du sie halten kannst. Ich werde das berichten müssen. (%s)"),
        "vein.challenger": ("So this is yours? I have been sitting on dry ground for ten years. Fight me for it.", "Das hier ist also deins? Ich sitze seit zehn Jahren auf trockenem Boden. Kämpf mit mir darum."),
        "vein.challenger_won": ("I will take good care of it.", "Ich werde gut darauf achten."), "vein.challenger_lost": ("Then ten more years. Others will come. Do not grow lazy.", "Dann noch einmal zehn Jahre. Es werden andere kommen. Werde nicht träge."),
        "vein.nothing": ("There is nothing more to settle here.", "Hier gibt es nichts mehr zu klären."), "vein.give_up": ("Take your hand off the stone? Then the vein belongs to nobody again.", "Die Hand vom Stein nehmen? Dann gehört die Ader wieder niemandem."),
        "option.vein_claim": ("Put your hand on the stone", "Die Hand auf den Stein legen"), "option.vein_collect": ("Collect %s spirit stones", "%s Geiststeine einsammeln"), "option.vein_give_up": ("Give up the vein", "Die Ader aufgeben"), "option.vein_give_up_yes": ("Let it go", "Loslassen"),
        "option.vein_pay": ("Pay for today (%s spirit stones)", "Für heute zahlen (%s Geiststeine)"), "option.vein_challenge": ("I want the vein.", "Ich will die Ader."), "option.vein_challenge_yes": ("Then fight!", "Dann kämpfe!"),
        "option.vein_defend": ("Try it.", "Versuch es."), "option.vein_yield": ("Take it. It is yours.", "Nimm sie. Sie gehört dir."), "option.vein_not_yet": ("Give me a moment.", "Einen Moment noch.")})
    add("message." + M, {"vein_silent": ("The stone is silent", "Der Stein schweigt"), "vein_yours": ("The vein is yours. Come back for the spirit stones that grow here, and when somebody challenges you.", "Die Ader gehört dir. Komm wieder, um die Geiststeine zu holen, die hier wachsen, und wenn dich jemand herausfordert."),
        "vein_free_now": ("The beast no longer holds this vein. The stone waits for a hand.", "Die Bestie hält diese Ader nicht mehr. Der Stein wartet auf eine Hand."), "vein_warning": ("%s: \"This vein has an owner. Pay %s spirit stones, or sit somewhere else.\"", "%s: \"Diese Ader gehört jemandem. Zahl %s Geiststeine, oder setz dich woanders hin.\""),
        "vein_thrown_out": ("%s: \"I did warn you.\"", "%s: \"Ich habe dich gewarnt.\""), "vein_challenged": ("A messenger bird: somebody claims your vein at %s, %s. If you are not there by tomorrow evening, it is lost.", "Ein Botenvogel: Jemand beansprucht deine Ader bei %s, %s. Bist du bis morgen Abend nicht dort, ist sie verloren."),
        "vein_challenger_here": ("%s stands beside your stone and is waiting for you.", "%s: Jemand steht an deinem Stein und wartet auf dich."), "vein_lost": ("One of your veins now has another owner.", "Eine deiner Adern gehört nun jemand anderem.")})
    add("news." + M, {"vein_taken": ("%s holds a spirit vein now (%s). Let us see for how long.", "%s hält jetzt eine Geistader (%s). Mal sehen, wie lange."), "vein_defended": ("%s has defended a spirit vein.", "%s hat eine Geistader verteidigt."), "vein_lost": ("%s has lost a spirit vein.", "%s hat eine Geistader verloren.")})

def baths(add):
    add("message." + M, {"bath_not_drunk": ("Not for drinking: pour it into a bath tub", "Nicht zum Trinken: Gieß es in einen Badezuber"), "bath_full": ("The tub is already full", "Der Zuber ist schon voll"), "bath_empty": ("The tub is empty. Water would do, medicine would be better.", "Der Zuber ist leer. Wasser geht, Medizin wäre besser."),
        "bath_again": ("You have bathed today. Now it only does a little.", "Du hast heute schon gebadet. Jetzt hilft es nur noch wenig."), "bath_burns": ("It burns to the bone. Stay as long as you can bear it.", "Es brennt bis auf die Knochen. Bleib, solange du es aushältst.")})

def settings(add):
    add("endlessheavens.configuration.", {"beasts": ("Beasts in the Wild", "Bestien in der Wildnis"), "beastTides": ("Days Between Beast Tides", "Tage zwischen Bestienfluten"), "herbGrowth": ("How Fast Herbs Grow Old", "Wie schnell Kräuter altern"), "veinOwners": ("Veins with Owners", "Adern mit Besitzern")})

GUIDE = {
    50: (("A Beast at Your Side", "Eine Bestie an deiner Seite"),
        ("Beasts choose their person. Offer them what they like: meat, fish or herbs. Give them time between meals. A healing pill for a wounded one counts double, and if you sneak while fighting, a beaten beast gives up instead of dying.\nUp to three can belong to you, one goes with you. It fights, grows through battles, meditation and beast cores, and helps in its own way. If it falls, it rests for half a day.\nRight-click to ride, sneak and right-click to talk, and call it with the whistle.",
         "Bestien wählen ihren Menschen. Gib ihnen, was sie mögen: Fleisch, Fisch oder Kräuter. Lass ihnen Zeit dazwischen. Eine Heilpille für eine verletzte zählt doppelt, und kämpfst du schleichend, gibt eine besiegte Bestie auf, statt zu sterben.\nBis zu drei können zu dir gehören, eine geht mit dir. Sie kämpft, wächst durch Kämpfe, Meditation und Bestienkerne und hilft auf ihre Art. Fällt sie, ruht sie einen halben Tag.\nRechtsklick zum Reiten, Schleichen und Rechtsklick zum Reden, und mit der Pfeife rufst du sie.")),
    51: (("Nests and Beast Tides", "Nester und Bestienfluten"),
        ("In new land there are nests. Their owner growls first and attacks if you come closer. A nest holds beast cores and old herbs, and fills again after some days.\nNow and then the ground trembles: a beast tide. You have a minute to get ready or to leave. Three waves come from one side, the last with a leader. Whoever stops them is rewarded, and a town in their way will not forget it. Whoever goes away loses nothing.",
         "In neuem Land gibt es Nester. Wer dort wohnt, knurrt zuerst und greift an, wenn du näher kommst. In einem Nest liegen Bestienkerne und alte Kräuter, und nach einigen Tagen ist es wieder voll.\nAb und zu bebt der Boden: eine Bestienflut. Du hast eine Minute, um dich bereit zu machen oder zu gehen. Drei Wellen kommen von einer Seite, die letzte mit einem Haupt. Wer sie aufhält, wird belohnt, und eine Stadt auf ihrem Weg vergisst das nicht. Wer fortgeht, verliert nichts.")),
    52: (("Old Herbs and Baths", "Alte Kräuter und Bäder"),
        ("Planted herbs grow old: ten, a hundred, a thousand years. Where Qi is dense, that takes days. In thin Qi nothing happens. Picking them does not harm their age, and you can plant them again.\nWith the switch \"Old herbs\" your oldest ones go into the cauldron: better pills, and more.\nThe cauldron also makes medicinal baths. Pour one into a bath tub and sit down. The first bath of the day does its full work on the body.",
         "Gepflanzte Kräuter werden alt: zehn, hundert, tausend Jahre. In dichtem Qi dauert das nur Tage. In dünnem Qi geschieht nichts. Beim Pflücken behalten sie ihr Alter, und du kannst sie wieder pflanzen.\nMit dem Schalter \"Alte Kräuter\" kommen deine ältesten in den Kessel: bessere Pillen, und mehr.\nDer Kessel macht auch medizinische Bäder. Gieß eines in einen Badezuber und setz dich hinein. Das erste Bad am Tag wirkt voll auf den Körper.")),
    53: (("Whose Vein Is This?", "Wem gehört die Ader?"),
        ("Weak spirit veins are free for all. On strong ones stands a stone, and most belong to somebody: a sect, a family or a beast. Members and good friends may sit there, others pay for the day. Whoever ignores the keeper is thrown out.\nYou can fight the keeper for the vein, but its owner will think less of you. A vein of your own gives you denser Qi and spirit stones every day, for up to five days. Every few days somebody challenges you: you then have until the next evening to be there.",
         "Schwache Geistadern sind für alle da. Auf starken steht ein Stein, und die meisten gehören jemandem: einer Sekte, einer Familie oder einer Bestie. Wer dazugehört oder gut befreundet ist, darf dort sitzen, andere zahlen für den Tag. Wer nicht auf die Wache hört, fliegt hinaus.\nDu kannst mit der Wache um die Ader kämpfen, aber das kostet Ansehen beim Besitzer. Eine eigene Ader gibt dir dichteres Qi und jeden Tag Geiststeine, bis zu fünf Tage lang. Alle paar Tage fordert dich jemand heraus: Dann hast du bis zum nächsten Abend Zeit.")),
}

def run(add):
    names(add); herbs(add); companions(add); tides(add); veins(add); baths(add); settings(add)
    for n, (title, text) in GUIDE.items(): add(f"guide.{M}{n}.", {"title": title, "text": text})

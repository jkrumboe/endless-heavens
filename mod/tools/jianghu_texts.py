"""Everything that the living world of 1.8 says: nights in town, people on the way, roads, caravans, news and the great cultivators. English and German."""

E = "endlessheavens."

def nights(add):
    add("dialogue." + E, {
        "citizen.woken.0": ("What... who... is the house on fire? No? Then why are you standing at my bed?", "Was... wer... brennt das Haus? Nein? Warum stehst du dann an meinem Bett?"),
        "citizen.woken.1": ("I was just dreaming that I could fly. Now I am awake, and you want something.", "Gerade habe ich geträumt, ich könnte fliegen. Jetzt bin ich wach, und du willst etwas."),
        "citizen.woken.2": ("Shh! You will wake the whole street. Quickly then, what is it?", "Pst! Du weckst noch die ganze Straße. Also schnell, was gibt es?"),
        "citizen.woken.3": ("Cultivators. You need no sleep, so nobody else does either. Speak.", "Kultivatoren. Ihr braucht keinen Schlaf, also braucht ihn auch sonst niemand. Sprich."),
        "citizen.woken.child.0": ("Is it morning? Is it a festival? Are you a ghost?", "Ist es schon Morgen? Ist ein Fest? Bist du ein Geist?"), "citizen.woken.child.1": ("I was not asleep! I was only looking at my eyelids.", "Ich habe gar nicht geschlafen! Ich habe nur meine Augenlider angesehen."),
        "shop.closed.0": ("The head rises, and falls, and snores a little. A slate leans on the counter: \"Closed. Open again when the cock crows.\"", "Der Kopf hebt sich, senkt sich und schnarcht ein wenig. Auf dem Tresen lehnt eine Tafel: \"Geschlossen. Wieder offen, wenn der Hahn kräht.\""),
        "shop.closed.1": ("Fast asleep, one hand still on the cash box.", "Tief im Schlaf, eine Hand noch auf der Geldkassette."), "shop.closed.2": ("Something is mumbled about discounts. It is a nightmare, by the sound of it.", "Es wird etwas von Rabatt gemurmelt. Es klingt nach einem Albtraum."),
        "option.wake_merchant": ("Ring the bell on the counter (night prices)", "Die Glocke am Tresen läuten (Nachtpreise)"), "shop.night": ("In the middle of the night. Fine. But the candle costs extra.", "Mitten in der Nacht. Na gut. Aber die Kerze kostet extra."),
        "thief_caught.0": ("\"It fell into my hand all by itself!\" You get your %s spirit stones back, and a very tired smile.", "\"Der ist mir ganz von allein in die Hand gefallen!\" Du bekommst deine %s Geiststeine zurück, und ein sehr müdes Lächeln."),
        "thief_caught.1": ("\"You are fast. Nobody told me that you are fast.\" %s spirit stones change hands once more.", "\"Du bist schnell. Niemand hat mir gesagt, dass du schnell bist.\" %s Geiststeine wechseln noch einmal den Besitz.")})
    add("role." + E, {"pickpocket": ("Pickpocket", "Langfinger")})
    add("message." + E, {"knock": ("Something stirs inside. Somebody is getting up.", "Drinnen regt sich etwas. Jemand steht auf."), "thief_struck": ("Somebody bumps into you in the dark. Your purse is %s spirit stones lighter! A hand on the shoulder would be enough.", "Im Dunkeln rempelt dich jemand an. Dein Beutel ist um %s Geiststeine leichter! Eine Hand auf der Schulter würde genügen."),
        "thief_gone": ("The footsteps are gone. So are your spirit stones.", "Die Schritte sind fort. Deine Geiststeine auch.")})

def roads(add):
    add("block." + E, {"milestone": ("Milestone", "Meilenstein")})
    add("message." + E, {"moss": ("You scrape the moss from the characters...", "Du kratzt das Moos von den Zeichen...")})
    add("compass." + E, {str(i): t for i, t in enumerate((("North", "Norden"), ("North-east", "Nordosten"), ("East", "Osten"), ("South-east", "Südosten"), ("South", "Süden"), ("South-west", "Südwesten"), ("West", "Westen"), ("North-west", "Nordwesten")))})
    add("dialogue." + E, {
        "milestone": ("Red characters, painted over many times by many hands.\n\n%s\n%s", "Rote Zeichen, oft und von vielen Händen nachgemalt.\n\n%s\n%s"),
        "milestone.broken": ("Red characters, half gone. Below them somebody has scratched: \"The way is lost in the wild. Walk well.\"\n\n%s\n%s", "Rote Zeichen, halb vergangen. Darunter hat jemand geritzt: \"Der Weg verliert sich in der Wildnis. Geh behutsam.\"\n\n%s\n%s"),
        "milestone.line": ("%s: %s, %s steps", "%s: %s, %s Schritte"),
        "milestone.worn": ("Wind and rain have taken the characters. This stone names no place any more.", "Wind und Regen haben die Zeichen geholt. Dieser Stein nennt keinen Ort mehr.")})

def travellers(add):
    add("entity." + E, {"traveller": ("Traveller", "Reisende Person")})
    add("role." + E, {"traveller.wanderer": ("Wandering Cultivator", "Auf Wanderschaft"), "traveller.trader": ("Pedlar", "Fahrender Handel"), "traveller.monk": ("Mendicant Monk", "Bettelmönch"), "traveller.healer": ("Travelling Healer", "Heilkunst auf Reisen"),
        "traveller.hermit": ("Hermit", "Aus der Einsiedelei"), "traveller.leader": ("Caravan Leader", "Karawanenführung"), "traveller.guard": ("Caravan Guard", "Karawanenwache"), "traveller.master": ("Great Cultivator", "Große Kultivierende")})
    add("message." + E, {"toll": ("%1$s steps into your way: \"This is my road. It costs %2$s spirit stones.\" Talk, or draw.", "%1$s stellt sich dir in den Weg: \"Das ist meine Straße. Sie kostet %2$s Geiststeine.\" Rede, oder zieh."),
        "struck_traveller": ("You have struck somebody who had done nothing to you. People will hear of it.", "Du hast jemanden geschlagen, der dir nichts getan hat. Das wird sich herumsprechen.")})
    add("dialogue." + E, {
        "road.friendly.0": ("Well met! Three days, and you are the first who does not want to sell me anything.", "Sei gegrüßt! Drei Tage, und du willst mir als Erstes nichts verkaufen."),
        "road.friendly.1": ("A good road, a bad pair of boots. One of the two always goes wrong.", "Eine gute Straße, schlechte Stiefel. Eines von beiden geht immer schief."),
        "road.friendly.2": ("My master said: see the world, then come back. So far I have seen a lot of grass.", "In der Sekte hieß es: Sieh dir die Welt an, dann komm zurück. Bisher habe ich viel Gras gesehen."),
        "road.proud.0": ("You may step aside. I am in the middle of becoming a legend.", "Du darfst zur Seite treten. Ich werde gerade zur Legende."),
        "road.proud.1": ("I have crossed swords with eleven people this month. Ask them how it went. Slowly, some of them still have trouble speaking.", "Diesen Monat habe ich mit elf Leuten die Klinge gekreuzt. Frag sie, wie es war. Aber langsam, manche haben noch Mühe beim Sprechen."),
        "road.proud.2": ("You stand like somebody who has only ever fought with chickens.", "Du stehst da, als hättest du bisher nur mit Hühnern gekämpft."),
        "road.trader.0": ("Herbs, lanterns, talismans! And something under the cloth that I would show only to you. And to everybody else.", "Kräuter, Laternen, Talismane! Und unter dem Tuch etwas, das ich nur dir zeige. Und allen anderen."),
        "road.trader.1": ("My shop has two legs and sore feet. Look around!", "Mein Laden hat zwei Beine und wunde Füße. Schau dich um!"),
        "road.trader.2": ("In town this costs more. In town they also have a roof, I admit.", "In der Stadt kostet das mehr. In der Stadt haben sie allerdings auch ein Dach."),
        "road.trader.shop": ("Everything here has been carried over a mountain.", "Alles hier wurde über einen Berg getragen."),
        "road.monk.0": ("The bowl is empty, and so is the heart. Only one of the two should worry me.", "Die Schale ist leer, und das Herz auch. Nur eines davon sollte mir Sorgen machen."),
        "road.monk.1": ("I have been walking for thirty years. I am told that I am nearly there.", "Seit dreißig Jahren gehe ich. Man sagt mir, ich sei fast da."),
        "road.monk.2": ("Listen. Between two steps it is quiet. That is where I live.", "Hör hin. Zwischen zwei Schritten ist es still. Dort wohne ich."),
        "road.monk.thanks": ("The stones vanish in a sleeve. A hand rests on your forehead for a breath, and something that has been buzzing in you for days falls silent.", "Die Steine verschwinden im Ärmel. Einen Atemzug lang liegt eine Hand auf deiner Stirn, und etwas, das seit Tagen in dir summte, verstummt."),
        "road.healer.0": ("Show me your tongue. No? They all say that until the fever comes.", "Zeig mir deine Zunge. Nein? Das sagen alle, bis das Fieber kommt."),
        "road.healer.1": ("The next village has a cough. The one after that has a healer who gives everybody the same pill.", "Das nächste Dorf hat Husten. Das übernächste hat eine Heilstube, in der alle dieselbe Pille bekommen."),
        "road.healer.2": ("You cultivators can split a mountain, and then you die of a wet shirt.", "Ihr Kultivatoren spaltet Berge, und dann sterbt ihr an einem nassen Hemd."),
        "road.healer.done": ("Seven needles, one bitter root. \"Do not laugh for an hour.\" You feel as if you had slept for three days.", "Sieben Nadeln, eine bittere Wurzel. \"Eine Stunde lang nicht lachen.\" Du fühlst dich, als hättest du drei Tage geschlafen."),
        "road.hermit.0": ("Oh. A person. I came down to see whether there are still any.", "Oh. Ein Mensch. Ich bin herabgestiegen, um nachzusehen, ob es noch welche gibt."),
        "road.hermit.1": ("Forty years in a cave. Do you know what I have learned? Caves are damp.", "Vierzig Jahre in einer Höhle. Weißt du, was ich gelernt habe? Höhlen sind feucht."),
        "road.hermit.2": ("The mountain sends its greetings. It says that you are loud.", "Der Berg lässt grüßen. Er sagt, du bist laut."),
        "road.camp.0": ("Sit down, if you like. The fire does not mind, and neither do I.", "Setz dich, wenn du magst. Dem Feuer macht es nichts, und mir auch nicht."),
        "road.camp.1": ("Night belongs to the wolves, and the circle of light belongs to us.", "Die Nacht gehört den Wölfen, und der Lichtkreis gehört uns."),
        "road.camp.2": ("There is tea. It was tea this morning too. It has gained depth since then.", "Es gibt Tee. Heute Morgen war es auch schon Tee. Seitdem hat er an Tiefe gewonnen."),
        "road.fire.0": ("You talk about nothing for a while. Then: \"I always wanted to force the Qi through. One day I was too tired to force it, and it went by itself.\"", "Ihr redet eine Weile über nichts. Dann: \"Ich wollte das Qi immer hindurchzwingen. Eines Tages war ich zu müde dafür, und es ging von selbst.\""),
        "road.fire.1": ("\"A flame never holds on to its wood. That is why it is warm.\" You look into the fire for a long time.", "\"Eine Flamme hält ihr Holz nicht fest. Darum ist sie warm.\" Du siehst lange ins Feuer."),
        "road.fire.2": ("\"My first tribulation? I hid under a table. The table did not survive. I think about that table often.\"", "\"Meine erste Himmelsprüfung? Ich lag unter einem Tisch. Der Tisch hat es nicht überlebt. Ich denke oft an diesen Tisch.\""),
        "road.fire.3": ("Nobody says anything. The stars move on by a hand's breadth. When you get up, you have understood something, and you do not know what.", "Niemand sagt etwas. Die Sterne rücken eine Handbreit weiter. Als du aufstehst, hast du etwas verstanden und weißt nicht, was."),
        "road.fire.4": ("\"Whoever counts their steps is tired sooner. It is the same with stages.\"", "\"Wer seine Schritte zählt, wird schneller müde. Mit den Stufen ist es genauso.\""),
        "road.fire.5": ("You are shown a breathing pattern, drawn in the ash with a twig. The wind takes it away, but you have already seen it.", "Mit einem Zweig wird dir ein Atemmuster in die Asche gezeichnet. Der Wind nimmt es mit, aber da hast du es schon gesehen."),
        "road.greedy": ("\"Look at that purse. It must be heavy. %s spirit stones, and you may go on carrying the rest.\"", "\"So ein Geldbeutel. Der muss schwer sein. %s Geiststeine, und den Rest darfst du weiter tragen.\""),
        "road.greedy.0": ("Go on, go on. We have done our business.", "Geh schon, geh schon. Wir sind fertig miteinander."), "road.greedy.1": ("Was there something else? Looking costs extra.", "War noch etwas? Gucken kostet extra."),
        "road.greedy.2": ("Honest work, this. I get up early, I stand in the rain.", "Das ist ehrliche Arbeit. Ich stehe früh auf, ich stehe im Regen."),
        "road.greedy.paid": ("The stones are counted twice. \"A pleasure. The road has never been safer.\"", "Die Steine werden zweimal gezählt. \"Es war mir eine Freude. Die Straße war nie sicherer.\""),
        "road.greedy.scared": ("A long look at you, and a short one at your hands. \"I... mistook you for somebody. Somebody weaker. A good journey!\"", "Ein langer Blick auf dich, ein kurzer auf deine Hände. \"Ich... habe dich verwechselt. Mit jemand Schwächerem. Gute Reise!\""),
        "road.greedy.laughs": ("Laughter. Then a blade.", "Gelächter. Dann eine Klinge."),
        "road.no_news": ("News? The world is holding its breath. I do not like it when it does that.", "Neues? Die Welt hält den Atem an. Ich mag es nicht, wenn sie das tut."),
        "road.news": ("Have you not heard?\n\n%s", "Hast du es nicht gehört?\n\n%s"),
        "road.wild": ("Here? Nowhere. That is what I like about it.", "Hier? Nirgendwohin. Genau das gefällt mir."),
        "road.this": ("This road? To the %1$s it goes to %2$s, to the %3$s to %4$s. Read the milestones, they lie less than people.", "Diese Straße? Richtung %1$s kommst du nach %2$s, Richtung %3$s nach %4$s. Lies die Meilensteine, die lügen weniger als Leute."),
        "road.there": ("There is a road, %1$s of here, about %2$s steps. It joins %3$s and %4$s.", "Es gibt eine Straße. Richtung %1$s, etwa %2$s Schritte. Sie verbindet %3$s und %4$s."),
        "road.lost": ("I have a confession to make. I want to go to %s, and I have passed this tree four times. Which way is it?", "Ich muss etwas gestehen. Ich will nach %s, und an diesem Baum bin ich schon viermal vorbeigekommen. Wo geht es lang?"),
        "road.lost.right": ("\"Of course! The tree lied.\" You are given %s spirit stones and the advice never to trust a tree.", "\"Natürlich! Der Baum hat gelogen.\" Du bekommst %s Geiststeine und den Rat, niemals einem Baum zu trauen."),
        "road.lost.wrong": ("\"Hm. That is where I have just come from. But you seem so sure.\" You will probably not be remembered fondly.", "\"Hm. Von dort komme ich gerade. Aber du klingst so sicher.\" In guter Erinnerung bleibst du wohl nicht."),
        "road.duel.busy": ("You look as if you already have a fight going. One after the other.", "Du siehst aus, als hättest du schon einen Kampf laufen. Immer eins nach dem anderen."),
        "road.duel.friendly.won": ("\"Enough, enough! Where did you learn that? No, do not tell me. I want to work it out on the way.\"", "\"Genug, genug! Wo hast du das gelernt? Nein, sag es nicht. Ich will unterwegs selbst darauf kommen.\""),
        "road.duel.friendly.lost": ("A hand pulls you up. \"You drop your shoulder before you strike. Now you know it, and next time I will have no chance.\"", "Eine Hand zieht dich hoch. \"Vor dem Schlag senkst du die Schulter. Jetzt weißt du es, und beim nächsten Mal habe ich keine Chance.\""),
        "road.duel.proud.won": ("%s spirit stones land in the dust. \"The sun was in my eyes. Both of them. Tell nobody.\"", "%s Geiststeine landen im Staub. \"Die Sonne hat mich geblendet. Auf beiden Augen. Kein Wort zu niemandem.\""),
        "road.duel.proud.lost": ("\"Number twelve.\" %s spirit stones change hands. \"You may tell people that it was close. I will not contradict you. Much.\"", "\"Nummer zwölf.\" %s Geiststeine wechseln den Besitz. \"Du darfst erzählen, dass es knapp war. Ich widerspreche nicht. Kaum.\""),
        "road.duel.master.won": ("A long silence. Then a bow, deeper than you deserve. \"So that is how it feels. Take my place. It is windy up there.\"", "Langes Schweigen. Dann eine Verbeugung, tiefer als verdient. \"So fühlt sich das also an. Nimm meinen Platz. Es ist windig dort oben.\""),
        "road.duel.master.lost": ("You are on the ground, and you did not see how. \"Good. Most of them do not get up any more. Come back when you have slept a few years.\"", "Du liegst am Boden und hast nicht gesehen, wie. \"Gut. Die meisten stehen danach nicht mehr auf. Komm wieder, wenn du ein paar Jahre geschlafen hast.\""),
        "riddle.right": ("A dry laugh, like leaves. \"Forty years I have waited for somebody to say that.\"", "Ein trockenes Lachen, wie Laub. \"Vierzig Jahre habe ich darauf gewartet, dass das jemand sagt.\""),
        "riddle.wrong": ("\"No. But you were wrong with conviction, and that is worth something too.\" It is not worth much.", "\"Nein. Aber du hast dich mit Überzeugung geirrt, und auch das ist etwas wert.\" Viel ist es nicht."),
        "master.0": ("One of the ten. They say number %s. The tea is being poured without a hand touching the pot.", "Eine Person von den Zehn. Man sagt: Platz %s. Der Tee gießt sich ein, ohne dass eine Hand die Kanne berührt."),
        "master.1": ("You feel it before you see it: the air is heavier here. Place %s under heaven sits in front of you and is picking a stone out of a shoe.", "Du spürst es, bevor du es siehst: Die Luft ist hier schwerer. Platz %s unter dem Himmel sitzt vor dir und holt einen Stein aus dem Schuh."),
        "master.2": ("\"Place %s. People keep telling me. I have never seen the list.\"", "\"Platz %s. Das erzählt man mir ständig. Ich habe die Liste nie gesehen.\""),
        "master.3": ("\"You want an autograph, a fight or advice. It is always one of the three. Place %s does not come with holidays.\"", "\"Du willst ein Andenken, einen Kampf oder einen Rat. Eins davon ist es immer. Auf Platz %s bekommt man keinen Urlaub.\""),
        "master.advice.0": ("\"Everybody wants to know how I became strong. Nobody asks how often I was weak.\"", "\"Alle wollen wissen, wie ich stark wurde. Niemand fragt, wie oft ich schwach war.\""),
        "master.advice.1": ("\"Do not chase the next realm. Sit down where you are until it gets bored and comes to you.\"", "\"Jag nicht der nächsten Stufe nach. Setz dich hin, wo du bist, bis ihr langweilig wird und sie zu dir kommt.\""),
        "master.advice.2": ("Two fingers touch your wrist. \"Here. It stops here. Breathe around it.\" It is as if somebody had opened a window.", "Zwei Finger berühren dein Handgelenk. \"Hier. Hier stockt es. Atme außen herum.\" Es ist, als hätte jemand ein Fenster geöffnet."),
        "master.advice.3": ("\"A sword is a long question. Most people shout the answer.\"", "\"Ein Schwert ist eine lange Frage. Die meisten brüllen die Antwort.\""),
        "option.sit_down": ("Sit down by the fire.", "Sich ans Feuer setzen."), "option.look_at_goods": ("Show me what you have.", "Zeig mir, was du hast."), "option.alms": ("Put %s spirit stones into the bowl.", "%s Geiststeine in die Schale legen."),
        "option.heal": ("Please treat me (%s spirit stones).", "Bitte behandle mich (%s Geiststeine)."), "option.riddle": ("Ask me something.", "Frag mich etwas."), "option.duel_proud": ("Then prove it. For stones.", "Dann beweise es. Um Steine."),
        "option.duel_friendly": ("A friendly bout?", "Ein freundschaftlicher Kampf?"), "option.help_way": ("You look lost.", "Du wirkst verloren."), "option.where": ("Where does the road lead?", "Wohin führt die Straße?"),
        "option.rumour": ("What do people talk about?", "Worüber redet man so?"), "option.pay_toll": ("Pay %s spirit stones.", "%s Geiststeine zahlen."), "option.scare": ("Do you know who I am?", "Weißt du, wer ich bin?"), "option.fight_it_out": ("Come and get them.", "Hol sie dir."),
        "option.ask_advice": ("Please teach me.", "Bitte lehre mich."), "option.challenge_master": ("I want your place.", "Ich will deinen Platz.")})
    riddles = (
        (("The more of them you take, the more you leave behind. What are they?", "Je mehr du davon machst, desto mehr lässt du zurück. Was ist es?"), ("Steps.", "Schritte."), ("Enemies.", "Feinde."), ("Breaths.", "Atemzüge.")),
        (("It is full of holes, and still it holds water. What is it?", "Es ist voller Löcher und hält doch Wasser. Was ist es?"), ("A sponge.", "Ein Schwamm."), ("My cauldron.", "Mein Kessel."), ("A meridian.", "Ein Meridian.")),
        (("It speaks only when somebody else has spoken. What is it?", "Es spricht nur, wenn vorher jemand gesprochen hat. Was ist es?"), ("An echo.", "Ein Echo."), ("A disciple.", "Wer in die Lehre geht."), ("A sword.", "Ein Schwert.")),
        (("Whoever has it wants to share it. Whoever shares it no longer has it. What is it?", "Wer es hat, will es teilen. Wer es teilt, hat es nicht mehr. Was ist es?"), ("A secret.", "Ein Geheimnis."), ("Insight.", "Eine Einsicht."), ("A bowl of rice.", "Eine Schale Reis.")),
        (("In the morning long, at noon short, in the evening long again. And it never gets tired. What is it?", "Morgens lang, mittags kurz, abends wieder lang. Und nie wird es müde. Was ist es?"), ("A shadow.", "Ein Schatten."), ("A queue at the well.", "Die Schlange am Brunnen."), ("A speech of the elder.", "Eine Rede aus dem Ältestenrat.")),
        (("Break it, and it becomes better. Leave it whole, and it is good for nothing. What is it?", "Zerbrich es, und es wird besser. Lass es ganz, und es taugt zu nichts. Was ist es?"), ("An egg.", "Ein Ei."), ("A bottleneck.", "Ein Engpass."), ("A bone.", "Ein Knochen.")))
    for i, (q, *a) in enumerate(riddles): add("dialogue." + E, {f"riddle.{i}": q, **{f"riddle.{i}.{k}": x for k, x in enumerate(a)}})

def caravans(add):
    add("message." + E, {"caravan_go": ("The caravan sets out for %s. Stay close.", "Die Karawane bricht auf nach %s. Bleib in der Nähe."), "caravan_attack": ("A horn! Bandits attack the caravan!", "Ein Horn! Banditen überfallen die Karawane!"),
        "job_caravan": ("The caravan is lost, or it came home without you: %s", "Die Karawane ist verloren oder ohne dich angekommen: %s")})
    add("job." + E, {"escort": ("Escort a caravan to %s", "Eine Karawane begleiten nach: %s"), "escort.text": ("Two mules, two guards, and goods for %s. Somebody has been asking around when we leave. We would sleep better with one more blade.", "Zwei Maultiere, zwei Wachen und Waren für diesen Ort: %s. Jemand hat herumgefragt, wann wir losgehen. Mit einer Klinge mehr wäre uns wohler."),
        "escort.text.0": ("The road is long, and the mules are afraid of the dark.", "Der Weg ist lang, und die Maultiere haben Angst im Dunkeln."), "escort.text.1": ("Last time we arrived with half of it. This time we would like the other half as well.", "Letztes Mal kam die Hälfte an. Diesmal hätten wir gern auch die andere Hälfte."),
        "escort.go": ("They wait in front of the gate, at the place that is marked, for five minutes. Walk with them, and do not fall behind.", "Sie warten fünf Minuten lang vor dem Tor, an der markierten Stelle. Geh mit und fall nicht zurück."),
        "escort.done": ("The mules drink, the guards laugh too loudly. \"All here! Every single bale! Come, hold out your hands.\"", "Die Maultiere trinken, die Wachen lachen zu laut. \"Alles da! Jeder einzelne Ballen! Komm, halt die Hände auf.\""), "place.escort": ("Caravan", "Karawane")})
    add("dialogue." + E, {
        "caravan.leader": ("From %1$s to %2$s. If it does not rain, if no wheel breaks, and we have no wheels.", "Von %1$s nach %2$s. Wenn es nicht regnet und kein Rad bricht, und Räder haben wir keine."),
        "caravan.waits": ("From %1$s to %2$s. Are you the blade we were promised? Then come closer, and we leave.", "Von %1$s nach %2$s. Bist du die Klinge, die man uns versprochen hat? Dann komm näher, und wir gehen los."),
        "caravan.lost": ("I no longer know where we were going. Perhaps that is freedom.", "Ich weiß nicht mehr, wohin wir wollten. Vielleicht ist das Freiheit."),
        "caravan.guard.0": ("Eyes on the edge of the forest. It is never the forest, but always its edge.", "Augen auf den Waldrand. Es ist nie der Wald, aber immer sein Rand."), "caravan.guard.1": ("The left mule bites. The right one waits until you have forgotten that.", "Das linke Maultier beißt. Das rechte wartet, bis du das vergessen hast."),
        "caravan.guard.2": ("I am paid by the day. So I like it slow.", "Ich werde nach Tagen bezahlt. Darum mag ich es langsam."), "caravan.shop": ("Straight from the mule. In town it will cost more.", "Direkt vom Maultier. In der Stadt kostet es mehr."),
        "caravan.joined": ("Gladly! To %s, then. Whoever falls behind is not paid.", "Gern! Also nach %s. Wer zurückbleibt, wird nicht bezahlt."), "caravan.one_is_enough": ("You are already guarding a caravan. Nobody can be in two places, not even you.", "Du begleitest schon eine Karawane. Niemand kann an zwei Orten sein, nicht einmal du."),
        "option.go_along": ("I will walk with you as a guard.", "Ich gehe als Wache mit."),
        "shop.scarce": ("A caravan did not arrive. What I still have is dearer than usual, and I am sorry about it. A little.", "Eine Karawane ist nicht angekommen. Was ich noch habe, ist teurer als sonst, und das tut mir leid. Ein wenig."),
        "shop.plenty": ("The caravan is here! The shelves are full, and I need the space. Good prices, today and tomorrow!", "Die Karawane ist da! Die Regale sind voll, und ich brauche den Platz. Gute Preise, heute und morgen!")})

NAMES = (("Reed in the Ninth Wind", "Schilf im neunten Wind"), ("Shen of the Cloud Stair", "Shen von der Wolkentreppe"), ("Ash That Remembers", "Asche, die sich erinnert"), ("Lian Under the Red Moon", "Lian unter dem roten Mond"), ("The Nameless of the Ford", "Namenlos an der Furt"), ("Yue of the Silent Lake", "Yue vom stillen See"),
    ("Mountain Without a Shadow", "Berg ohne Schatten"), ("Quick Hand Bai", "Bai mit der schnellen Hand"), ("Hundred Blossom Qiu", "Qiu Hundertblüte"), ("Empty Bowl", "Leere Schale"), ("Third Shadow Mo", "Mo, der dritte Schatten"), ("Winter Plum Xue", "Xue Winterpflaume"), ("Duan of the Broken Seal", "Duan vom zerbrochenen Siegel"),
    ("Old Star Wen", "Alter Stern Wen"), ("Crooked Blade Hu", "Hu Krummklinge"), ("Swallow Over the Rain", "Schwalbe über dem Regen"))

def news(add):
    add("master." + E, {str(i): n for i, n in enumerate(NAMES)})
    add("message." + E, {"ranking": ("Under heaven you are now counted among the ten. Your place: %s", "Unter dem Himmel zählt man dich nun zu den Zehn. Dein Platz: %s")})
    add("news." + E, {"today": ("Today:", "Heute:"), "yesterday": ("Yesterday:", "Gestern:"), "days_ago": ("%s days ago:", "Vor %s Tagen:"),
        "auction": ("%1$s has won an auction: %2$s for %3$s spirit stones. The hall is still talking about it.", "%1$s hat eine Auktion gewonnen: %2$s für %3$s Geiststeine. Der Saal redet noch davon."),
        "heir": ("%1$s has defeated an heir: %2$s. In front of people!", "%1$s hat jemanden aus einem großen Haus besiegt: %2$s. Vor Leuten!"),
        "realm_opens": ("A gate of light has appeared: %1$s. Around %2$s, %3$s, they say.", "Ein Tor aus Licht ist erschienen: %1$s. In der Gegend von %2$s, %3$s, heißt es."),
        "realm_heart": ("%1$s has come back from a secret realm, and not with empty hands: %2$s.", "%1$s ist aus einem geheimen Reich zurück, und nicht mit leeren Händen: %2$s."),
        "advanced": ("Lightning over the hills! %1$s has reached a new realm: %2$s.", "Blitze über den Hügeln! %1$s hat eine neue Stufe erreicht: %2$s."),
        "caravan_arrived": ("The caravan from %1$s has reached %2$s. The shelves there are full.", "Die Karawane von %1$s hat %2$s erreicht. Dort sind die Regale voll."),
        "caravan_lost": ("The caravan from %1$s never reached %2$s. Everything is dearer there now.", "Die Karawane von %1$s kam nie in %2$s an. Dort ist jetzt alles teurer."),
        "caravan_fought": ("Between %1$s and %2$s a caravan has beaten off bandits.", "Zwischen %1$s und %2$s hat eine Karawane Banditen abgewehrt."),
        "caravan_guarded": ("%1$s has brought a caravan safely from %2$s to %3$s.", "%1$s hat eine Karawane sicher von %2$s nach %3$s gebracht."),
        "master_rises": ("%1$s has defeated %2$s and is now number %3$s under heaven.", "%1$s hat %2$s besiegt und steht nun auf Platz %3$s unter dem Himmel."),
        "master_holds": ("%2$s has challenged %1$s and lost. Number %3$s remains where it was.", "%2$s hat %1$s herausgefordert und verloren. Platz %3$s bleibt, wie er war."),
        "master_gone": ("%1$s has closed the door of a cave from the inside. %2$s is now counted among the ten.", "%1$s hat die Tür einer Höhle von innen geschlossen. Zu den Zehn zählt nun: %2$s."),
        "master_beaten": ("%1$s has defeated %2$s, number %3$s under heaven! Nobody saw it, and everybody was there.", "%1$s hat %2$s besiegt, Platz %3$s unter dem Himmel! Niemand hat es gesehen, und alle waren dabei.")})
    add("dialogue." + E, {"news": ("What people are talking about:", "Worüber man spricht:"), "news.none": ("Nothing has happened for days, or nobody has survived to tell it.", "Seit Tagen ist nichts geschehen, oder es ist niemand übrig, der davon erzählen könnte."),
        "ranking": ("The ten under heaven", "Die Zehn unter dem Himmel"), "option.ranking": ("Who are the greatest?", "Wer sind die Größten?"), "option.older_news": ("And before that?", "Und davor?"), "option.board_news": ("What has happened lately?", "Was ist zuletzt geschehen?")})

def settings(add):
    add("endlessheavens.configuration.", {"daysAndNights": ("Days and Nights in Towns", "Tage und Nächte in Städten"), "nightThieves": ("Thieves at Night", "Diebe bei Nacht"), "travellers": ("People on the Way", "Leute unterwegs"), "roads": ("Roads in New Land", "Straßen in neuem Land"),
        "caravans": ("Caravans", "Karawanen"), "news": ("News and Rankings", "Neuigkeiten und Rangliste"), "secretRealms": ("Days Between Secret Realms", "Tage zwischen geheimen Reichen"), "particles": ("Amount of Particles", "Menge der Partikel"),
        "section.endlessheavens.client.toml": ("Your Settings", "Deine Einstellungen"), "section.endlessheavens.client.toml.title": ("Your Settings", "Deine Einstellungen")})

GUIDE = {
    47: (("Day and Night", "Tag und Nacht"),
        ("People in towns have a day of their own. They work and shop while it is light, sit in the inn in the evening and sleep at night. The watch walks with lanterns, and windows light up.\nShops close at night. The bell on the counter wakes the merchant, but night prices are higher. You can knock at a door too.\nWatch your purse in dark streets: whoever is robbed can still catch the thief.",
         "Die Leute in den Städten haben ihren eigenen Tag. Bei Licht arbeiten und kaufen sie, abends sitzen sie im Gasthaus, nachts schlafen sie. Die Wache geht mit Laternen, und Fenster leuchten auf.\nNachts sind die Läden zu. Die Glocke am Tresen weckt, aber Nachtpreise sind höher. Auch an Türen kannst du klopfen.\nAchte in dunklen Gassen auf deinen Beutel: Wer bestohlen wird, kann noch hinterherlaufen.")),
    48: (("On the Road", "Unterwegs"),
        ("In new land, roads lead from gate to gate. Milestones name the next places, and along the way there are tea houses, shrines and camps.\nThe people you meet have tempers. Some trade, heal, ask for the way or offer a friendly bout. Whoever sits by a fire at night may share an insight. Only the greedy want your purse.\nWhoever strikes a peaceful traveller loses renown.",
         "In neuem Land führen Straßen von Tor zu Tor. Meilensteine nennen die nächsten Orte, und am Weg liegen Teehäuser, Schreine und Lager.\nWer dir begegnet, hat ein eigenes Wesen. Manche handeln, heilen, fragen nach dem Weg oder bieten einen freundschaftlichen Kampf an. Am Feuer gibt es nachts manchmal eine Einsicht. Nur die Gierigen wollen deinen Beutel.\nWer friedliche Reisende schlägt, verliert Ansehen.")),
    49: (("Caravans and Great Names", "Karawanen und große Namen"),
        ("Caravans bring goods from town to town. If one arrives, prices fall and shops have more. If one is lost, everything becomes dearer. Notice boards offer work as an escort, and you can also join on the road. Bandits will come.\nBoards, travellers and citizens tell what has really happened, and who the ten greatest cultivators are. They rise and fall. Now and then one of them rests at a tea house: ask for advice, or for their place.",
         "Karawanen bringen Waren von Stadt zu Stadt. Kommt eine an, sinken die Preise, und die Läden haben mehr. Geht eine verloren, wird alles teurer. Am Aushang gibt es Arbeit als Begleitung, und auch unterwegs kannst du dich anschließen. Banditen werden kommen.\nAushänge, Reisende und die Leute in der Stadt erzählen, was wirklich geschah und wer die zehn Größten sind. Sie steigen und fallen. Ab und zu rastet jemand davon in einem Teehaus: Bitte um Rat, oder um den Platz.")),
}

def run(add):
    nights(add); roads(add); travellers(add); caravans(add); news(add); settings(add)
    for n, (title, text) in GUIDE.items(): add(f"guide.{E}{n}.", {"title": title, "text": text})

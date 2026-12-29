"""Texts of version 3.4: Qi in real amounts, the aura, other sects, beast cores, divine beasts and hidden places."""
M = "endlessheavens."

def run(add):
    def fresh(prefix, table):
        import lang
        twice = [k for k in table if prefix + k in lang.T]
        assert not twice, twice
        add(prefix, table)
    fresh("key." + M, {"presence": ("Show Aura (Sneak: Hide Strength)", "Aura zeigen (Schleichen: Stärke verbergen)")})
    fresh("hud." + M, {"presence.1": ("Aura shown", "Aura offen"), "presence.2": ("Strength hidden", "Stärke verborgen")})
    fresh("message." + M, {
        "aura_weak": ("Your Qi is too thin to be seen. From %s on you can show your aura.", "Dein Qi ist zu dünn, um gesehen zu werden. Ab %s kannst du deine Aura zeigen."),
        "hide_weak": ("You cannot hold your Qi back yet. From %s on you can hide your strength.", "Du kannst dein Qi noch nicht zurückhalten. Ab %s kannst du deine Stärke verbergen."),
        "presence.shown": ("You let your aura flow. The weak will feel it.", "Du lässt deine Aura fließen. Die Schwachen werden sie spüren."),
        "presence.shown_off": ("Your aura sinks back into you.", "Deine Aura sinkt in dich zurück."),
        "presence.hidden": ("You hold everything back. To others you look like anybody.", "Du hältst alles zurück. Für andere siehst du aus wie irgendwer."),
        "presence.hidden_off": ("You no longer hide who you are.", "Du verbirgst nicht mehr, wer du bist."),
        "storage": ("Your dantian has widened: it held %s Qi, now it holds %s.", "Dein Dantian ist weiter geworden: Es fasste %s Qi, jetzt sind es %s.")})
    fresh("screen." + M, {
        "no_techniques": ("You do not know any techniques yet.", "Du kennst noch keine Techniken."),
        "where_techniques": ("Learn them from scrolls, masters and the library of a sect.", "Lerne sie aus Schriftrollen, bei Meistern und in der Bibliothek einer Sekte."),
        "mastery_full": ("Perfected: nobody can show you more.", "Vollendet: Mehr kann dir niemand zeigen."),
        "mastery_next": ("Use it %s more times: %s", "Noch %s Mal einsetzen: %s"),
        "help.density": ("Here you draw in %s Qi a second while meditating, and %s otherwise. A place that is dense for a beginner is thin for the strong: higher realms need higher worlds, veins and formations.",
            "Hier nimmst du beim Meditieren %s Qi in der Sekunde auf, sonst %s. Ein Ort, der für Anfänger dicht ist, ist für Starke dünn: Höhere Stufen brauchen höhere Welten, Adern und Formationen.")})
    fresh("tooltip." + M, {
        "weapon_grows": ("Grows with every worthy opponent: about %s more", "Wächst mit jedem würdigen Gegner: noch etwa %s"),
        "robe_grows": ("Grows when you defeat worthy opponents in it: about %s more", "Wächst, wenn du darin würdige Gegner besiegst: noch etwa %s")})
    fresh("rank." + M, {"leader": ("Sect Leader", "Sektenleitung")})
    fresh("news." + M, {
        "seat": ("%1$s now leads this sect: %2$s. The old elders nod slowly.", "%1$s leitet jetzt diese Sekte: %2$s. Die alten Ältesten nicken langsam."),
        "divine": ("%1$s has stood before a divine beast and is still alive: %2$s. The beast is not.", "%1$s stand vor einer göttlichen Bestie und lebt noch: %2$s. Die Bestie nicht."),
        "hidden_found": ("%1$s found a treasure that nobody had seen for a thousand years, somewhere near %2$s, %3$s.", "%1$s fand einen Schatz, den tausend Jahre lang niemand gesehen hat, irgendwo bei %2$s, %3$s.")})
    fresh("message." + M, {
        "sect_moved": ("You leave this sect behind you: %s. Not everybody there will forgive it.", "Du lässt diese Sekte hinter dir: %s. Nicht alle dort werden es verzeihen."),
        "seat_taken": ("%1$s is the new head of this sect: %2$s!", "%1$s steht jetzt an der Spitze dieser Sekte: %2$s!"),
        "seat_taken_from": ("%1$s is the new head of this sect: %2$s! %3$s has to step down.", "%1$s steht jetzt an der Spitze dieser Sekte: %2$s! %3$s muss den Platz räumen."),
        "seat_lost": ("You no longer lead this sect: %s. Now it follows %s. You are an Elder again.", "Du leitest diese Sekte nicht mehr: %s. Sie folgt jetzt %s. Du gehörst wieder zu den Ältesten."),
        "order_given": ("Your people set out. Come back tomorrow to see what they bring.", "Deine Leute brechen auf. Komm morgen wieder und sieh, was sie bringen."),
        "trophy_first": ("%s dissolves in your hands and becomes a part of you: %s, for good.", "%s vergeht in deinen Händen und wird ein Teil von dir: %s, für immer."),
        "trophy_again": ("%s dissolves in your hands. You already carry this blessing, but your cultivation leaps ahead.", "%s vergeht in deinen Händen. Diesen Segen trägst du schon, aber deine Kultivierung macht einen Sprung."),
        "divine_wakes": ("It opens its eyes", "Es öffnet die Augen"),
        "divine_shell": ("It withdraws into its shell. Hardly anything gets through now.", "Sie zieht sich in ihren Panzer zurück. Jetzt dringt kaum etwas durch."),
        "divine_rage": ("The wounds make it wild!", "Die Wunden machen ihn rasend!"),
        "divine_ashes": ("Only ashes are left. But they still glow ...", "Nur Asche bleibt. Aber sie glüht noch ..."),
        "small_world": ("A small world, folded away long ago", "Eine kleine Welt, vor langer Zeit gefaltet"),
        "small_out": ("The air closes behind you as if nothing had been there.", "Die Luft schließt sich hinter dir, als wäre da nichts gewesen."),
        "veil_sensed": ("Somebody has hidden something to the %1$s, about %2$s blocks away. The array is too weak for your eyes.", "Jemand hat etwas versteckt. Richtung: %1$s, etwa %2$s Blöcke. Die Formation ist zu schwach für deine Augen."),
        "veil_felt": ("There! The air does not move here. An array, to the %1$s, %2$s blocks away.", "Da! Die Luft steht hier still. Eine Formation. Richtung: %1$s, %2$s Blöcke."),
        "veil_luck": ("You stumble, and your hand reaches into nothing. What luck! Something is hidden here (%1$s, %2$s blocks).", "Du stolperst, und deine Hand greift ins Nichts. Was für ein Glück! Hier ist etwas versteckt (%1$s, %2$s Blöcke)."),
        "veil_near": ("Something is wrong with the air here. Look around.", "Mit der Luft hier stimmt etwas nicht. Sieh dich um."),
        "veil_opens": ("The array breaks like thin ice, and what it has hidden stands in the light again.", "Die Formation bricht wie dünnes Eis, und was sie verbarg, steht wieder im Licht.")})
    fresh("dialogue." + M, {
        "move": ("You want to leave this sect: %2$s? Then show us that you are worth it. If you pass the trial, you start with us as: %3$s.", "Du willst diese Sekte verlassen: %2$s? Dann zeig, dass du es wert bist. Bestehst du die Prüfung, fängst du bei uns so an: %3$s."),
        "move.called": ("%1$s knows your name. We do not need a trial from you. Leave %2$s, and you start with us as: %3$s.", "Hier kennt man deinen Namen: %1$s. Eine Prüfung brauchst du nicht. Verlass %2$s, und du fängst bei uns so an: %3$s."),
        "move.enemy": ("From %2$s? You have nerve. They will hate you for it, and we will watch you. If you pass, you start as: %3$s.", "Von %2$s? Du hast Mut. Dort wird man dich dafür hassen, und wir behalten dich im Auge. Bestehst du, fängst du so an: %3$s."),
        "move.above": ("A sect of the lower world: %2$s. We have heard of it. Up here everybody starts further down, but nobody will hold it against you that you left. If you pass, you start as: %3$s.", "Eine Sekte aus der unteren Welt: %2$s. Wir haben davon gehört. Hier oben fangen alle weiter unten an, aber niemand nimmt dir übel, dass du gegangen bist. Bestehst du, fängst du so an: %3$s."),
        "option.move": ("I want to change to your sect", "Ich möchte zu eurer Sekte wechseln"), "option.move_yes": ("Then I am one of you now", "Dann gehöre ich jetzt zu euch"),
        "leader": ("The seat is yours, and so is the work. %s is waiting for your orders.", "Der Platz gehört dir, und die Arbeit auch. Diese Sekte wartet auf deine Befehle: %s."),
        "leader.challenge": ("%s looks at you for a long time. \"I have waited for somebody who dares to ask. If you win, the seat is yours. If you lose, sweep the courtyard and think about it.\"", "%s sieht dich lange an. „Ich habe darauf gewartet, dass jemand zu fragen wagt. Gewinnst du, gehört der Platz dir. Verlierst du, feg den Hof und denk darüber nach.“"),
        "option.seat": ("I want to lead this sect", "Ich will diese Sekte leiten"), "option.seat_yes": ("Let us begin", "Fangen wir an"), "option.seat_hint": ("Lead the sect: speak to the head of the sect", "Sekte leiten: Sprich mit der Sektenleitung"),
        "option.seat_contribution": ("Lead the sect (contribution %s of %s)", "Sekte leiten (Beitrag %s von %s)"), "option.seat_realm": ("Lead the sect (needs %s)", "Sekte leiten (ab %s)"),
        "option.order.trade": ("Order: trade in the towns (spirit stones)", "Befehl: In den Städten handeln (Geiststeine)"), "option.order.gather": ("Order: search the mountains (herbs and cores)", "Befehl: Die Berge absuchen (Kräuter und Kerne)"), "option.order.train": ("Order: train together (cultivation and insight)", "Befehl: Gemeinsam üben (Kultivierung und Einsicht)"),
        "option.order_done.trade": ("What did the trade bring in?", "Was hat der Handel eingebracht?"), "option.order_done.gather": ("What did they find in the mountains?", "Was haben sie in den Bergen gefunden?"), "option.order_done.train": ("Watch what they have learned", "Sieh dir an, was sie gelernt haben"),
        "option.order_waiting": ("Your people are still out (until tomorrow)", "Deine Leute sind noch unterwegs (bis morgen)"),
        "portal.place": ("%s · %s", "%s · %s"), "portal.sect": ("Sect", "Sekte"),
        "option.seek_beast": ("Where does a divine beast sleep?", "Wo schläft eine göttliche Bestie?"), "letter.no_beast": ("Nobody within a hundred li has heard of one.", "Im Umkreis von hundert Li hat niemand davon gehört."),
        "letter.beast": ("They say the %s sleeps out there, behind an array that hides it. Its strength: %s. The way is marked for you. Do not go alone, and do not go unprepared.", "Dort draußen soll sie schlafen, hinter einer Formation, die sie verbirgt: %s. Ihre Stärke: %s. Der Weg ist für dich markiert. Geh nicht allein, und geh nicht unvorbereitet.")})
    fresh("track." + M, {"veil": ("Hidden place", "Verborgener Ort"), "beast": ("Lair of a divine beast", "Lager einer göttlichen Bestie")})
    fresh("world." + M + "small.", {
        "peach": ("Peach Blossom Valley", "Tal der Pfirsichblüten"), "peach.text": ("It is always spring here. Whoever planted the trees never came back to see them.", "Hier ist immer Frühling. Wer die Bäume gepflanzt hat, kam nie zurück, um sie zu sehen."),
        "lake": ("Lake Without Wind", "See ohne Wind"), "lake.text": ("The water has not moved for eight hundred years. Something in it has.", "Das Wasser hat sich seit achthundert Jahren nicht bewegt. Etwas darin schon."),
        "ruins": ("Hall of the Last Sword", "Halle des letzten Schwertes"), "ruins.text": ("A whole school folded itself away to escape its enemies. It forgot to leave a way out.", "Eine ganze Schule hat sich vor ihren Feinden weggefaltet. Einen Ausgang hat sie vergessen."),
        "tiger": ("White Peak of the West", "Weißer Gipfel des Westens"), "tiger.text": ("The snow has no tracks but one. They are as wide as your shoulders.", "Im Schnee ist nur eine Spur. Sie ist so breit wie deine Schultern."),
        "bird": ("Ember Nest of the South", "Glutnest des Südens"), "bird.text": ("It is warm here, like the breath of something asleep.", "Hier ist es warm wie der Atem von etwas, das schläft."),
        "tortoise": ("Black Marsh of the North", "Schwarzes Moor des Nordens"), "tortoise.text": ("The hill in the middle of the marsh is not a hill.", "Der Hügel in der Mitte des Moores ist kein Hügel.")})
    import divine
    fresh("entity." + M, {**divine.BEASTS, "veil": ("Hidden Array", "Verborgene Formation")})
    fresh("item." + M, {**{k + "_spawn_egg": (en + " Spawn Egg", de + "-Spawn-Ei") for k, (en, de) in divine.BEASTS.items()},
        "vermilion_feather": ("Vermilion Feather", "Zinnoberfeder"), "white_tiger_fang": ("Fang of the White Tiger", "Fang des Weißen Tigers"), "black_tortoise_scale": ("Scale of the Black Tortoise", "Schildplatte der Schwarzen Schildkröte")})
    fresh("core." + M, {"plain": ("Beast Core", "Bestienkern"), "fire": ("Fire Beast Core", "Feuer-Bestienkern"), "water": ("Water Beast Core", "Wasser-Bestienkern"), "wood": ("Wood Beast Core", "Holz-Bestienkern"), "metal": ("Metal Beast Core", "Metall-Bestienkern"), "earth": ("Earth Beast Core", "Erd-Bestienkern"),
        "lightning": ("Lightning Beast Core", "Blitz-Bestienkern"), "ice": ("Ice Beast Core", "Eis-Bestienkern"), "shadow": ("Shadow Beast Core", "Schatten-Bestienkern"), "divine": ("Divine Beast Core", "Göttlicher Bestienkern")})
    fresh("tooltip." + M, {
        "core_realm": ("From a beast in the realm %s", "Von einer Bestie der Stufe %s"), "core_gift": ("When absorbed: %s (%s s)", "Beim Aufnehmen: %s (%s s)"), "core_suits": ("With the root %s: half as much again, and no deviation", "Mit der Wurzel %s: anderthalbmal so viel, ohne Abweichung"),
        "trophy": ("Use it: a blessing for good, once from each beast", "Benutzen: ein Segen für immer, einmal je Bestie"),
        "trophy.vermilion_bird": ("It burns without being consumed.", "Sie brennt, ohne zu verbrennen."), "trophy.white_tiger": ("Even broken off it still wants to bite.", "Selbst abgebrochen will er noch beißen."), "trophy.black_tortoise": ("Mountains have grown old faster than this.", "Berge sind schneller alt geworden als sie.")})
    fresh(M + "configuration.", {"hiddenPlaces": ("Hidden Places and Small Worlds", "Verborgene Orte und kleine Welten")})
    guide = {
        63: (("Qi, Aura and Hunger", "Qi, Aura und Hunger"),
            ("Every realm holds far more Qi than the one before, and techniques of a higher realm take more of it. What cost a beginner everything is a breath for the strong: flying, guarding, parrying.\n\nHow fast you fill up depends on the place. A valley that is dense for Qi Gathering is thin for a Golden Core. Look for veins, formations and higher worlds.\n\nThe higher your realm, the less you eat; a Domain Lord lives on Qi. With [N] you show your aura, and the weak shrink back. Sneak and press [N] to hide your strength.",
             "Jede Stufe fasst viel mehr Qi als die davor, und Techniken einer höheren Stufe brauchen mehr davon. Was am Anfang alles kostete, ist für Starke ein Atemzug: Fliegen, Abwehren, Parieren.\n\nWie schnell du dich füllst, hängt vom Ort ab. Ein Tal, das für die Qi-Sammlung dicht ist, ist für einen Goldenen Kern dünn. Such Adern, Formationen und höhere Welten.\n\nJe höher deine Stufe, desto weniger isst du; ab Domänenherr lebst du von Qi. Mit [N] zeigst du deine Aura, und Schwache weichen zurück. Schleichen und [N] verbirgt deine Stärke.")),
        64: (("Another Sect, and Its Seat", "Eine andere Sekte und ihre Leitung"),
            ("You are not bound for ever. Speak to the elder at the gate of another sect and say that you want to change. You pass its trial and keep a part of your rank. A sect that fights yours will remember it; the great sects of the Spirit World take it lightly.\n\nWhoever has become an Elder, has served long enough and stands high enough can challenge the head of the sect. Win, and the seat is yours: you give an order a day, and your people bring back what they found. Only one person leads a sect, and others may want the seat too.",
             "Du bist nicht für immer gebunden. Sprich am Tor einer anderen Sekte und sag, dass du wechseln willst. Du bestehst ihre Prüfung und behältst einen Teil deines Ranges. Eine verfeindete Sekte merkt sich das; die großen Sekten der Geisterwelt nehmen es leicht.\n\nWer zu den Ältesten gehört, lange genug gedient hat und hoch genug steht, kann die Sektenleitung herausfordern. Gewinnst du, gehört der Platz dir: Du gibst jeden Tag einen Befehl, und deine Leute bringen mit, was sie finden. Nur eine Person leitet eine Sekte, und auch andere wollen den Platz.")),
        65: (("Cores and Divine Beasts", "Kerne und göttliche Bestien"),
            ("A core is what the beast was: its element and its realm. Absorb it for Qi, progress and a gift of its element. If it fits your spirit root, it gives half as much again and does no harm.\n\nThree divine beasts sleep in small worlds of their own. The White Tiger grows wild when it bleeds. The Black Tortoise hides in its shell; wait until it comes out. The Vermilion Bird dives from the sky and rises once from its ashes.\n\nWhoever wins takes a trophy with a blessing for good, a divine core and what lay in the lair. A letter to the Jianghu tells you where one sleeps.",
             "Ein Kern ist, was die Bestie war: ihr Element und ihre Stufe. Nimm ihn auf für Qi, Fortschritt und eine Gabe seines Elements. Passt er zu deiner Geistwurzel, gibt er anderthalbmal so viel und schadet nicht.\n\nDrei göttliche Bestien schlafen in eigenen kleinen Welten. Der Weiße Tiger wird rasend, wenn er blutet. Die Schwarze Schildkröte verbirgt sich im Panzer; warte, bis sie herauskommt. Der Zinnobervogel stürzt vom Himmel und steigt einmal aus der Asche.\n\nWer gewinnt, bekommt eine Trophäe mit einem Segen für immer, einen göttlichen Kern und was im Lager lag. Der Brief an das Jianghu verrät, wo eine schläft.")),
        66: (("What Others Have Hidden", "Was andere versteckt haben"),
            ("Here and there an array hides a treasure or the entrance to a small world. If you stand above its maker, you simply sense it from afar and see it. At the same level the air seems wrong nearby; look closely. If you are weaker, only luck helps: sometimes a hand reaches into nothing.\n\nWalk into the array to open it. A treasure belongs to whoever comes first. A small world stays: you can come back, and its gate lets you out where you came in. Some of them open inside cracks in space.",
             "Hier und da verbirgt eine Formation einen Schatz oder den Eingang zu einer kleinen Welt. Stehst du über dem, der sie schuf, spürst du sie von Weitem und siehst sie einfach. Auf gleicher Höhe stimmt in der Nähe etwas mit der Luft nicht; sieh genau hin. Bist du schwächer, hilft nur Glück: Manchmal greift eine Hand ins Nichts.\n\nGeh in die Formation hinein, um sie zu öffnen. Ein Schatz gehört denen, die zuerst kommen. Eine kleine Welt bleibt: Du kannst wiederkommen, und ihr Tor bringt dich dorthin zurück, wo du hineingingst. Manche öffnen sich in Rissen im Raum."))}
    for n, (title, text) in guide.items(): fresh(f"guide.{M}{n}.", {"title": title, "text": text})

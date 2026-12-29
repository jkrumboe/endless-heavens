"""Texts of the title screen (tools/lang.py)."""

SAYINGS = [
    ("The mountain does not climb down to you.", "Der Berg steigt nicht zu dir herab."),
    ("Above every heaven hangs another.", "Über jedem Himmel hängt ein anderer."),
    ("Nobody remembers who swept the steps. Until they do.", "Niemand merkt sich, wer die Stufen fegt. Bis es doch jemand tut."),
    ("A sharp sword, a warm tea, and no witnesses.", "Ein scharfes Schwert, ein warmer Tee und keine Zeugen."),
    ("They laughed at your root. Good. Let them.", "Sie haben über deine Wurzel gelacht. Gut so."),
    ("Bow to the elder. Remember the face.", "Verneige dich. Und merk dir das Gesicht."),
    ("Lightning is only heaven asking twice.", "Ein Blitz ist nur der Himmel, der noch einmal nachfragt."),
    ("Do not brew on an empty mind.", "Braue nie mit leerem Kopf."),
    ("There is always someone stronger. Today they are on holiday.", "Es gibt immer jemand Stärkeren. Heute ist Ruhetag."),
    ("Sit down. Breathe. The world can wait a moment.", "Setz dich. Atme. Die Welt kann kurz warten."),
    ("Your sword knows the way. Hold on.", "Dein Schwert kennt den Weg. Halt dich fest."),
    ("Even a heaven began as a breath.", "Auch ein Himmel war einmal nur ein Atemzug."),
]

def run(add):
    for i, text in enumerate(SAYINGS): add("title.endlessheavens.saying.", {str(i): text})
    add("endlessheavens.configuration.", {"titleScreen": ("Title Screen of This Mod", "Titelbild dieser Mod")})

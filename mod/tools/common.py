import builtins, json, os, time
A = "src/main/resources/assets/endlessheavens/"
D = "src/main/resources/data/endlessheavens/"
MC = "src/main/resources/data/minecraft/"

_open = builtins.open
def _patient(file, mode="r", *more, **named):
    """Windows refuses to write now and then while something else looks at the file, so ask again for a few seconds."""
    for again in range(60):
        try: return _open(file, mode, *more, **named)
        except OSError as e:
            if again == 59 or e.errno not in (13, 22) or not set(mode) & set("wa+"): raise
            time.sleep(.1)
builtins.open = _patient   # also for the pictures that PIL saves

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8", newline="\n") as f: f.write(json.dumps(obj, ensure_ascii=False, indent=2) + "\n")

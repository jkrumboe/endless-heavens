import time, json, os
A = "src/main/resources/assets/endlessheavens/"
D = "src/main/resources/data/endlessheavens/"
MC = "src/main/resources/data/minecraft/"

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    text = json.dumps(obj, ensure_ascii=False, indent=2) + "\n"
    for again in range(20):   # Windows refuses now and then while something else looks at the file
        try:
            with open(path, "w", encoding="utf8", newline="\n") as f: f.write(text)
            return
        except OSError:
            if again == 19: raise
            time.sleep(.1)

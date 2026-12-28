import time, json, os
A = "src/main/resources/assets/endlessheavens/"
D = "src/main/resources/data/endlessheavens/"
MC = "src/main/resources/data/minecraft/"

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    for again in range(20):   # Windows refuses now and then while something else looks at the file
        try: open(path, "a").close(); break
        except OSError: time.sleep(.1)
    with open(path, "w", encoding="utf8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")

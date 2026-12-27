import json, os
A = "src/main/resources/assets/endlessheavens/"
D = "src/main/resources/data/endlessheavens/"
MC = "src/main/resources/data/minecraft/"

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf8", newline="\n") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)
        f.write("\n")

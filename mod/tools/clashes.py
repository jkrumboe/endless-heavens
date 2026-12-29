"""Finds buildings that stand inside of each other. Run: python tools/clashes.py [names]. Prints every pair that shares blocks."""
import collections, sys
from concurrent.futures import ProcessPoolExecutor
import sites, murim, estates
from build import Build

KINDS = ("pagoda", "pavilion", "arena", "inn", "auction_house")
def watch():
    S = sites.Site; plain, paste = S.set, S.paste
    S.owner = None
    def begin(s, what, x, z):
        if not hasattr(s, "houses"): s.houses, s.cells, s.shared = [], {}, collections.defaultdict(list)
        s.houses.append((what, x, z)); return len(s.houses) - 1
    def set_(s, x, y, z, name, nbt=None, **p):
        o = s.owner
        if o is not None and name != "air":
            q = s.cells.get((x, y, z))
            if q is not None and q != o and (x, y, z) in s.blocks and s.blocks[x, y, z][0] != "air": s.shared[q, o].append((x, y, z))
            s.cells[x, y, z] = o
        plain(s, x, y, z, name, nbt, **p)
    def paste_(s, b, x, y, z, turns=0):
        if s.owner is not None or b.size[0] < 6 or b.size[2] < 5: return paste(s, b, x, y, z, turns)
        s.owner = begin(s, f"building {b.size[0]}x{b.size[2]}", x, z); paste(s, b, x, y, z, turns); s.owner = None
    S.set, S.paste = set_, paste_
    def wrap(f, name):
        def g(b, cx, y, cz, *a, **k):
            if not isinstance(b, S) or b.owner is not None: return f(b, cx, y, cz, *a, **k)
            b.owner = begin(b, name, cx, cz); f(b, cx, y, cz, *a, **k); b.owner = None
        return g
    for n in ("pagoda", "pavilion", "arena"): setattr(sites, n, wrap(getattr(murim, n), n))

def look(name):
    watch(); Build.made = 0
    if name.startswith("hidden_"): import hidden; s = hidden.PLANS[name]()
    else: s = sites.ALL[name][0]()
    out = []
    for (a, b), cells in sorted(getattr(s, "shared", {}).items(), key=lambda e: -len(e[1])):
        ys = [c[1] for c in cells]; out.append(f"  {name}: {len(cells)} blocks, {s.houses[a]} in {s.houses[b]}, height {min(ys)} to {max(ys)}")
    owners, near = {}, collections.Counter()                        # roofs that touch
    for (x, y, z), o in getattr(s, "cells", {}).items():
        if s.blocks.get((x, y, z), ("",))[0].endswith("_eaves"): owners[x, y, z] = o
    for (x, y, z), o in owners.items():
        for q in ((x + 1, y, z), (x, y, z + 1), (x + 1, y + 1, z), (x, y + 1, z + 1), (x + 1, y - 1, z), (x, y - 1, z + 1)):
            if owners.get(q, o) != o: near[tuple(sorted((o, owners[q])))] += 1
    out += [f"  {name}: roofs touch along {n}, {s.houses[a]} and {s.houses[b]}" for (a, b), n in near.most_common()]
    return name, out

if __name__ == "__main__":
    names = sys.argv[1:] or [*(n for n in sites.ALL if sites.ALL[n][0]), *sites.hidden_names()]; bad = 0
    with ProcessPoolExecutor(min(8, len(names))) as pool:
        for n, out in pool.map(look, names): bad += len(out); print(f"{n}: {len(out)}"); print("\n".join(out[:8])) if out else None
    sys.exit(bad > 0)

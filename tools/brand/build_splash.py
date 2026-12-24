"""Builds the cold-start Lottie (files/splash*.json) from the existing Mew assets.

Uses the Mew splash ghost (mew_splash_icon.webp) and the Mew wordmark
(mew_brand_logo.svg) unchanged. Every app-icon option gets the same animation.
"""
import base64, io, json, re
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
RES = ROOT / "composeApp/src/commonMain/composeResources"
GHOST = ROOT / "composeApp/src/androidMain/res/drawable-nodpi/mew_splash_icon.webp"
WORDMARK = RES / "drawable/mew_brand_logo.svg"
OUT_NAMES = ["splash", "splash_gold", "splash_arctic_blue", "splash_emerald",
             "splash_rose_gold", "splash_copper", "splash_graphite"]
W = H = 1536
FR, OP = 60, 72
GHOST_PX = 560


def ease(t, v):
    return {"t": t, "s": v if isinstance(v, list) else [v],
            "i": {"x": [0.2], "y": [1]}, "o": {"x": [0.4], "y": [0]}}


def anim(*frames):
    return {"a": 1, "k": [ease(t, v) for t, v in frames]}


def static(v):
    return {"a": 0, "k": v}


def ghost_asset():
    im = Image.open(GHOST).convert("RGBA")
    im = im.crop(im.getbbox())
    side = max(im.size)
    sq = Image.new("RGBA", (side, side), (0, 0, 0, 0))
    sq.paste(im, ((side - im.width) // 2, (side - im.height) // 2))
    sq = sq.resize((GHOST_PX, GHOST_PX), Image.LANCZOS)
    buf = io.BytesIO(); sq.save(buf, "WEBP", quality=92, method=6)
    sq.save(RES / "drawable/launch_symbol.png", "PNG", optimize=True)
    return {"id": "ghost", "w": GHOST_PX, "h": GHOST_PX, "u": "", "e": 1,
            "p": "data:image/webp;base64," + base64.b64encode(buf.getvalue()).decode()}


def wordmark_shapes():
    svg = WORDMARK.read_text()
    vw, vh = map(float, re.search(r'viewBox="0 0 ([\d.]+) ([\d.]+)"', svg).groups())
    fill = re.search(r'fill="(#[0-9A-Fa-f]{6})"', svg).group(1)
    d = re.search(r' d="([^"]+)"', svg).group(1)
    toks = re.findall(r"[MCZ]|-?[\d.]+(?:e-?\d+)?", d)
    paths, cur, i, pos = [], None, 0, None
    while i < len(toks):
        t = toks[i]
        if t == "M":
            cur = {"v": [], "i": [], "o": []}; paths.append(cur)
            pos = [float(toks[i + 1]), float(toks[i + 2])]
            cur["v"].append(pos); cur["i"].append([0, 0]); cur["o"].append([0, 0]); i += 3
        elif t == "C":
            c1 = [float(toks[i + 1]), float(toks[i + 2])]
            c2 = [float(toks[i + 3]), float(toks[i + 4])]
            p = [float(toks[i + 5]), float(toks[i + 6])]
            cur["o"][-1] = [c1[0] - pos[0], c1[1] - pos[1]]
            cur["v"].append(p); cur["i"].append([c2[0] - p[0], c2[1] - p[1]]); cur["o"].append([0, 0])
            pos = p; i += 7
        elif t == "Z":
            if len(cur["v"]) > 1 and cur["v"][-1] == cur["v"][0]:
                cur["i"][0] = cur["i"].pop(); cur["v"].pop(); cur["o"].pop()
            i += 1
        else:
            raise ValueError(t)
    items = [{"ty": "sh", "nm": f"p{n}", "ks": static({"c": True, **{k: [[round(a, 2) for a in xy] for xy in p[k]] for k in "vio"}})}
             for n, p in enumerate(paths)]
    rgb = [int(fill[j:j + 2], 16) / 255 for j in (1, 3, 5)]
    items.append({"ty": "fl", "nm": "Fill", "c": static(rgb + [1]), "o": static(100), "r": 2})
    items.append({"ty": "tr", "p": static([0, 0]), "a": static([0, 0]), "s": static([100, 100]),
                  "r": static(0), "o": static(100), "sk": static(0), "sa": static(0)})
    return vw, vh, [{"ty": "gr", "nm": "Wordmark", "it": items}]


def build():
    vw, vh, shapes = wordmark_shapes()
    word_w = 900
    ws = word_w / vw * 100
    ghost_layer = {
        "ddd": 0, "ind": 1, "ty": 2, "nm": "Ghost", "refId": "ghost", "sr": 1,
        "ip": 0, "op": OP, "st": 0, "bm": 0,
        "ks": {"a": static([GHOST_PX / 2, GHOST_PX / 2, 0]),
               "o": anim((0, 0), (14, 100)),
               "r": static(0),
               "p": anim((0, [W / 2, H / 2, 0]), (24, [W / 2, H / 2, 0]), (46, [W / 2, 610, 0])),
               "s": anim((0, [70, 70, 100]), (20, [112, 112, 100]), (24, [112, 112, 100]), (46, [100, 100, 100]))},
    }
    word_layer = {
        "ddd": 0, "ind": 2, "ty": 4, "nm": "Mew wordmark", "sr": 1,
        "ip": 0, "op": OP, "st": 0, "bm": 0, "shapes": shapes,
        "ks": {"a": static([vw / 2, vh / 2, 0]),
               "o": anim((0, 0), (34, 0), (56, 100)),
               "r": static(0),
               "p": anim((0, [W / 2, 1150, 0]), (34, [W / 2, 1150, 0]), (56, [W / 2, 1110, 0])),
               "s": static([ws, ws, 100])},
    }
    doc = {"v": "5.12.2", "fr": FR, "ip": 0, "op": OP, "w": W, "h": H, "nm": "Mew Splash", "ddd": 0,
           "assets": [ghost_asset()], "layers": [word_layer, ghost_layer]}
    data = json.dumps(doc, separators=(",", ":"))
    for name in OUT_NAMES:
        (RES / f"files/{name}.json").write_text(data)
    print("wrote", len(OUT_NAMES), "files,", len(data), "bytes each")


if __name__ == "__main__":
    build()

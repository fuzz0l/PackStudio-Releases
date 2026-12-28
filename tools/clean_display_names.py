"""Produce stable Russian-friendly labels without changing resource IDs or save data."""
from pathlib import Path
from collections import Counter
import colorsys
import json
import re
import unicodedata
from PIL import Image

root = Path(__file__).resolve().parents[1] / "src/localEditor/resources/assets"
assets = root / "packstudio_cergif"

palette = [
    ("Алый", 0), ("Янтарный", 30), ("Золотой", 55), ("Лаймовый", 87),
    ("Изумрудный", 135), ("Бирюзовый", 175), ("Лазурный", 205),
    ("Синий", 230), ("Аметистовый", 270), ("Розовый", 325)
]

def colors(path):
    try:
        with Image.open(path) as image:
            image = image.convert("RGBA")
            image.thumbnail((96, 96))
            counts = Counter()
            for r, g, b, a in image.getdata():
                if a < 100:
                    continue
                h, s, v = colorsys.rgb_to_hsv(r/255, g/255, b/255)
                if v < .16: name = "Чёрный"
                elif s < .15: name = "Снежный" if v > .76 else "Серебристый" if v > .46 else "Графитовый"
                else: name = min(palette, key=lambda p: abs((h*360-p[1]+180)%360-180))[0]
                counts[name] += a * (0.32 + s + v*.3)
            return counts.most_common(1)[0][0] if counts else ""
    except (OSError, ValueError):
        return ""

def image_path(group, code, extra):
    if extra.startswith("item/"):
        return assets / ("textures/" + extra + ".png")
    if group == "armor":
        return assets / ("textures/entity/equipment/humanoid/" + code.split("/")[-1] + ".png")
    if group == "inventory":
        return assets / ("textures/gui/inv/" + code.split("/")[-1] + "/preview.png")
    if group == "fire":
        return assets / ("textures/gui/" + code + "/preview.png")
    if group.startswith("bloki"):
        return assets / ("textures/gui/" + code + "/0.png")
    path = assets / ("textures/gui/" + code + ".png")
    if path.exists():
        return path
    model = assets / ("models/item/" + code + ".json")
    if model.exists():
        for value in json.loads(model.read_text(encoding="utf-8")).get("textures", {}).values():
            if value.startswith("packstudio_cergif:"):
                return assets / ("textures/" + value.split(":", 1)[1] + ".png")
    return path

generic = {
    "xd", "pack", "assets", "auto", "awwwww545546346", "norm pokaz", "super cool rp", "super cool",
    "4хуйня 4рп 4гтска", "не огрызок", "111", "18", "default", "texture", "текстура",
    "обычный", "новый стиль", "индикация фт", "тут чарка", "charka", "norm"
}
translations = {
    "f": "F-Pack", "red": "Алый", "blue": "Лазурь", "green": "Изумруд", "silver": "Серебро",
    "white tee": "Белая классика", "dark heart": "Тёмное сердце", "gray": "Графит",
    "pink": "Сакура", "vampire": "Вампир", "red down grad": "Алый градиент",
    "whitedubinka": "Белая дубинка", "midas sword": "Меч Мидаса",
    "small sword": "Короткий меч", "katana": "Катана", "katana new": "Катана", 
    "cloud": "Облака", "starfield": "Звёздное небо", "sky": "Небо",
    "sky sunflare": "Солнечные лучи", "use totem": "Срабатывание тотема",
    "bowhit": "Попадание стрелы", "successful hit": "Попадание",
    "crit": "Критический удар", "strong": "Сильный удар",
}
group_names = {
    "sword":"клинок", "pickaxe":"инструмент", "axe":"инструмент",
    "lopata":"инструмент", "motiga":"инструмент", "arbalet":"арбалет",
    "luk":"лук", "udochka":"стиль", "trezubec":"трезубец", "mace":"стиль",
    "talisman":"талисман", "armor":"доспех", "sky":"небосвод", "baff":"эликсир",
    "hotbar":"интерфейс", "bossbar":"интерфейс", "glint":"блеск",
    "water":"поток", "fire":"огонь", "particle":"эффект",
}

def clean(raw):
    raw = unicodedata.normalize("NFKC", raw)
    raw = re.sub(r"\\+u00a7[0-9a-fk-or]|§[0-9a-fk-or]", "", raw, flags=re.I)
    raw = re.sub(r"(?i)https?://\S+|@[\w.-]+", "", raw)
    raw = re.sub(r"(?i)\b(?:\d{2,3}x|\d+(?:\.\d+)?k)\b", "", raw)
    raw = re.sub(r"(?i)(?:\(?v\d+(?:\.\d+)*\)?|\(\d+\)|\[(?:white|black|red)\]|\(алмаз\)|\(незер\))", " ", raw)
    raw = re.sub(r"(?i)\b(?:resource\s*pack|pack|rp|pvp version|official|edit|remake)\b", " ", raw)
    raw = re.sub(r"[^\w\s·+&'’#-]", " ", raw, flags=re.U)
    raw = re.sub(r"[_\s]+", " ", raw).strip(" .-·#_")
    return raw

def label_for(group, raw, code, extra):
    chunks = [clean(piece) for piece in raw.split(" · ")]
    chunks = [piece for piece in chunks if piece]
    original = clean(raw).casefold()
    if group == "talisman" and original.startswith("индикация фт"):
        tone = colors(image_path(group, code, extra))
        return (tone + " талисман").strip() or "Талисман"
    if group.startswith("sound_"):
        chunks = [p for p in chunks if p.casefold() not in ("крит", "тотем", "auto", "xd")]
        chunks = [re.sub(r"([a-z])([0-9]+)$", r"\1 \2", p, flags=re.I) for p in chunks]
    cleaned = " · ".join(chunks)
    if cleaned.casefold()=="f":cleaned="F-Pack"
    for word, friendly in sorted(translations.items(), key=lambda p: -len(p[0])):
        if word=="f":continue
        cleaned = re.sub(r"(?i)(?<!\w)" + re.escape(word) + r"(?!\w)", friendly, cleaned)
    first = chunks[0].casefold() if chunks else ""
    invalid = not cleaned or first in generic or original in generic or re.fullmatch(r"[\d\s#-]+", first) or re.search(r"(?i)хуй|пизд|бля|ебан|fuck|shit|wwww", cleaned)
    if invalid and not group.startswith("sound_"):
        tone = colors(image_path(group, code, extra))
        noun = group_names.get(group, "стиль")
        tail = " · " + chunks[-1] if group == "armor" and len(chunks) > 1 else ""
        cleaned = ((tone + " " + noun).strip() if tone else noun.capitalize()) + tail
    elif not cleaned:
        cleaned = "Звук тотема" if group == "sound_totems" else "Звук удара"
    cleaned = re.sub(r"(?i)\b(?:ф\.?т\.?|индикация фт)\b", "FunTime", cleaned).strip()
    cleaned = re.sub(r"\s+", " ", cleaned)
    if len(cleaned) > 36:
        words = cleaned.split()
        while len(" ".join(words)) > 36 and len(words) > 1:
            words.pop()
        cleaned = " ".join(words)[:36].strip(" ·")
    return cleaned[:1].upper() + cleaned[1:]

names = Counter()
used = set()
rows = []
for line in (assets / "catalog.tsv").read_text(encoding="utf-8").splitlines():
    group, raw, code, extra, source, tag = line.split("\t")
    name = label_for(group, raw, code, extra)
    key = (group, name.casefold())
    names[key] += 1
    base = name
    if names[key] > 1:
        tone = colors(image_path(group, code, extra))
        if tone and tone.casefold() not in name.casefold():
            name = base + " · " + tone
    suffix = 2
    candidate = name
    while (group, candidate.casefold()) in used:
        candidate = f"{name} · {suffix}"
        suffix += 1
    used.add((group, candidate.casefold()))
    rows.append(code + "\t" + candidate)

output = root / "localtexturestudio/display-names.tsv"
output.write_text("\n".join(rows) + "\n", encoding="utf-8")
print(f"Prepared {len(rows)} display names")

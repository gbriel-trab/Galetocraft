"""Faz a máscara de brilho de um corpo aprovado que veio sem ela: acendem só os pixels de fogo da própria textura, com a cor deles.

Pirococó V10: o miolo das caudas de chama, a beirada em brasa das penas da asa, a fênix do cinto e a íris. A textura não muda.

Uso: python ferramentas/mascara_de_brilho.py pirococo"""
import json, re, sys
from pathlib import Path
import numpy as np
from PIL import Image
MOD = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft"

# por espécie: (ossos, vermelho mínimo, verde mínimo, azul máximo) do que conta como fogo naquela parte
FOGO = {"pirococo": [(r"cauda_[mde]\d_brilho", 235, 110, 185), (r"chama_brilho", 235, 140, 140), (r"pisca_[de]_brilho", 235, 150, 100), (r"penas_[de]\d", 240, 140, 110)]}

def gravar(id_):
    g = json.loads((MOD / f"geckolib/models/entity/{id_}.geo.json").read_text(encoding="utf-8"))["minecraft:geometry"][0]
    t = np.array(Image.open(MOD / f"textures/entity/{id_}.png").convert("RGBA")); m = np.zeros_like(t); n = 0
    for b in g["bones"]:
        for padrao, r, v, a in FOGO[id_]:
            if not re.fullmatch(padrao, b["name"]): continue
            for c in b.get("cubes", []):
                for f in c["uv"].values():
                    (x, y), (w, h) = f["uv"], f["uv_size"]; x0, x1, y0, y1 = int(min(x, x + w)), int(max(x, x + w)), int(min(y, y + h)), int(max(y, y + h))
                    p = t[y0:y1, x0:x1].astype(int); q = (p[..., 3] > 0) & (p[..., 0] >= r) & (p[..., 1] >= v) & (p[..., 2] <= a); m[y0:y1, x0:x1][q] = t[y0:y1, x0:x1][q]
    Image.fromarray(m).save(MOD / f"textures/entity/{id_}_glowmask.png", optimize=True); print(f"{id_}: {int((m[..., 3] > 0).sum())} pixels acesos")

if __name__ == "__main__":
    for i in sys.argv[1:] or FOGO: gravar(i)

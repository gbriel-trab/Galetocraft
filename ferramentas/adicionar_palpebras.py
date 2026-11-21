"""Põe pálpebras de piscar num galeto pronto (o mesmo truque da Esporocó e do Cobblemon).

São duas placas de espessura 0, do tamanho do olho, guardadas 0,4 u atrás da cara (invisíveis com o olho aberto).
A animação traz as placas 0,6 u para a frente durante a piscada e elas cobrem o olho pintado. O olho e a cara
aprovados não mudam: só se pinta uma área livre e transparente da textura, que nenhuma face usa.

Uso: python ferramentas/adicionar_palpebras.py <id> [--salvar]
     sem --salvar só mostra o que faria; com --salvar grava o .geo.json e o .png no mod e em modelos/<id>/oficial/.
"""
import json
import shutil
import sys
from pathlib import Path

import numpy as np
from PIL import Image

RAIZ = Path(__file__).resolve().parent.parent
MOD = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"

# por espécie: a face da frente da cabeça (z), o olho (x de dentro e de fora, y de baixo, largura, altura) e a pintura
# da pálpebra fechada, linha 0 = em cima. As cores são as da própria cara, lidas da textura aprovada.
ESPECIES = {
    # Cocórrego v25: olho 3 × 3 (colunas 3–5 e 12–14, linhas 3–5 da cara 18 × 13); pele azul-clara por cima e o
    # cílio no preto da sombra da sobrancelha, embaixo
    "cocorrego": dict(z_cara=-11.0, x=(3, 6), y=46, w=3, h=3, pivo=[0, 47.5, -11],
                      linhas=[[(130, 179, 234)] * 3, [(130, 179, 234)] * 3, [(25, 25, 35)] * 3]),
    # Pirococó r22: olho 3 × 2 (colunas 1–3 e 6–8, linhas 3–4 da cara 10 × 7). A faixa preta da máscara desce sobre o
    # olho e embaixo fica o creme da bochecha: o olho "some" dentro da máscara, como fechado. O olho aberto (aprovado
    # em 20/11, "não mexer") fica igual.
    "pirococo": dict(z_cara=-5.5, x=(1, 4), y=37, w=3, h=2, pivo=[0, 38, -5.5],
                     linhas=[[(28, 18, 16)] * 3, [(242, 202, 160)] * 3]),
}
ESCONDE = 0.4      # quanto a placa fica atrás da cara com o olho aberto (a animação traz 0,6 para a frente)


def retangulos_usados(g):
    rs = []
    for b in g["bones"]:
        for c in b.get("cubes", []):
            uv = c.get("uv")
            if isinstance(uv, dict):
                for f in uv.values():
                    (u, v), (w, h) = f["uv"], f["uv_size"]
                    rs.append((min(u, u + w), min(v, v + h), abs(w), abs(h)))
            elif isinstance(uv, list):
                s = [int(abs(x) + 1e-4) for x in c["size"]]
                rs.append((uv[0], uv[1], 2 * s[2] + 2 * s[0], s[2] + s[1]))
    return rs


def lugar_livre(tex, usados, w, h, ja):
    H, W = tex.shape[:2]
    ocupado = np.zeros((H, W), bool)
    for u, v, rw, rh in usados + ja:
        ocupado[max(0, int(v)):int(np.ceil(v + rh)), max(0, int(u)):int(np.ceil(u + rw))] = True
    livre = (~ocupado) & (tex[..., 3] == 0)
    for v in range(H - h - 1, 0, -1):          # de baixo para cima, longe das peças grandes
        for u in range(W - w - 1, 0, -1):
            if livre[v - 1:v + h + 1, u - 1:u + w + 1].all():   # com 1 px de folga em volta
                return u, v
    raise SystemExit("sem espaço livre na textura")


def main():
    id_ = sys.argv[1]
    salvar = "--salvar" in sys.argv
    cfg = ESPECIES[id_]
    gp, tp = MOD / f"geckolib/models/entity/{id_}.geo.json", MOD / f"textures/entity/{id_}.png"
    geo = json.load(open(gp, encoding="utf-8-sig"))
    g = geo["minecraft:geometry"][0]
    if any(b["name"] == "palpebras" for b in g["bones"]):
        raise SystemExit(f"{id_} já tem pálpebras")
    tex = np.array(Image.open(tp).convert("RGBA"))
    usados, ja, cubos = retangulos_usados(g), [], []
    x0, x1 = cfg["x"]
    for lado, (xa, xb) in (("d", (-x1, -x0)), ("e", (x0, x1))):
        u, v = lugar_livre(tex, usados, cfg["w"], cfg["h"], ja)
        ja.append((u, v, cfg["w"], cfg["h"]))
        for j, linha in enumerate(cfg["linhas"]):
            for i, cor in enumerate(linha):
                tex[v + j, u + i] = (*cor, 255)
        cubos.append({"origin": [xa, cfg["y"], round(cfg["z_cara"] + ESCONDE, 3)], "size": [cfg["w"], cfg["h"], 0],
                      "uv": {"north": {"uv": [u, v], "uv_size": [cfg["w"], cfg["h"]]}}})
        print(f"pálpebra {lado}: x {xa}..{xb}, y {cfg['y']}..{cfg['y'] + cfg['h']}, textura em ({u}, {v})")
    # o osso entra logo depois da cabeça, filho dela (gira junto com o olhar). Inserido como TEXTO, no formato do
    # Blockbench, para o resto do arquivo ficar idêntico (diff só com o osso novo)
    n = lambda x: json.dumps(x)
    t5, t6, t7, t8 = "\t" * 5, "\t" * 6, "\t" * 7, "\t" * 8
    cub = ",\n".join(f'{t6}{{\n{t7}"origin": {n(c["origin"])},\n{t7}"size": {n(c["size"])},\n{t7}"uv": {{\n'
                     f'{t8}"north": {{"uv": {n(c["uv"]["north"]["uv"])}, "uv_size": {n(c["uv"]["north"]["uv_size"])}}}\n'
                     f'{t7}}}\n{t6}}}' for c in cubos)
    osso = (f'\t\t\t\t{{\n{t5}"name": "palpebras",\n{t5}"parent": "cabeca",\n{t5}"pivot": {n(cfg["pivo"])},\n'
            f'{t5}"cubes": [\n{cub}\n{t5}]\n\t\t\t\t}},\n')
    texto = gp.read_text(encoding="utf-8-sig")
    i = texto.index('"name": "cabeca"')
    fim = texto.index("\n\t\t\t\t},\n\t\t\t\t{", i) + len("\n\t\t\t\t},\n")
    texto = texto[:fim] + osso + texto[fim:]
    novo = json.loads(texto)["minecraft:geometry"][0]
    assert [b["name"] for b in novo["bones"]][:len(g["bones"])] and any(b["name"] == "palpebras" for b in novo["bones"])
    if not salvar:
        print(osso)
        print("(nada gravado: use --salvar)")
        return
    for destino in (MOD / "geckolib/models/entity", RAIZ / "modelos" / id_ / "oficial"):
        (destino / f"{id_}.geo.json").write_text(texto, encoding="utf-8")
    Image.fromarray(tex).save(tp)
    shutil.copy(tp, RAIZ / "modelos" / id_ / "oficial" / f"{id_}.png")
    print("gravado no mod e em modelos/%s/oficial/" % id_)


if __name__ == "__main__":
    main()

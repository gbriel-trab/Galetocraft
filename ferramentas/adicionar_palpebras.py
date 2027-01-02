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
# quem tem o olho pintado em placas inclinadas, e não na frente da cabeça: a pálpebra é outra placa igual, com a mesma face da textura
# transparente menos no olho. {placas}: quais cubos da cabeça; {olho}: em cada linha da face, a coluna de início e as cores.
PLACAS = {
    # Vésperon V5: a fenda azul (linhas 5 a 8 da face 13 × 15) apaga e fica a pele azul-noite, com a dobra lilás embaixo
    "vesperon": dict(placas=(2, 6), abre=0.34, sai=0.08,
                     olho={5: (3, [(23, 21, 47)]), 6: (4, [(23, 21, 47)] * 3), 7: (4, [(104, 88, 115), (23, 21, 47), (23, 21, 47), (23, 21, 47), (23, 21, 47), (23, 21, 47)]),
                           8: (5, [(104, 88, 115)] * 5)}),
    # Pirococó V10: o olho amarelo (linhas 2 a 5 da face 8 × 7) some debaixo da máscara escura, com o cílio de brasa embaixo. Cada olho é
    # um bloco só dele (pisca_d_brilho, pisca_e_brilho)
    "pirococo": dict(placas=(("pisca_d_brilho", 0), ("pisca_e_brilho", 0)), abre=0.60, sai=0.10,
                     olho={2: (1, [(32, 15, 35)] * 6), 3: (1, [(32, 15, 35)] * 6), 4: (1, [(32, 15, 35)] * 6), 5: (1, [(122, 46, 26)] * 6)}),
    # Abissário V1: o ouro do olho (linhas 1 a 10 da face 16 × 14) some debaixo das penas cinzentas da testa, com o risco preto embaixo
    "abissario": dict(placas=(1, 12), abre=0.34, sai=0.08,
                      olho={1: (10, [(96, 117, 117)] * 6), 2: (8, [(96, 117, 117)] * 8), 3: (6, [(96, 117, 117)] * 10), 4: (4, [(96, 117, 117)] * 12),
                            5: (2, [(96, 117, 117)] * 14), 6: (1, [(96, 117, 117)] * 15), 7: (1, [(114, 133, 124)] * 15), 8: (0, [(114, 133, 124)] * 12 + [(13, 14, 28)] * 4),
                            9: (0, [(13, 14, 28)] * 14), 10: (2, [(13, 14, 28)] * 5)}),
    # Glacibala e Orcarrasco V1: o dourado do olho (linhas 3 a 5 da face 11 × 7) some debaixo da pele da cara, com a dobra escura embaixo
    "glacibala": dict(placas=(3, 11), abre=0.30, sai=0.06,
                      olho={3: (2, [(207, 214, 246)] * 8), 4: (2, [(207, 214, 246)] * 7), 5: (3, [(124, 137, 192)] * 5), 6: (4, [(8, 8, 28)] * 3)}),
    "orcarrasco": dict(placas=(5, 13), abre=0.30, sai=0.06,
                       olho={3: (2, [(64, 70, 113)] * 8), 4: (2, [(45, 51, 86)] * 7), 5: (3, [(32, 36, 66)] * 5), 6: (4, [(8, 8, 28)] * 3)}),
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


def gira(graus):
    """A matriz de giro de um cubo nas medidas do arquivo, em que o x é espelhado (ver animacao/bedrock.py)."""
    x, y, z = np.radians(np.array(graus) * [-1, 1, -1])
    rx = np.array([[1, 0, 0], [0, np.cos(x), -np.sin(x)], [0, np.sin(x), np.cos(x)]])
    ry = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]])
    rz = np.array([[np.cos(z), -np.sin(z), 0], [np.sin(z), np.cos(z), 0], [0, 0, 1]])
    return rz @ ry @ rx


def em_placas(id_, salvar):
    cfg = PLACAS[id_]
    gp, tp = MOD / f"geckolib/models/entity/{id_}.geo.json", MOD / f"textures/entity/{id_}.png"
    geo = json.load(open(gp, encoding="utf-8")); g = geo["minecraft:geometry"][0]
    if any(b["name"] == "palpebras" for b in g["bones"]):
        raise SystemExit(f"{id_} já tem pálpebras")
    i = next(k for k, b in enumerate(g["bones"]) if b["name"] == "cabeca"); cabeca = g["bones"][i]
    tex = np.array(Image.open(tp).convert("RGBA"))
    de_quem = [p if isinstance(p, tuple) else ("cabeca", p) for p in cfg["placas"]]; cubo = {p: next(b for b in g["bones"] if b["name"] == p[0])["cubes"][p[1]] for p in de_quem}
    w, h = map(abs, cubo[de_quem[0]]["uv"]["north"]["uv_size"])
    u, v = lugar_livre(tex, retangulos_usados(g), w, h, [])
    for j, (de, cores) in cfg["olho"].items():
        for k, cor in enumerate(cores):
            tex[v + j, u + de + k] = (*cor, 255)
    cubos = []
    for n in de_quem:
        c = json.loads(json.dumps(cubo[n])); r = gira(c["rotation"])
        # fechada, ela fica {sai} para fora da placa, seja qual for o lado que a placa mostra; aberta, volta {abre} para dentro da cabeça
        normal = r @ np.array([0, 0, 1.0]); normal *= np.sign(normal[2] or 1)
        anda = r.T @ (-normal * cfg["sai"] + np.array([0, 0, cfg["abre"]]))
        c["origin"] = [round(float(a + b), 6) for a, b in zip(c["origin"], anda)]
        if n[0] != "cabeca": c["uv"] = {k: f for k, f in c["uv"].items() if k == "north"}      # o bloco do olho é grosso: a pálpebra é só a face da frente dele
        for f in c["uv"].values():
            x, l = f["uv"][0], f["uv_size"][0]
            f["uv"] = [u if l > 0 else u + w, v]
        cubos.append(c)
        print("placa", n, "anda", anda.round(3), "normal", normal.round(3), c["origin"])
    g["bones"].insert(i + 1, {"name": "palpebras", "pivot": cabeca["pivot"], "parent": "cabeca", "cubes": cubos})
    print(f"textura em ({u}, {v}), {w} × {h}; na animação: palpebras z {-cfg['abre']}")
    if not salvar:
        print("(nada gravado: use --salvar)")
        return
    gp.write_text(json.dumps(geo, separators=(",", ":"), ensure_ascii=False), encoding="utf-8")
    Image.fromarray(tex).save(tp)


def main():
    id_ = sys.argv[1]
    salvar = "--salvar" in sys.argv
    if id_ in PLACAS:
        return em_placas(id_, salvar)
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

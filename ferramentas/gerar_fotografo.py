"""O estúdio do fotógrafo da praça: a máquina de caixote com o pano preto, a armação do pano pintado, a máquina de levar e as molduras do álbum.

    python3 ferramentas/gerar_fotografo.py                 grava tudo
    python3 ferramentas/gerar_fotografo.py --ver FOLHA.png só desenha a folha de conferência

A pintura do pano não está aqui: é a terra de cada povo (ferramentas/gerar_fundos.py), que client/foto/PanoRenderer.java estende na armação e
no chão. Se mudar a largura ou a altura da armação, mude lá também (FotoTest confere).
"""
import json
import math
import sys

import numpy as np
from PIL import Image

import render_geo
from gente import RECURSOS, rgb, tom
from gerar_bancas import LATAO
from gerar_postos import CLARA, CORDA, CREME, ESCURA, MADEIRA, VERMELHO, pau
from itens import Item
from moveis import Movel, faces_do_bloco

PRETO, FOLE, VERNIZ, OURO = "#2B2630", "#5A2420", "#8A4A26", "#E3B04B"
#: a pintura vai de um lado ao outro entre os dois mastros, e o alto dela, em pontos de bloco (16 por bloco) a partir do chão
LARGO, ALTO = 42, 43


def aro(q, lado, raio, cor, cx, cy):
    w, h = q.medida(lado)
    for x in range(w):
        for y in range(h):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= raio:
                q.ponto(lado, x, y, tom(cor, q.r.uniform(-0.03, 0.03)))


def maquina():
    """A frente (norte) é a lente. Em cima dela, o passarinho de lata que todo mundo olha."""
    m = Movel("maquina")
    # o tripé: três pernas abertas, com ponteira de latão
    for i, (x, z, a, b) in enumerate(((-4, -3, 13, -15), (4, -3, 13, 15), (0, 4, -17, 0))):
        pau(m, (x - 1, 0, z - 1), (2, 16, 2), f"perna{i}", MADEIRA, (a, 0, -b), (x, 15, z))
        m.peca((x - 1, 0, z - 1), (2, 2, 2), f"ponteira{i}", 0.15, (a, 0, -b), (x, 15, z)).pintar(LATAO, "metal")
    m.peca((-4, 14, -4), (8, 1, 9), "prato").pintar(ESCURA, "madeira")
    m.peca((-1, 12, -1), (2, 2, 2), "parafuso").pintar(LATAO, "metal")
    # o caixote envernizado, com cantoneiras
    q = m.peca((-5, 15, -2), (10, 9, 8), "caixote").pintar(VERNIZ, "madeira")
    for lado in ("esquerda", "direita", "frente"):
        w, h = q.medida(lado)
        for x, y in ((0, 0), (1, 0), (0, 1), (w - 1, 0), (w - 2, 0), (w - 1, 1), (0, h - 1), (1, h - 1), (0, h - 2), (w - 1, h - 1), (w - 2, h - 1), (w - 1, h - 2)):
            q.ponto(lado, x, y, tom(LATAO, q.r.uniform(-0.05, 0.1)))
    # o fole, e a tábua da lente num trilho
    m.peca((-3, 15, -8), (6, 1, 6), "trilho", -0.05).pintar(CLARA, "madeira")
    for i, (l, a) in enumerate(((8, 7), (7, 6), (8, 7), (7, 6))):
        m.peca((-l / 2, 19.5 - a / 2, -3 - i), (l, a, 1), f"fole{i}").pintar(FOLE if i % 2 else tom(FOLE, 0.12), "couro")
    q = m.peca((-4, 15, -8), (8, 9, 1), "tabua").pintar(CLARA, "madeira")
    for y in range(9):
        for x in (0, 7):
            q.ponto("frente", x, y, tom(ESCURA, 0.05))
    # a lente: um canudo de latão de três caixas, com o vidro no fundo
    for i, (l, a) in enumerate(((6, 4), (4, 6), (5, 5))):
        m.peca((-l / 2, 19.5 - a / 2, -11), (l, a, 3), f"canudo{i}", -0.02 * i).pintar(LATAO, "metal")
    q = m.peca((-2.5, 17, -11.06), (5, 5, 0), "vidro")
    aro(q, "frente", 2.6, tom(LATAO, 0.2), 2.5, 2.5), aro(q, "frente", 1.9, "#23405E", 2.5, 2.5)
    q.ponto("frente", 1, 1, "#9CD2F0"), q.ponto("frente", 2, 1, "#5C92BC")
    # o pano preto, jogado por cima da parte de trás
    dobra = lambda q, lados: [q.coluna(lado, x, tom(PRETO, 0.09 if x % 3 == 1 else -0.12), 0, q.medida(lado)[1], 0.02) for lado in lados for x in range(q.medida(lado)[0]) if x % 3]
    q = m.peca((-6, 24, 1), (12, 1, 6), "pano").pintar(PRETO, "pano")
    q = m.peca((-6, 13, 6), (12, 12, 1), "pano_tras").pintar(PRETO, "pano")
    dobra(q, ("tras",)), q.franja("tras", PRETO, 0.5, 0, 2)
    for i, x in enumerate((-6, 5)):
        q = m.peca((x, 15, 1), (1, 9, 5), f"pano_lado{i}", 0.03).pintar(PRETO, "pano")
        dobra(q, ("direita", "esquerda"))
    # o passarinho: um galetinho de lata num arame
    m.peca((3, 24, -2), (1, 3, 1), "arame", -0.3).pintar(LATAO, "metal")
    m.peca((2, 26, -3), (3, 2, 3), "galetinho").pintar(OURO, "metal")
    m.peca((2.5, 28, -3.5), (2, 1, 2), "cabeca").pintar(OURO, "metal", k=0.08)
    m.peca((3, 29, -3.5), (1, 1, 2), "crista", -0.1).pintar(VERMELHO, "liso"), m.peca((3, 28, -4.5), (1, 1, 1), "bico", -0.25).pintar("#F0802C", "liso")
    m.peca((3, 27, 0), (1, 2, 1), "rabo", 0).pintar(VERMELHO, "liso")
    return m


def armacao():
    """A armação do pano, em três blocos de largura e três de altura: dois mastros, os pés, o rolo e as costas de lona."""
    m, chao = Movel("armacao"), -16 # o modelo é do bloco do meio, e cobre os nove
    for i, x in enumerate((-23.5, 20.5)):
        pau(m, (x, chao, 1), (3, 45, 3), f"mastro{i}")
        m.peca((x, chao + 45, 1), (3, 2, 3), f"bola{i}", 0.35).pintar(LATAO, "metal")
        pau(m, (x, chao, -6), (3, 2, 14), f"pe{i}", ESCURA)
        m.peca((x, chao + 41, 1), (3, 4, 3), f"no{i}", 0.4).pintar(CORDA, "palha")
    pau(m, (-23, chao + 43, 1.5), (46, 2, 2), "travessa", CLARA)
    # o rolo com o pano que sobrou
    q = m.peca((-LARGO // 2, chao + 42, 0), (LARGO, 4, 4), "rolo").pintar(CREME, "pano")
    for lado in ("frente", "tras", "cima", "baixo"):
        w, h = q.medida(lado)
        for y in range(h):
            if y == h - 1:
                q.linha(y, tom(CREME, -0.22), lado)
    for i, x in enumerate((-15, 0, 15)):
        m.peca((x - 1, chao + 42, 0), (2, 4, 4), f"cinta{i}", 0.2).pintar("#A3482E", "couro")
    m.peca((-LARGO // 2, chao, 1), (LARGO, 43, 1), "costas").pintar(CREME, "linho", k=-0.05)
    return m


# ---------------------------------------------------------------- a máquina de levar

def item():
    i = Item("maquina_emprestada")
    i.cano([(5, 13), (7, 5), (16, 2.6), (25, 5), (27, 13)], 1.1, "#7A4A2A", "couro")
    i.placa([(3, 11), (29, 11), (29, 28), (3, 28)], VERNIZ, "madeira")
    i.placa([(3, 11), (29, 11), (29, 14.4), (3, 14.4)], PRETO, "couro")
    for x, y in ((3.6, 27.2), (28.2, 27.2)):
        i.bola(x, y, 1.6, 1.6, LATAO, "metal")
    i.placa([(20, 7.6), (26, 7.6), (26, 11), (20, 11)], LATAO, "metal")
    i.bola(16, 20.6, 7.4, 7.4, LATAO, "metal"), i.bola(16, 20.6, 5.2, 5.2, "#2C2A34", "couro", borda=False), i.bola(16, 20.6, 3.9, 3.9, "#2F5F8C", "vidro", borda=False)
    i.desenho(14, 18, ("ww.", "w.."), {"w": "#E4F6FF"})
    i.bola(7.4, 17.8, 1.7, 1.7, VERMELHO, "gema")
    return i


# ---------------------------------------------------------------- as molduras do álbum

def moldura(nome, b):
    """Um quadrado que o jogo estica: os cantos ficam, as beiradas se repetem. {@code b}: a grossura, em pontos."""
    passo = {"papel": 8, "palha": 8, "barro": 12, "mosaico": 8, "latao": 12, "laca": 12, "casca": 12, "noite": 12}[nome]
    n = 2 * b + passo * (2 if passo < 12 else 1)
    a = np.zeros((n, n, 4), np.float32)
    r = np.random.default_rng(6)
    c = lambda t: np.array(rgb(t), np.float32)
    escuro = c("#2A140C")
    for y in range(n):
        for x in range(n):
            d = min(x, y, n - 1 - x, n - 1 - y)             # de fora para dentro
            if d >= b:
                continue
            ao_longo, deitado = (x, True) if min(y, n - 1 - y) <= min(x, n - 1 - x) else (y, False)
            k = (ao_longo - b) % passo
            canto = (x < b or x >= n - b) and (y < b or y >= n - b)
            luz = 1.07 if (y < b and deitado) or (x < b and not deitado) else 0.90
            alfa = 255
            if nome == "papel":                                                # papel de foto antiga, de beira serrilhada
                cor = c("#F7EDD6") * (0.98 + 0.03 * r.random())
                if d == 0:
                    alfa = 255 if k % 4 in (1, 2) or canto and (x + y) % 2 else 0
                    cor = c("#D8C6A0")
                if d == b - 1:
                    cor = c("#C9B48A")
            elif nome == "palha":                                              # trança de palha
                t = (k + (d if deitado else -d)) % 4
                cor = c(("#E8C873", "#D3A94E", "#B98A38", "#F3DB97")[t]) * luz
                if d in (0, b - 1):
                    cor = c("#8A6428")
            elif nome == "barro":                                              # barro pintado: triângulo branco, preto e vermelho
                m = (b - 1) / 2
                q = abs(k - 5.5) / 6
                cor = c("#A5482C") * luz
                if b > 4 and 0 < d < b - 1:
                    cor = c("#F2E3CC") if q < 1 - (d - 0.5) / (b - 1.5) else c("#2E2320")
                elif b <= 4 and d == 1:
                    cor = c("#F2E3CC") if k % 4 < 2 else c("#2E2320")
                if canto:
                    cor = c("#A5482C") * luz if abs(d - m) > 0.6 else c("#F2E3CC")
            elif nome == "mosaico":                                            # pastilhas azuis, brancas e verdes, com o rejunte claro
                p = 2 if b <= 4 else 3
                gx, gy = x // p, y // p
                cor = c(("#2F7FB8", "#EDF3F0", "#3FA58C", "#1F5E94")[(gx * 3 + gy * 2) % 4]) * (0.95 + 0.1 * r.random())
                if b > 4 and (x % p == p - 1 or y % p == p - 1):
                    cor = c("#D9D2C2")
                if d == b - 1:
                    cor = c("#23506E")
            elif nome == "laca":                                               # laca vermelha, com o filete e as emendas de ouro
                cor = c("#A81E1E") * luz * (1 if d % 2 or b <= 4 else 1.05)
                if b > 4:
                    raio = (1.0, 2.2, 3.4, 4.6)[min(3, max(0, d - 1))]                 # uma emenda torta que atravessa a beirada
                    if d in (1, 2, 3, 4) and abs(k - (2 + raio)) < .75 and not canto:
                        cor = c("#F2C84A") * luz
                    if d == 1 and k in (8, 9):
                        cor = c("#E0584A")
                elif d == 1 and k % 6 == 2:
                    cor = c("#F2C84A")
                if d == b - 1:
                    cor = c("#D9A22E")
                if canto and b > 4 and d in (2, 3):
                    cor = c("#F2C84A") if d == 2 else c("#8A1414")
            elif nome == "casca":                                              # casca de ovo pintada de sardas, com a rachadura de quem está nascendo
                cor = c("#F1E2C6") * luz * (0.98 + 0.04 * r.random())
                if r.random() < (0.13 if b > 4 else 0.16):
                    cor = c("#B98A5E" if r.random() < 0.7 else "#8FB7A8")
                if b > 4 and not canto and d == (4, 3, 2, 3, 4, 3, 2, 1, 2, 3, 4, 4)[k]:
                    cor = c("#6B4630")
                if d == b - 1:
                    cor = c("#E9A93C")
            elif nome == "noite":                                              # a noite das Lendas: azul fundo, uma estrela grande e outras pequenas, com a lua nos cantos
                cor = (c("#1C2356") if (x * 7 + y * 3) % 5 else c("#27306E")) * luz
                if b > 4 and not canto:
                    estrela = {(4, 2): "#FFF6CF", (3, 2): "#E8C65A", (5, 2): "#E8C65A", (4, 1): "#E8C65A", (4, 3): "#E8C65A", (9, 3): "#DCE4FF", (1, 4): "#9FAEE8", (11, 1): "#9FAEE8", (7, 1): "#6F7CC4"}
                    cor = c(estrela[k, d]) if (k, d) in estrela else cor
                elif b <= 4 and d == 1:
                    cor = c("#FFF0B8") if k % 6 == 2 else c("#8E9CE0") if k % 6 == 5 else cor
                if canto and b > 4:                                            # a lua crescente, de boca para fora
                    u, v = min(x, n - 1 - x) - 3.1, min(y, n - 1 - y) - 3.1
                    if math.hypot(u, v) < 2.2 and math.hypot(u + 1.1, v + 1.1) > 1.9:
                        cor = c("#FFE9A0")
                if d == b - 1:
                    cor = c("#C9A23C")
            else:                                                              # latão gravado, com um prego em cada canto
                cor = c("#D9A83F") * luz * (0.97 + 0.05 * r.random())
                if b > 4 and d == b // 2:
                    cor = c("#8F6420") if (k // 2) % 2 else c("#F6DB86")
                if d == b - 1:
                    cor = c("#7A5418")
                if canto and b > 4 and math.hypot(min(x, n - 1 - x) - 2.5, min(y, n - 1 - y) - 2.5) < 1.3:
                    cor = c("#FFF0B4")
            if d == 0 and nome != "papel":
                cor = escuro
            a[y, x] = (*cor.clip(0, 255), alfa)
    return Image.fromarray(a.round().astype(np.uint8)), n


def molduras():
    for nome in ("papel", "palha", "barro", "mosaico", "latao", "laca", "casca", "noite"):
        for b, resto in ((6, ""), (3, "_mini")):
            im, n = moldura(nome, b)
            arq = RECURSOS / f"textures/gui/sprites/foto/moldura_{nome}{resto}.png"
            arq.parent.mkdir(parents=True, exist_ok=True)
            im.save(arq, optimize=True)
            (arq.parent / (arq.name + ".mcmeta")).write_text(json.dumps({"gui": {"scaling": {"type": "nine_slice", "width": n, "height": n, "border": b}}}) + "\n")


# ---------------------------------------------------------------- tudo

def _escrever(onde, dado):
    onde.parent.mkdir(parents=True, exist_ok=True)
    onde.write_text(json.dumps(dado, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def gravar():
    maquina().salvar_bloco("fotografo")
    armacao().salvar_bloco("fotografo")
    _escrever(RECURSOS / "models/block/fotografo/vazio.json", {"textures": {"particle": "minecraft:block/spruce_planks"}})
    giros = {"north": 0, "east": 90, "south": 180, "west": 270}
    _escrever(RECURSOS / "blockstates/maquina_de_retrato.json", {"variants": {f"facing={l}": {"model": "galetocraft:block/fotografo/maquina", **({"y": y} if y else {})} for l, y in giros.items()}})
    _escrever(RECURSOS / "blockstates/pano_pintado.json", {"variants": {f"facing={l},parte={p}": {"model": "galetocraft:block/fotografo/" + ("armacao" if p == 4 else "vazio"),
                                                                                                  **({"y": y} if y and p == 4 else {})} for l, y in giros.items() for p in range(9)}})
    # os dois na mão e na aba do criativo; a armação é de três blocos, e encolhe para caber
    _escrever(RECURSOS / "items/maquina_de_retrato.json", {"model": {"type": "minecraft:model", "model": "galetocraft:block/fotografo/maquina"}})
    _escrever(RECURSOS / "items/pano_pintado.json", {"model": {"type": "minecraft:model", "model": "galetocraft:item/pano_pintado"}})
    _escrever(RECURSOS / "models/item/pano_pintado.json", {"parent": "galetocraft:block/fotografo/armacao", "display": {
        "gui": {"rotation": [14, 208, 0], "translation": [0, 0, 0], "scale": [0.27, 0.27, 0.27]}, "ground": {"translation": [0, 2, 0], "scale": [0.12, 0.12, 0.12]},
        "firstperson_righthand": {"rotation": [0, 200, 0], "translation": [0, 3, 0], "scale": [0.16, 0.16, 0.16]},
        "firstperson_lefthand": {"rotation": [0, 160, 0], "translation": [0, 3, 0], "scale": [0.16, 0.16, 0.16]}}})
    item().salvar("generated")
    molduras()
    print("estúdio gravado")


def ver(saida):
    fundo = (150, 176, 140)
    ims = []
    for m, escala, vistas in ((maquina(), 12, ((0, 0), (32, -20), (-34, -16), (150, -16))), (armacao(), 6, ((28, -14), (200, -10)))):
        faces = faces_do_bloco(m.bloco("x"), m.lado)
        tex = np.asarray(m.img).astype(np.float32)
        ims += [render_geo.desenhar(faces, tex, y, p, escala, fundo) for y, p in vistas]
    i = item().imagem()
    i = i.resize((i.width * 8, i.height * 8), Image.NEAREST)
    b = Image.new("RGB", i.size, (139, 139, 139))
    b.paste(i, (0, 0), i)
    ims.append(b)
    alt = max(i.height for i in ims)
    folha, x = Image.new("RGB", (sum(i.width for i in ims) + 8 * len(ims), alt + 400), fundo), 0
    for i in ims:
        folha.paste(i, (x, alt - i.height))
        x += i.width + 8
    x = 8
    for nome in ("papel", "palha", "barro", "mosaico", "latao", "laca", "casca", "noite"):
        for b in (6, 3):
            im, n = moldura(nome, b)
            l, h = (15, 11) if b == 3 else (24, 17)          # montada como o jogo monta: cantos fixos, meio repetido
            passo = n - 2 * b
            W, H = 2 * b + (l * 4 // passo) * passo, 2 * b + (h * 4 // passo) * passo
            t = Image.new("RGBA", (W, H), (90, 140, 170, 255))
            for yy in range(H):
                for xx in range(W):
                    sx = xx if xx < b else n - (W - xx) if xx >= W - b else b + (xx - b) % passo
                    sy = yy if yy < b else n - (H - yy) if yy >= H - b else b + (yy - b) % passo
                    c = im.getpixel((sx, sy))
                    if c[3]:
                        t.putpixel((xx, yy), c)
                    elif xx < b or yy < b or xx >= W - b or yy >= H - b:
                        t.putpixel((xx, yy), (230, 214, 180, 255))
            t = t.resize((W * 2, H * 2), Image.NEAREST)
            if x + t.width > folha.width:
                x, alt = 8, alt + 175
            folha.paste(t, (x, alt + 20))
            x += t.width + 10
    folha.save(saida)
    print(saida, folha.size)


if __name__ == "__main__":
    ver(sys.argv[2]) if sys.argv[1:2] == ["--ver"] else gravar()

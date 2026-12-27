"""O velho do Fim do mundo: o corpo, o manto de retalhos, a pedra em que ele se senta, a roda riscada e o manto de pendurar na parede.

Ele não é de povo nenhum: andou por todos. O manto tem um retalho de cada povo que o jogo conhece ({@code RETALHO}), e povo novo põe o dele
aqui. O retalho nasce apagado e acende quando alguém traz o prato daquela gente: são dois desenhos, um pintado no manto e o outro num osso
só dele ({@code retalho_<povo>}), que o jogo mostra ou esconde para cada pessoa.

Uso: python3 ferramentas/gerar_velho.py [--ver FOLHA.png]
"""
import copy
import json
import math
import random
import sys
from pathlib import Path

import numpy as np
from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
import render_geo
from gente import RECURSOS, mistura, rgb, tom
from moveis import Movel, faces_do_bloco
from roupeiro import vestir

DADOS = Path(__file__).resolve().parents[1] / "galetocraft/src/main/resources/galetocraft_dados"

NOITE, BARRA, LINHA = "#2C2740", "#5B4A78", "#E9DDBE"
ALTO, LARGO = 21, 18

# O pano de cada povo: a cor de baixo ("."), o desenho, posto no meio do retalho, e as cores dele.
RETALHO = {
    "estepe": ("#D8682E", [".cc..cc.", "c..cc..c", "c.cccc.c", "...cc...", ".cccccc.", "........"], {"c": "#F6ECD4"}),                     # feltro com o chifre do carneiro
    "nilo": ("#F4EEDC", ["TTTTTTTT", "........", "a..aa..a", ".aa..aa.", "a..aa..a", ".aa..aa."], {"a": "#2E8AC0", "T": "#B8442E"}),       # linho com a água do rio
    "edo": ("#2E4A86", ["..bbbb..", ".b....b.", "b..bb..b", "..b..b..", "bb....bb", "..bbbb.."], {"b": "#F2EEE2"}),                        # anil com ondas
    "amanha": ("#2F6E6A", ["..f..f..", ".ff..ff.", "..fllf..", "...ll...", "...ll...", "llllllll"], {"l": "#A8F0CC", "f": "#EDB63C"}),     # um broto feito de fio de luz
    "kassena": ("#EFE6D0", ["p..pp..p", "..pttp..", ".pt..tp.", ".pt..tp.", "..pttp..", "p..pp..p"], {"t": "#A8452C", "p": "#241C22"}),    # o losango das paredes de barro
    "andes": ("#B8243A", ["yyyyyyyy", "..t...t.", ".ttt.ttt", "tty.tty.", ".ttt.ttt", "mmmmmmmm"], {"y": "#F2C23A", "t": "#3FA7A3", "m": "#E05A9A"}),  # degraus do tear
    "fiorde": ("#D9A93A", ["..b...a.", ".b.b.a.a", "b...a...", "a...b...", ".a.a.b.b", "..a...b."], {"a": "#A8322C", "b": "#2C5A8C"}),                    # as duas fitas trançadas do tear de placas
    "samoa": ("#EAD9B2", ["a...b...", "aa..bb..", "aaa.bbb.", "...a...b", "..aa..bb", ".aaa.bbb"], {"a": "#A85F32", "b": "#4A2E20"}),                     # os triângulos do siapo
    "vietna": ("#6E3F86", ["...gg...", "..pppp..", ".ppyypp.", "..pppp..", "...gg...", "...g...."], {"p": "#F08A3C", "y": "#FFE59A", "g": "#F2C84A"}),                     # seda roxa com lanternas
    "persia": ("#A8243C", ["..a.....", "o.aa.a..", ".aaaaa.b", "..aaa.bb", "..o.o..b", "bbbbbbbb"], {"a": "#F1E7D2", "o": "#E8A422", "b": "#2A4C94"}),                     # o tapete das galinhas
    "maia": ("#F4EFE0", ["rrr.bbb.", "ryr.byb.", "rrr.bbb.", ".g...g..", ".gg.gg..", "oooooooo"], {"r": "#C8322E", "b": "#2F62B0", "y": "#EDB52E", "g": "#3F8E46", "o": "#E46A93"}),                     # a barra do hipil
}

def povos():
    """Os povos do jogo, na ordem em que os retalhos foram costurados."""
    tem = json.loads((DADOS / "povos.json").read_text(encoding="utf-8"))["povos"]
    faltam = [p for p in tem if p not in RETALHO]
    assert not faltam, "falta o retalho de %s" % ", ".join(faltam)
    return [p for p in RETALHO if p in tem]


def costura(quem, w, h, sorte=11):
    """Onde vai cada retalho num pano de w x h: linhas de panos que não se alinham. [(povo, x, y, largura, altura)]"""
    r = random.Random(sorte)
    n = len(quem)
    colunas = next(c for c in range(1, 9) if c * (c + 1) >= n)
    linhas = -(-n // colunas)
    l, y = [], 0
    for j in range(linhas):
        alto = (h - y) // (linhas - j) + (1 if (h - y) % (linhas - j) else 0)
        daqui = quem[j * colunas:(j + 1) * colunas]
        x = 0
        for i, p in enumerate(daqui):
            resto = len(daqui) - i
            larg = w - x if resto == 1 else (w - x) // resto + r.choice((-1, 0, 1))
            l.append((p, x, y, larg, alto))
            x += larg
        y += alto
    return l


def pano(povo, x, y, larg, alto):
    """A cor do pano deste povo neste ponto do retalho, e se ali há desenho."""
    fundo, linhas, cores = RETALHO[povo]
    j, i = y - (alto - len(linhas)) // 2, x - (larg - 8) // 2
    if not 0 <= j < len(linhas):
        return fundo, False
    letra = linhas[j][i % len(linhas[j])]                                         # num retalho mais largo o desenho continua
    return cores.get(letra, fundo), letra in cores


def _retalhos(pinta, w, h, aceso):
    """Chama pinta(povo, x, y, cor, é_do_desenho) para cada pixel dos retalhos."""
    for povo, x0, y0, larg, alto in costura(povos(), w, h):
        claro = sum(rgb(RETALHO[povo][0])) > 480
        for y in range(alto):
            for x in range(larg):
                c, desenho = pano(povo, x, y, larg, alto)
                ponto = (x in (0, larg - 1) or y in (0, alto - 1)) and (x + y) % 2 == 0
                if ponto:                                                         # a costura
                    c = ("#A07E52" if claro else LINHA) if aceso else tom(NOITE, .2)
                elif not aceso:
                    cinza = sum(rgb(c)) // 3
                    c = mistura(mistura(c, (cinza, cinza, cinza), .72), NOITE, .48)
                pinta(povo, x0 + x, y0 + y, c, desenho and not ponto)


# ---------------------------------------------------------------- o velho

def manto_de_retalhos(k):
    """Do ombro ao chão, com ele sentado. Os retalhos acesos ficam um tico para fora do pano."""
    w, _, d = k.tronco
    o = k.osso("manto", "body", (0, k.topo, d / 2))
    z, y0 = d / 2 + 0.6, k.topo - ALTO
    q = k.caixa(o, (-LARGO / 2, y0, z), (LARGO, ALTO, 1), "manto", 0.05).pintar(NOITE, "pano").linha(-1, BARRA).linha(0, BARRA)
    q.pintar(tom(NOITE, -.2), "pano", "frente")
    for s in (0, -1):
        q.coluna("tras", s, BARRA)
    _retalhos(lambda povo, x, y, c, _: q.ponto("tras", 1 + x, 1 + y, c), LARGO - 2, ALTO - 2, False)
    for povo, x0, y, larg, alto in costura(povos(), LARGO - 2, ALTO - 2):
        osso = k.osso("retalho_" + povo, o, (0, k.topo, z))
        # visto de trás, o x cresce ao contrário; e num pano sem grossura o lado de trás é o espelho do da frente, que é o que se pinta
        c = k.caixa(osso, (LARGO / 2 - 1 - x0 - larg, k.topo - 1 - y - alto, z + 1.3), (larg, alto, 0), "retalho_" + povo)
        _retalhos(lambda p, x, yy, cor, desenho, povo=povo, c=c, x0=x0, y=y, larg=larg: c.ponto("frente", larg - 1 - x + x0, yy - y, cor, desenho) if p == povo else None, LARGO - 2, ALTO - 2, True)
    k.balanca(o, "x", 1.5, 0.035, vento=4)
    # por cima dos ombros, aberto na frente
    p = k.caixa("body", (-w / 2 - 4, k.topo - 5, -d / 2 - 1), (w + 8, 5, d + 2), "manto_ombro", 0.6).pintar(NOITE, "pano").linha(-1, BARRA)
    for x in range(5, w + 3):
        for y in range(5):
            if abs(x - (w + 7) / 2) < 1 + y:
                p.ponto("frente", x, y, None)
    for x in range(w + 8):
        for y in range(d + 2):
            p.ponto("baixo", x, y, None)


def pedras(k):
    """A pedra dele, e outra ao lado, sempre vazia. São desenhadas com ele: ninguém quebra, e ele as leva embora quando se levanta."""
    r = random.Random(3)
    k.osso("pedras")
    for nome, x0, z0, larg, alto, fundo in (("pedra", -6, -7, 12, 8, 9), ("pedra_topo", -5, -6, 10, 1, 7), ("outra", 18, -6, 11, 7, 9), ("outra_topo", 19, -5, 9, 1, 7), ("lasca", 13, 1, 4, 3, 4)):
        y0 = {"pedra_topo": 8, "outra_topo": 7}.get(nome, 0)
        q = k.caixa("pedras", (x0, y0, z0), (larg, alto, fundo), nome).pintar("#DDDFA5", "pedra")
        for lado in ("frente", "tras", "direita", "esquerda", "cima"):
            w, h = q.medida(lado)
            for _ in range(w * h // 7):                                         # os furos da pedra do Fim
                q.ponto(lado, r.randrange(w), r.randrange(h), tom("#C3C68A", r.choice((-.1, -.2, .1))))


def velho():
    return vestir("velho_do_fim", dict(idade="velho", pele="canela", olho="cinza", cabelo=("coque", "branco"), barba=("barba", "branco"),
        roupa=[("calca", "#4E4460", 1, "linho", True), ("tunica", "#A08C6A", dict(gola="v", ate=5, barra="#6A5A44", material="linho", punho="#6A5A44")), ("faixa", "#C8402E"), ("sandalias",),
               (manto_de_retalhos,), (pedras,)]))


# ---------------------------------------------------------------- os dois enfeites que ele dá

GIZ, GIZ2 = "#F6EFD8", "#C9B8F0"


def roda(lado=48):
    """A roda riscada no chão: dois riscos de giz que se fecham, os sete cantos, e em cada um uma estrela pequena. 48 x 48, com furo no meio."""
    im = Image.new("RGBA", (lado, lado), (0, 0, 0, 0))
    r, meio = random.Random(8), (lado - 1) / 2
    def ponto(x, y, cor, forca=255):
        x, y = round(x), round(y)
        if 0 <= x < lado and 0 <= y < lado and im.getpixel((x, y))[3] < forca:
            im.putpixel((x, y), (*rgb(cor), forca))
    for raio, cor, falha in ((21.6, GIZ, .06), (20.8, GIZ, .3), (16.4, GIZ2, .22)):
        for g in range(720):
            a = math.radians(g / 2)
            onda = .35 * math.sin(a * 5 + raio)                                   # foi feito à mão
            if r.random() > falha:
                ponto(meio + (raio + onda) * math.cos(a), meio + (raio + onda) * math.sin(a), tom(cor, r.uniform(-.12, .05)))
    for n in range(7):
        a = math.radians(-90 + n * 360 / 7)
        x, y = meio + 19 * math.cos(a), meio + 19 * math.sin(a)
        for dx, dy, cor in ((0, 0, "#FFFFFF"), (1, 0, GIZ), (-1, 0, GIZ), (0, 1, GIZ), (0, -1, GIZ), (2, 0, GIZ2), (-2, 0, GIZ2), (0, 2, GIZ2), (0, -2, GIZ2)):
            ponto(x + dx, y + dy, cor, 255 if abs(dx) + abs(dy) < 2 else 170)
            im.putpixel((max(0, min(lado - 1, round(x + dx))), max(0, min(lado - 1, round(y + dy)))), (*rgb(cor), 255 if abs(dx) + abs(dy) < 2 else 190))
    return im


def manto_pendurado():
    """O manto inteiro, com todos os retalhos acesos, preso por três laços num pau roliço. Vai na parede: as costas ficam em z = 8."""
    m = Movel("manto_pendurado", 128)
    y = 31 - ALTO - 3
    q = m.peca((-LARGO / 2, y, 6.2), (LARGO, ALTO, 1), "manto", 0.0).pintar(NOITE, "pano").linha(-1, BARRA).linha(0, BARRA)
    for s in (0, -1):
        q.coluna("frente", s, BARRA)
    _retalhos(lambda povo, x, yy, c, _: q.ponto("frente", 1 + x, 1 + yy, c), LARGO - 2, ALTO - 2, True)
    for i, x in enumerate(range(-LARGO // 2, LARGO // 2, 3)):                     # a franja
        m.peca((x + 1, y - 2 - i % 2, 6.7), (1, 2 + i % 2, 0), "franja%d" % x).pintar(BARRA if i % 2 else LINHA, "linho", ("frente", "tras"))
    pau = m.peca((-12, y + ALTO + 1, 5.6), (24, 2, 2), "pau", -0.2).pintar("#6A4A30", "madeira")
    pau.linha(0, tom("#6A4A30", .2))
    for s in (-1, 1):
        m.peca((12 * s - 1, y + ALTO + 1, 5.6), (2, 2, 2), "ponta%d" % s, 0.15).pintar("#DDDFA5", "pedra")
    for x in (-7, -1, 5):
        m.peca((x, y + ALTO - 1, 5.6), (2, 4, 2), "laco%d" % x, 0.12).pintar("#C8402E", "pano").linha(-1, tom("#C8402E", -.3))
    return m


def escrever(arq, d):
    arq.parent.mkdir(parents=True, exist_ok=True)
    arq.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def gravar():
    velho().salvar("chefe")
    pasta, dados = "enfeite", RECURSOS.parent.parent / "data/galetocraft"
    im = roda()
    im.save(RECURSOS / "textures/block" / pasta / "roda_riscada.png", optimize=True)
    im.save(RECURSOS / "textures/entity/chefe/roda_riscada.png", optimize=True)
    plana = {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": "#roda", "roda": "galetocraft:block/%s/roda_riscada" % pasta}, "elements": [
        {"from": [-16, 0.25, -16], "to": [32, 0.25, 32], "shade": False, "light_emission": 9, "faces": {"up": {"uv": [0, 0, 16, 16], "texture": "#roda"}, "down": {"uv": [0, 16, 16, 0], "texture": "#roda"}}}]}
    escrever(RECURSOS / "models/block" / pasta / "roda_riscada.json", plana)
    escrever(RECURSOS / "blockstates/roda_riscada.json", {"variants": {"": {"model": "galetocraft:block/%s/roda_riscada" % pasta}}})
    escrever(RECURSOS / "models/item/roda_riscada.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "galetocraft:block/%s/roda_riscada" % pasta}})
    manto_pendurado().salvar_bloco(pasta)
    escrever(RECURSOS / "blockstates/manto_pendurado.json", {"variants": {"facing=%s" % l: {"model": "galetocraft:block/%s/manto_pendurado" % pasta} | ({"y": y} if y else {})
                                                                          for l, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    escrever(RECURSOS / "models/item/manto_pendurado.json", {"parent": "galetocraft:block/%s/manto_pendurado" % pasta, "display": {
        "gui": {"rotation": [10, 200, 0], "translation": [0, -3.4, 0], "scale": [.52, .52, .52]},
        "firstperson_righthand": {"rotation": [0, 160, 0], "translation": [0, 3.5, 0], "scale": [.24, .24, .24]},       # de cara para quem segura
        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 1, 0], "scale": [.25, .25, .25]}, "fixed": {"rotation": [0, 180, 0], "translation": [0, -4, 0], "scale": [.5, .5, .5]}}})
    sprites = RECURSOS / "textures/gui/sprites/velho"
    sprites.mkdir(parents=True, exist_ok=True)
    for povo in povos():
        retalho_na_tela(povo).save(sprites / ("retalho_%s.png" % povo), optimize=True)
    for nome in ("roda_riscada", "manto_pendurado"):
        escrever(RECURSOS / "items" / (nome + ".json"), {"model": {"type": "minecraft:model", "model": "galetocraft:item/" + nome}})
        escrever(dados / "loot_table/blocks" / (nome + ".json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "galetocraft:" + nome}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def retalho_na_tela(povo):
    """O retalho deste povo na tela da conversa: 12 x 9, com a costura em volta."""
    im, claro = Image.new("RGBA", (12, 9)), sum(rgb(RETALHO[povo][0])) > 480
    for y in range(9):
        for x in range(12):
            beira = x in (0, 11) or y in (0, 8)
            c = pano(povo, x, y, 12, 9)[0]
            im.putpixel((x, y), (*rgb(("#A07E52" if claro else LINHA) if beira and (x + y) % 2 == 0 else tom(c, -.25) if beira else c), 255))
    return im


def ver(saida):
    k = velho()
    senta = {"right_leg": {"rotation": [-56, 9, 0]}, "left_leg": {"rotation": [-56, -9, 0]}, "right_arm": {"rotation": [-35, 0, 4]}, "left_arm": {"rotation": [-35, 0, -4]}}
    def vista(yaw, pitch, escala, acesos, pose=None):
        b = copy.copy(k)
        b.ossos = {n: o for n, o in k.ossos.items() if not n.startswith("retalho_") or n[8:] in acesos}
        return b.vista(yaw, pitch, escala, pose)
    m = manto_pendurado()
    faces, tex = faces_do_bloco(m.bloco("x"), m.lado), np.asarray(m.img).astype(np.float32)
    chao = Image.new("RGB", (48 * 7, 48 * 7), (221, 223, 165))
    chao.paste(roda().resize(chao.size, Image.NEAREST), (0, 0), roda().resize(chao.size, Image.NEAREST))
    ims = [vista(28, -12, 9, [], senta), vista(180, 0, 9, []), vista(180, 0, 14, povos()), vista(148, -14, 12, povos()[:3], senta), render_geo.desenhar(faces, tex, 0, 0, 12, (150, 176, 140)),
           render_geo.desenhar(faces, tex, 34, -16, 9, (150, 176, 140)), chao]
    f = Image.new("RGB", (sum(i.width for i in ims), max(i.height for i in ims)), (150, 176, 140))
    x = 0
    for i in ims:
        f.paste(i, (x, f.height - i.height))
        x += i.width
    f.save(saida)
    print(saida, f.size)


if __name__ == "__main__":
    if "--ver" in sys.argv:
        ver(sys.argv[sys.argv.index("--ver") + 1])
    else:
        gravar()

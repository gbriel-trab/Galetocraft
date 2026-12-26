"""Os quatro enfeites que os donos das ruínas dão: relógio de sol, vitral de cogumelos, sino de bordo e biruta.

Uso, de dentro de ferramentas/: python3 gerar_enfeites.py             grava modelos, texturas, estados e itens
                                python3 gerar_enfeites.py --ver PASTA [nome…]   só desenha, para olhar

Os quatro acompanham o dia: cada um tem mais de um desenho, e o jogo troca de um para o outro (br.galetocraft.registro.EnfeiteDoDia).
"""
import json
import math
import sys
from pathlib import Path

from PIL import Image

from gente import FACES, LADOS, RECURSOS, tom
from moveis import Movel, ver_bloco

PASTA = "enfeite"
AREIA, AREIA_ESCURA, BRONZE, LATAO, FERRO = "#D9BE86", "#B08D55", "#B5793A", "#E0B04A", "#5A5F66"
CARVALHO, ESCURA, CLARA, CORDA = "#7A5230", "#4A2F1E", "#B98A56", "#C9A766"
CREME, VERMELHO, AZUL = "#F3E7C8", "#B93A2E", "#2F6E8E"


def pau(m, origem, tam, nome, cor=CARVALHO, giro=None, pivo=None, inflar=0.0):
    return m.peca(origem, tam, nome, inflar, giro, pivo).pintar(cor, "madeira")


# ---------------------------------------------------------------- relógio de sol: a coluna, o prato com as horas e a pena que faz sombra

def pedra(m, origem, tam, nome, cor=AREIA, inflar=0.0, giro=None, pivo=None):
    q = m.peca(origem, tam, nome, inflar, giro, pivo).pintar(cor, "pedra")
    for lado in FACES:
        w, h = q.medida(lado)
        for _ in range(w * h // 16):
            q.ponto(lado, q.r.randrange(w), q.r.randrange(h), tom(cor, q.r.choice((-0.2, 0.14))))
    return q


def relogio(m, _):
    pedra(m, (-5, 0, -5), (10, 2, 10), "pe", AREIA_ESCURA)
    pedra(m, (-4, 2, -4), (8, 1, 8), "degrau")
    c = pedra(m, (-2.5, 3, -2.5), (5, 6, 5), "coluna", AREIA, -0.1)
    for lado in LADOS:                                                      # caneluras
        for x in (1, 3):
            c.coluna(lado, x, tom(AREIA, -0.24))
    c.linha(0, AREIA_ESCURA), c.linha(-1, AREIA_ESCURA)
    pedra(m, (-3, 9, -3), (6, 1, 6), "capitel", AREIA_ESCURA, 0.2)
    # o prato redondo: três caixas cruzadas, com o tampo de bronze
    for i, (w, d) in enumerate(((14, 8), (8, 14), (12, 12))):
        p = pedra(m, (-w / 2, 10, -d / 2), (w, 2, d), f"prato{i}", AREIA, (0, 0.02, -0.02)[i])
        p.linha(0, tom(AREIA, 0.16)).linha(1, AREIA_ESCURA)
    # o mostrador: doze riscos numa folha rasa por cima do prato
    f = m.peca((-6, 12.06, -6), (12, 0, 12), "mostrador")
    for x in range(12):
        for z in range(12):
            r = math.hypot(x - 5.5, z - 5.5)
            if r < 6.1:
                f.ponto("cima", x, z, tom(BRONZE, 0.1) if r > 5.2 else tom(AREIA, 0.12) if r > 3.6 else tom(AREIA, -0.02))
    for h in range(12):
        a = 2 * math.pi * h / 12
        x, z = round(5.5 + 4.7 * math.sin(a) - 0.01), round(5.5 - 4.7 * math.cos(a) - 0.01)
        f.ponto("cima", x, z, VERMELHO if h % 3 == 0 else tom(AREIA_ESCURA, -0.4))
    # a pena de bronze, de pé no meio: é ela que faz a sombra
    a = m.peca((-0.5, 12, -0.5), (1, 6, 1), "haste", -0.12).pintar(LATAO, "metal")
    a.linha(0, tom(LATAO, 0.3))
    q = m.peca((-0.01, 12, -2.5), (0, 6, 5), "pena")
    for lado in ("direita", "esquerda"):
        q.desenho(lado, 0, 0, ["..l..", ".lbl.", "lbbl.", "lbbbl", ".lbl.", "..l.."], {"l": LATAO, "b": BRONZE})
    m.peca((-1, 12, -1), (2, 1, 2), "base_pena", 0.2).pintar(BRONZE, "metal")


def sombra(m, sufixo):
    """A sombra da pena às {@code hora} horas: de manhã cai para o oeste, passa pelo norte e à tarde cai para o leste."""
    hora = int(sufixo[1:])
    volta = math.radians((hora - 12) * 15)
    n = 3 + round(3 * abs(math.sin(volta)))
    s = m.peca((-1, 12.12, -n), (2, 0, n), "sombra", 0.0, (0, -(hora - 12) * 15, 0), (0, 12, 0))
    for z in range(n):
        for x in range(2):
            s.ponto("cima", x, z, "#3A2E3E" if z else "#6A5A5E")


# ---------------------------------------------------------------- vitral de cogumelos: a moldura de pedra escura e a mata no vidro

VIDRO = {"n": "#1C2350", "N": "#2C3A78", "a": "#4664A8", "l": "#F7E9A6", "L": "#FFF7D4", "v": "#2F6B4A", "V": "#4F9A5C", "r": "#C8322E", "R": "#E8604A",
         "b": "#F6EBD4", "t": "#D9B98A", "o": "#E8A03A", "O": "#F6C75A", "m": "#7A4F96", "p": "#A87BC4", ".": "#23232B"}
# 12 por 26: a lua, a copa, um cogumelo vermelho grande, um roxo e um dourado, com o chumbo entre os vidros
DESENHO = [
    "nnnNNNNNNnnn",
    "nnNNaaaaNNnn",
    "nNNa....aNNn",
    "nNa.lLLl.aNn",
    "NNa.LLLL.aNN",
    "NNa.LLLL.aNN",
    "nNa.lLLl.aNn",
    "nNNa....aNNn",
    "V.NNaaaaNN.V",
    "vV.NNNNNN.Vv",
    "vvV.nnnn.Vvv",
    ".vv..rr..vv.",
    "n..rrRRrr..n",
    "n.rRbRRRbr.n",
    ".rRRRRbRRRr.",
    ".rbRRRRRRbr.",
    ".rrrrrrrrrr.",
    "n...tbbt...n",
    "N.pp.bt.OO.N",
    ".pmmpbtOooO.",
    "pmbmmbtooboo",
    "..b..bt..b..",
    "V.b.Vbt.Vb.V",
    "vVb.vbtVvbVv",
    "vvVVvbtVvVvv",
    "vvvvvvvvvvvv",
]


def vitral(m, aceso):
    escura = "#4E4858"
    for x in (-8, 6):
        q = m.peca((x, 0, -1.5), (2, 32, 3), f"lado{x}").pintar(escura, "pedra")
        for y in range(3, 32, 7):
            q.linha(y, tom(escura, -0.35))
    for y, nome in ((0, "soleira"), (30, "verga")):
        q = m.peca((-6, y, -1.5), (12, 2, 3), nome).pintar(tom(escura, 0.08), "pedra")
        for x in (3, 8):
            for lado in ("frente", "tras"):
                q.coluna(lado, x, tom(escura, -0.35))
    m.peca((-1.5, 29.5, -2), (3, 2, 4), "fecho", 0.1).pintar(tom(escura, 0.2), "pedra")
    # os cantos de cima, em degrau: o arco
    for lado in (-6, 4):
        m.peca((lado, 28, -1), (2, 2, 2), f"arco{lado}", 0.05).pintar(escura, "pedra")
    v = m.peca((-6, 2, -0.5), (12, 28, 1), "vidro")
    for lado in ("frente", "tras"):
        for y in range(28):
            for x in range(12):
                c = DESENHO[max(0, min(25, y - 1))][x if lado == "frente" else 11 - x]
                cor = VIDRO[c]
                v.ponto(lado, x, y, tom(cor, 0.12 if aceso and c != "." else -0.04 if (x + y) % 3 else 0.05), brilha=aceso and c != ".")
    # um cogumelo de verdade no pé da moldura
    for x, h, cor in ((-7, 3, VIDRO["R"]), (5.6, 2, VIDRO["O"])):
        m.peca((x, 0, -3.4), (1, h, 1), f"pe_cogumelo{x}").pintar(VIDRO["b"], "liso")
        c = m.peca((x - 1, h, -4.4), (3, 2, 3), f"chapeu{x}", -0.1).pintar(cor, "liso", brilha=aceso)
        c.ponto("cima", 0, 1, "#FFFFFF", aceso), c.ponto("frente", 2, 0, "#FFFFFF", aceso), c.ponto("direita", 1, 1, "#FFFFFF", aceso)


# ---------------------------------------------------------------- sino de bordo: o cepo de madeira do navio, o arco de bronze e o sino que balança

ANGULO = {"": 0, "_a": 24, "_b": -24}


def sino(m, sufixo):
    q = pau(m, (-7, 0, -4), (14, 3, 8), "cepo", CARVALHO)
    for x in (2, 6, 10):
        q.coluna("cima", x, tom(CARVALHO, -0.28))
    for x in (-7, 5):
        f = m.peca((x, 0, -4), (2, 3, 8), f"cinta{x}", 0.12).pintar(FERRO, "metal")
        f.ponto("cima", 0, 2, tom(FERRO, 0.4)), f.ponto("cima", 0, 5, tom(FERRO, 0.4))
    for x in (-6.5, 4.5):
        pau(m, (x, 3, -1), (2, 11, 2), f"poste{x}", ESCURA)
        m.peca((x, 3, -1), (2, 2, 2), f"pe_poste{x}", 0.3).pintar(BRONZE, "metal")
        m.peca((x, 9, -1), (2, 1, 2), f"anel{x}", 0.25).pintar(LATAO, "metal")
    t = pau(m, (-8, 14, -1.5), (16, 2, 3), "travessa", CARVALHO)
    t.linha(0, tom(CARVALHO, 0.22))
    for x in (-8, 7):
        m.peca((x, 14, -1.5), (1, 2, 3), f"ponta{x}", 0.18).pintar(BRONZE, "metal")
    # o sino: anel, ombro, corpo, boca, badalo e a corda trançada
    g, p = (ANGULO[sufixo], 0, 0), (0, 14, 0)
    m.peca((-1, 12.4, -1), (2, 2, 2), "argola", -0.1, g, p).pintar(FERRO, "metal")
    m.peca((-1.5, 11, -1.5), (3, 2, 3), "ombro", 0.1, g, p).pintar(LATAO, "metal")
    c = m.peca((-2.5, 7, -2.5), (5, 5, 5), "corpo", 0.0, g, p).pintar(LATAO, "metal")
    c.linha(1, tom(BRONZE, -0.1))
    for lado in LADOS:
        c.coluna(lado, 1, tom(LATAO, 0.34), 0, 4)
        c.ponto(lado, 3, 3, tom(LATAO, -0.2))
    b = m.peca((-3.5, 5.4, -3.5), (7, 2, 7), "boca", 0.0, g, p).pintar(LATAO, "metal")
    b.linha(1, tom(BRONZE, 0.02)), b.pintar(tom(ESCURA, -0.3), "liso", "baixo")
    m.peca((-1, 4, -1), (2, 2, 2), "badalo", -0.15, (ANGULO[sufixo] * 1.4, 0, 0), p).pintar(FERRO, "metal")
    m.peca((-0.5, 0.6, -0.5), (1, 4, 1), "corda", 0.0, (ANGULO[sufixo] * 1.4, 0, 0), p).pintar(CORDA, "palha").linha(1, VERMELHO).linha(3, tom(CORDA, -0.3))


# ---------------------------------------------------------------- biruta: o mastro, o aro e a manga listrada, murcha, esticada ou doida

# cada gomo da manga: quanto ele cai em graus, do aro para a ponta
QUEDA = {"": (62, 78, 84, 86), "_chuva": (8, 12, 16, 22), "_a": (-16, 6, -12, 18), "_b": (18, -10, 20, -14)}
LADO = {"": (0, 0, 0, 0), "_chuva": (0, 2, -2, 3), "_a": (10, -16, 14, -20), "_b": (-12, 18, -14, 20)}


def biruta(m, sufixo):
    m.peca((-3, 0, -3), (6, 1, 6), "pe").pintar(FERRO, "metal")
    m.peca((-2, 1, -2), (4, 1, 4), "pe2").pintar(tom(FERRO, 0.12), "metal")
    q = m.peca((-1, 1, -1), (2, 29, 2), "mastro", -0.2).pintar(CREME, "madeira")
    for i, y in enumerate(range(0, 29, 4)):                                 # pintado de faixas, como mastro de porto
        if i % 2 == 0:
            q.pintar(VERMELHO, "madeira", LADOS, y0=y, y1=y + 3)
    m.peca((-1, 30, -1), (2, 1, 2), "topo", 0.1).pintar(LATAO, "metal")
    m.peca((-0.5, 31, -0.5), (1, 1, 1), "pino").pintar(LATAO, "metal")
    # o aro que segura a boca da manga
    for y in (23, 28):
        m.peca((-0.5, y, -4), (1, 1, 4), f"braco{y}", -0.2).pintar(FERRO, "metal")
    # a manga: quatro gomos que afinam, cada um pendurado na ponta do anterior
    x, y, z = 0.0, 26.0, -3.6
    for i, (larg, comp, cor) in enumerate(((6, 5, VERMELHO), (5, 4, CREME), (4, 4, VERMELHO), (3, 4, CREME))):
        queda, lado = math.radians(QUEDA[sufixo][i]), math.radians(LADO[sufixo][i])
        # a caixa nasce apontando para -z, com a boca em z = 0 do pivô
        g = m.peca((x - larg / 2, y - larg / 2, z - comp), (larg, larg, comp), f"gomo{i}", -0.02 * i, (QUEDA[sufixo][i], LADO[sufixo][i], 0), (x, y, z))
        g.pintar(cor, "pano")
        for face in ("direita", "esquerda", "cima", "baixo"):
            w, h = g.medida(face)
            for k in range(0, max(w, h), 2):
                g.ponto(face, k, 0, tom(cor, -0.18))
        if i == 0:
            g.pintar(tom(VERMELHO, -0.6), "liso", "tras")                   # a boca, aberta para o vento
        dz, dy, dx = -math.cos(queda) * math.cos(lado), -math.sin(queda), -math.sin(lado) * math.cos(queda)
        x, y, z = x + dx * (comp - 0.5), y + dy * (comp - 0.5), z + dz * (comp - 0.5)


BLOCOS = {"relogio_de_sol": (relogio, ("",)), "relogio_de_sol_sombra": (sombra, tuple(f"_{h}" for h in range(6, 19))), "vitral_de_cogumelos": (lambda m, s: vitral(m, s == "_aceso"), ("", "_aceso")),
          "sino_de_bordo": (sino, ("", "_a", "_b")), "biruta": (biruta, ("", "_chuva", "_a", "_b"))}


def fazer(nome, sufixo):
    m = Movel(nome, 16 if nome.endswith("sombra") else 128)
    BLOCOS[nome][0](m, sufixo)
    return m


# ---------------------------------------------------------------- os arquivos do jogo

GIROS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))
# no inventário: o desenho, o tamanho e quanto descer. Os de dois andares encolhem mais
NO_ITEM = {"relogio_de_sol": ("", 0.62, -1.6), "vitral_de_cogumelos": ("", 0.46, -3.6), "sino_de_bordo": ("", 0.62, -0.6), "biruta": ("_chuva", 0.4, -3.4)}
DADOS = RECURSOS.parent.parent / "data/galetocraft"


def escrever(arq, d):
    arq.parent.mkdir(parents=True, exist_ok=True)
    arq.write_text(json.dumps(d, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def modelo(nome, y=0):
    return {"model": f"galetocraft:block/{PASTA}/{nome}"} | ({"y": y} if y else {})


def estados():
    e = RECURSOS / "blockstates"
    # a sombra não gira com o bloco: o sol é um só
    escrever(e / "relogio_de_sol.json", {"multipart": [{"when": {"facing": l}, "apply": modelo("relogio_de_sol", y)} for l, y in GIROS]
                                         + [{"when": {"hora": str(h - 5)}, "apply": modelo(f"relogio_de_sol_sombra_{h}")} for h in range(6, 19)]})
    vazio = modelo("vazio")
    escrever(e / "vitral_de_cogumelos.json", {"variants": {f"facing={l},half=lower,aceso={a}": modelo("vitral_de_cogumelos" + s, y) for l, y in GIROS for a, s in (("false", ""), ("true", "_aceso"))}
                                              | {"half=upper": vazio}})
    escrever(e / "biruta.json", {"variants": {f"facing={l},half=lower,vento={v}": modelo("biruta" + s, y) for l, y in GIROS for v, s in enumerate(("", "_chuva", "_a", "_b"))} | {"half=upper": vazio}})
    escrever(e / "sino_de_bordo.json", {"variants": {f"facing={l},balanca={b}": modelo("sino_de_bordo" + ("" if b == 0 else "_a" if b % 2 == 0 else "_b"), y) for l, y in GIROS for b in range(7)}})
    escrever(RECURSOS / "models/block" / PASTA / "vazio.json", {"textures": {"particle": f"galetocraft:block/{PASTA}/vitral_de_cogumelos"}})


def gravar():
    for nome, (_, sufixos) in BLOCOS.items():
        for s in sufixos:
            fazer(nome, s).salvar_bloco(PASTA, s)
    estados()
    for nome, (sufixo, tam, desce) in NO_ITEM.items():
        escrever(RECURSOS / "models/item" / f"{nome}.json", {"parent": f"galetocraft:block/{PASTA}/{nome}{sufixo}", "display": {
            "gui": {"rotation": [22, 212, 0], "translation": [0, desce, 0], "scale": [tam] * 3}}})
        escrever(RECURSOS / "items" / f"{nome}.json", {"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}})
        alto = nome in ("vitral_de_cogumelos", "biruta")
        entrada = {"type": "minecraft:item", "name": f"galetocraft:{nome}"} | ({"conditions": [
            {"condition": "minecraft:block_state_property", "block": f"galetocraft:{nome}", "properties": {"half": "lower"}}]} if alto else {})
        escrever(DADOS / "loot_table/blocks" / f"{nome}.json", {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [entrada], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


if __name__ == "__main__":
    args = sys.argv[1:]
    if args[:1] == ["--ver"]:
        pasta, args = Path(args[1]), args[2:]
        pasta.mkdir(parents=True, exist_ok=True)
        for nome in args or BLOCOS:
            for s in BLOCOS[nome][1]:
                m = fazer(nome, s)
                ver_bloco(m, pasta / f"{nome}{s}.png", 9)
                print(f"{nome}{s}: {len(m.caixas)} peças, folha {m.lado}")
    else:
        gravar()

"""Os Mestres (os sete e os dois de fora, Granizo e Penumbra), um corpo para cada um, a partir da descrição oficial (galetocraft_dados/aprendizado.json, "visual").

Uso: python3 ferramentas/gente_mestres.py [--ver PASTA] [quem ...]
Saída: assets/galetocraft/gente/mestre/<id>.geo.json, textures/entity/mestre/<id>.png e <id>_brilho.png (o que fica aceso no escuro).
"""
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from gente import Boneco, mistura, rosto, tom

BRASA = ("#FFF3B0", "#FFC53A", "#FF8A1E", "#E8481A", "#A3201A")  # do miolo para a borda


def braseiro():
    """Forja que anda: crista de brasa como a de um galo, um braseiro aceso no ombro, cobre velho e a capa com a barra queimada."""
    b = Boneco("braseiro")
    pele, cabelo = "#A8683F", "#2B1C1C"
    vinho, cobre, ouro, couro = "#7A1C1E", "#B5653A", "#E8B23C", "#4A2A1E"
    c = b.corpo()
    rosto(c["cabeca"], pele, olho="#D9661C", sobrancelha=cabelo, bravo=1, bochecha="#C4583A")
    # cabeça raspada dos lados, com a sombra do cabelo
    for lado in ("direita", "esquerda", "tras"):
        c["cabeca"].pintar(mistura(pele, cabelo, 0.55), "cabelo", lado, y1=3 if lado != "tras" else 5)
    c["cabeca"].pintar(mistura(pele, cabelo, 0.6), "cabelo", "cima")
    c["cabeca"].pintar(mistura(pele, cabelo, 0.4), "cabelo", "frente", y1=0)
    for x in (0, 7):  # costeleta
        c["cabeca"].coluna("frente", x, cabelo, 1, 7)
    # crista: cinco gomos, da testa à nuca, pretos na raiz e acesos na ponta
    for i, (z, y, h) in enumerate(((-4.6, 31.0, 3), (-2.6, 31.4, 5), (-0.6, 31.4, 6), (1.4, 31.0, 5), (3.2, 28.6, 5))):
        g = b.caixa("hat", (-1, y, z), (2, h, 2), f"crista{i}", giro=(-14 + 13 * i, 0, 0), pivo=(0, y, z + 1))
        g.pintar(cabelo, "cabelo")
        for y0, cor in ((0, BRASA[1]), (1, BRASA[2]), (2, BRASA[3])):
            g.pintar(cor, "liso", "lados", y0=y0, y1=y0, brilha=True)
        g.pintar(BRASA[0], "liso", "cima", brilha=True)
    # barba em trança, com um anel de cobre e a ponta em brasa
    q = b.caixa("head", (-3, 23, -5), (6, 3, 1), "barba").pintar(cabelo, "cabelo")
    q.ponto("frente", 2, 0, tom("#8A3A2A", -0.1)), q.ponto("frente", 3, 0, tom("#8A3A2A", -0.1))
    b.caixa("head", (-2, 20, -5), (4, 3, 2), "barba2").pintar(cabelo, "cabelo")
    b.caixa("head", (-1, 19, -5), (2, 1, 2), "anel").pintar(cobre, "metal")
    q = b.caixa("head", (-1, 17, -5), (2, 2, 2), "ponta").pintar(cabelo, "cabelo", k=0.05)
    q.linha(1, BRASA[3], brilha=True), q.pintar(BRASA[2], "liso", "baixo", brilha=True)

    # túnica
    c["corpo"].pintar(vinho, "pano")
    for k in ("bd", "be"):
        c[k].pintar(vinho, "pano", y1=7).pintar(pele, "pele", y0=8)
    for k in ("pd", "pe"):
        c[k].pintar("#33191A", "pano").pintar(couro, "couro", y0=7)
    # peitoral de cobre, com a chama de ouro no meio e o azinhavre nos cantos
    p = b.caixa("body", (-5, 17, -3), (10, 7, 6), "peitoral").pintar(cobre, "metal")
    p.linha(0, ouro, k=0.1), p.linha(6, tom(cobre, -0.45))
    for lado in ("frente", "tras"):
        for x, y in ((1, 5), (2, 5), (8, 4), (8, 5), (1, 4)):
            p.ponto(lado, x, y, mistura(cobre, "#4FA08A", 0.55))
    p.desenho("frente", 3, 1, [".o..", ".oO.", "oOBo", "oBBo", ".oo."], {"o": ouro, "O": tom(ouro, 0.45), "B": BRASA[1]}, brilha="B")
    # cinto largo com chamas e a fivela
    f = b.caixa("body", (-5, 12, -3), (10, 3, 6), "cinto").pintar("#2A0F10", "couro")
    for lado in ("frente", "tras", "direita", "esquerda"):
        for x in range(f.medida(lado)[0]):
            f.ponto(lado, x, 2, BRASA[3 if x % 3 else 2]), f.ponto(lado, x, 1, BRASA[(2, 3, 4)[x % 3]] if x % 3 != 2 else "#2A0F10")
    v = b.caixa("body", (-2, 12, -4), (4, 3, 1), "fivela").pintar(ouro, "metal")
    v.ponto("frente", 1, 1, BRASA[2], True), v.ponto("frente", 2, 1, BRASA[1], True)
    # pano da frente, que balança, com chamas subindo da barra
    b.osso("pano", "body", (0, 12, -3))
    t = b.caixa("pano", (-2, 4, -4), (4, 8, 1), "pano").pintar(vinho, "pano", k=0.06)
    for x in (0, 3):
        t.coluna("frente", x, ouro)
    t.desenho("frente", 0, 3, ["....", ".r..", ".rr.", "rorr", "oyoo"], {"r": BRASA[4], "o": BRASA[3], "y": BRASA[1]})
    b.balanca("pano", "x", 2.5, 0.07, 0, passo=22)
    # abas da túnica, cada uma na sua perna
    for perna, x in (("right_leg", -5), ("left_leg", 0)):
        a = b.caixa(perna, (x, 6, -3), (5, 6, 6), f"aba_{perna}").pintar(vinho, "pano")
        a.linha(-1, ouro), a.linha(-2, tom(vinho, -0.4))
        a.pintar(tom(vinho, -0.5), "liso", "cima")
    # ombreira esquerda: três lâminas e um esporão de galo
    b.caixa("left_arm", (3, 21, -4), (7, 4, 8), "ombro_e").pintar(cobre, "metal").linha(-1, ouro)
    b.caixa("left_arm", (4, 19, -3), (6, 2, 6), "ombro_e2").pintar(tom(cobre, -0.12), "metal").linha(-1, tom(ouro, -0.25))
    b.caixa("left_arm", (8, 24, -1), (2, 4, 2), "esporao", giro=(0, 0, 26), pivo=(9, 24, 0)).pintar("#E9D9B4", "couro").linha(-1, ouro)
    # ombreira direita: um braseiro aceso
    b.caixa("right_arm", (-10, 21, -4), (7, 3, 8), "ombro_d").pintar(cobre, "metal").linha(-1, ouro)
    b.caixa("right_arm", (-9, 24, -3), (6, 3, 6), "bacia").pintar("#5B3A2C", "metal").linha(0, cobre, k=0.15).pintar("#1B0E0C", "liso", "cima")
    m = b.caixa("right_arm", (-8, 26, -2), (4, 2, 4), "carvao")
    m.pintar("#2A1614", "pedra")
    for lado in ("cima", "frente", "tras", "direita", "esquerda"):
        w, h = m.medida(lado)
        for y in range(h):
            for x in range(w):
                if (x * 2 + y * 3) % 5 < 3:
                    m.ponto(lado, x, y, BRASA[(x + y) % 3 + 1], True)
    chama = {"a": BRASA[0], "b": BRASA[1], "c": BRASA[2], "d": BRASA[3]}
    for i, g in enumerate((45, -45)):
        b.osso(f"chama{i}", "right_arm", (-6, 27, 0), (0, g, 0))
        q = b.caixa(f"chama{i}", (-9, 27, 0), (6, 7, 0), f"chama{i}")
        for lado in ("frente", "tras"):
            q.desenho(lado, 0, 0, ["..d...", "..dd..", ".dcd.d", ".dccdd", "dcbccd", "dcbbcd", ".cabc."], chama, brilha="abcd")
        b.balanca(f"chama{i}", "z", 5, 0.45, i * 1.7)
    # manoplas com rachaduras acesas
    for k, x in (("right_arm", -9), ("left_arm", 3.99)):
        a = b.caixa(k, (x, 11, -3), (5, 5, 6) if k == "right_arm" else (5, 5, 6), f"manopla_{k}").pintar(cobre, "metal", k=-0.05).linha(0, ouro)
        for lado in ("frente", "direita", "esquerda"):
            for px, py in ((1, 2), (2, 3), (2, 2), (3, 4)):
                a.ponto(lado, px, py, BRASA[2 if py < 4 else 3], True)
    # botas
    for k, x in (("right_leg", -5), ("left_leg", 0)):
        a = b.caixa(k, (x, 0, -3), (5, 5, 6), f"bota_{k}").pintar(couro, "couro").linha(0, cobre, k=0.1)
        a.pintar(cobre, "metal", "frente", y0=3)
    # capa curta, com a barra queimada ainda acesa
    b.osso("capa", "body", (0, 24, 3), (6, 0, 0))
    p = b.caixa("capa", (-5, 15, 3), (10, 9, 1), "capa").pintar("#4E1216", "pano")
    p.linha(0, ouro)
    b.osso("capa_barra", "capa", (0, 15, 3.5))
    p = b.caixa("capa_barra", (-5, 10, 3), (10, 5, 1), "capa_barra").pintar("#3A0D12", "pano", k=-0.05)
    corte = (1, 3, 2, 0, 1, 3, 1, 0, 2, 1)
    for lado in ("frente", "tras"):
        for x in range(10):
            n = corte[x if lado == "tras" else 9 - x]
            for y in range(n):
                p.ponto(lado, x, 4 - y, None)
            p.ponto(lado, x, 4 - n, BRASA[2], True), p.ponto(lado, x, 3 - n, BRASA[4], True)
    p.pintar("#3A0D12", "liso", ("direita", "esquerda"))
    p.pintar("#000000", "liso", "baixo")
    for x in range(10):
        p.ponto("baixo", x, 0, None)
    b.balanca("capa", "x", 3, 0.06, 0.4, passo=26), b.balanca("capa_barra", "x", 4, 0.06, 1.2, passo=14)
    return b


def mare():
    """O rio em pessoa: cabelo que quebra como onda, coroa de conchas, quimono com o mar na barra e um remo nas costas."""
    b = Boneco("mare")
    pele, cabelo, luz = "#C98B62", "#17324E", "#8FF2F0"
    azul, claro, espuma, prata, coral = "#2C5F9E", "#6FB4E2", "#E9F7F6", "#C3CEDA", "#E88C74"
    c = b.corpo(fino=True)
    rosto(c["cabeca"], pele, olho="#1F7A8C", sobrancelha="#1B2C40", boca="#A8483E", bochecha="#D98A6E", moca=True)
    k = c["cabeca"]
    k.pintar(cabelo, "cabelo", ("cima", "tras", "direita", "esquerda")), k.pintar(cabelo, "cabelo", "frente", y1=1)
    for lado, xs in (("direita", (5, 6, 7)), ("esquerda", (0, 1, 2))):  # o rosto aparece na frente da orelha
        for x in xs:
            for y in range(3, 8):
                k.ponto(lado, x, y, tom(pele, -0.06))
    for x, y in ((0, 2), (7, 2), (0, 3), (7, 3), (6, 2)):
        k.ponto("frente", x, y, tom(cabelo, 0.05))
    for x in (1, 6):  # um risco de rio em cada bochecha
        k.ponto("frente", x, 5, mistura(claro, pele, 0.35))
    # o cabelo: um capuz de fios, a crista da onda virando para a direita e o rabo que desce em três lances
    h = b.caixa("hat", (-4, 24, -4), (8, 8, 8), "cabelo", inflar=0.5)
    h.pintar(cabelo, "cabelo", ("cima", "tras")), h.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=6), h.pintar(cabelo, "cabelo", "frente", y1=0)
    for lado, xs in (("direita", range(4, 8)), ("esquerda", range(0, 4))):
        for x in xs:
            for y in range(2, 8):
                h.ponto(lado, x, y, None)
    h.ponto("frente", 5, 1, cabelo), h.ponto("frente", 6, 1, cabelo), h.ponto("frente", 7, 1, cabelo), h.ponto("frente", 7, 2, cabelo), h.ponto("frente", 0, 1, cabelo)
    def onda(q, borda=0):
        """Cacho de cabelo com a espuma na beirada de cima."""
        q.pintar(cabelo, "cabelo")
        for lado in ("direita", "frente", "esquerda", "tras"):
            for x in range(q.medida(lado)[0]):
                q.ponto(lado, x, borda, tom(claro, 0.1 if x % 2 else -0.2))
        return q
    # a onda sobe da direita dela, passa por cima da cabeça e quebra do outro lado
    for i, (o, t, g) in enumerate((((-5, 31, -4), (9, 3, 8), 5), ((-3, 33, -4), (8, 3, 7), 0), ((0, 35, -3), (7, 3, 6), -12), ((5, 33, -3), (4, 3, 5), -52), ((6, 30, -2), (3, 3, 4), -86))):
        q = onda(b.caixa("hat", o, t, f"onda{i}", giro=(0, 0, g)))
        w, d = t[0], t[2]
        for x in range(w):  # listras de água por cima e a espuma na ponta
            for y in range(d):
                if (x + y // 2) % 4 == 0:
                    q.ponto("cima", x, y, tom(claro, -0.25))
        if i >= 2:
            q.linha(0, espuma), q.pintar(espuma, "pano", "esquerda")
            for y in range(d):
                q.ponto("cima", w - 1, y, espuma), q.ponto("cima", w - 2, y, tom(claro, 0.1 if y % 2 else -0.1))
    b.osso("rabo1", "head", (0, 27, 4), (8, 0, 0))
    b.caixa("rabo1", (-3, 19, 3), (6, 9, 3), "rabo1").pintar(cabelo, "cabelo").linha(4, prata)
    b.osso("rabo2", "rabo1", (0, 19, 4.5), (-6, 0, 0))
    b.caixa("rabo2", (-2, 12, 3), (5, 7, 2), "rabo2").pintar(tom(cabelo, 0.10), "cabelo").linha(3, prata)
    b.osso("rabo3", "rabo2", (0.5, 12, 4), (-10, 0, 8))
    onda(b.caixa("rabo3", (-1, 8, 3), (4, 4, 2), "rabo3"), 2)
    for i, o in enumerate(("rabo1", "rabo2", "rabo3")):
        b.balanca(o, "x", 2 + i, 0.05, -0.8 * i, passo=12 - 3 * i), b.balanca(o, "z", 1.5 + i, 0.037, -0.9 * i)
    # coroa de conchas: um leque na testa e uma de cada lado
    q = b.caixa("hat", (-5, 29, -6), (4, 3, 1), "concha", giro=(0, 0, 18)).pintar("#F6E3CE", "pano")
    q.desenho("frente", 0, 0, ["_aa_", "abab", "bccb"], {"a": "#FFF6E8", "b": "#F0B9A0", "c": coral})
    q.desenho("tras", 0, 0, ["_aa_", "aaaa", "aaaa"], {"a": "#E8C8B0"})
    q.ponto("cima", 0, 0, None), q.ponto("cima", 3, 0, None)
    b.caixa("hat", (-5, 27, -3), (1, 3, 3), "caramujo_d").pintar("#F2D8C0", "pano").linha(1, coral)
    b.caixa("hat", (4, 27, -3), (1, 3, 3), "caramujo_e").pintar("#F2D8C0", "pano").linha(1, coral)
    b.osso("brinco", "head", (4.6, 27, -1.5))
    b.caixa("brinco", (4, 23, -2), (1, 4, 1), "brinco").pintar(prata, "metal").linha(3, luz, brilha=True).linha(2, luz, brilha=True)
    b.balanca("brinco", "z", 5, 0.08, 0.3, passo=6)

    # quimono: gola trespassada, ondas que sobem da barra
    c["corpo"].pintar(azul, "pano")
    c["corpo"].desenho("frente", 0, 0, ["..wppw..", "..wppw..", "...ww...", "....w..."], {"w": espuma, "p": pele})
    g = b.caixa("body", (-4, 12, -2), (8, 12, 4), "quimono", inflar=0.35).pintar(azul, "pano")
    g.desenho("frente", 0, 0, ["..w__w..", ".cw__wc.", "..cwwc..", "...cw...", "....cw.."], {"w": espuma, "c": claro})
    for lado in ("direita", "esquerda", "tras"):
        g.linha(0, espuma, lado)
    # faixa prateada larga, com o laço nas costas e conchas pendendo
    f = b.caixa("body", (-5, 13, -3), (10, 4, 6), "faixa").pintar(prata, "pano")
    f.linha(0, tom(prata, -0.25)), f.linha(-1, tom(prata, -0.30)), f.linha(1, claro, passo=3)
    f.desenho("frente", 3, 1, [".aa.", "abba"], {"a": "#FFF6E8", "b": coral})
    b.caixa("body", (-4, 13, 3), (8, 5, 2), "laco").pintar(tom(prata, 0.08), "pano").linha(0, espuma)
    b.osso("fita", "body", (0, 13, 4))
    q = b.caixa("fita", (-3, 6, 4), (6, 7, 0), "fita")
    for lado in ("frente", "tras"):
        q.pintar(prata, "pano", lado)
        for y in range(7):
            q.ponto(lado, 2, y, None), q.ponto(lado, 3, y, None)
        for x in (0, 1, 4, 5):
            q.ponto(lado, x, 6, espuma)
    b.balanca("fita", "x", 4, 0.07, 1, passo=24)
    # saia em dois lances: o mar com espuma e peixinhos
    b.osso("saia", "body", (0, 13, 0))
    s = b.caixa("saia", (-5, 7, -3), (10, 6, 6), "saia").pintar(azul, "pano")
    b.osso("saia_barra", "saia", (0, 7, 0))
    p = b.caixa("saia_barra", (-6, 1, -4), (12, 6, 8), "saia_barra").pintar(tom(azul, -0.18), "pano")
    p.pintar(azul, "liso", "cima")
    for q, alto, cor in ((s, 3, claro), (p, 1, claro), (p, 3, espuma)):
        n = 0
        for lado in ("direita", "frente", "esquerda", "tras"):
            for x in range(q.medida(lado)[0]):
                y = alto + (0, 0, 1, 1, 0, -1)[n % 6]
                q.ponto(lado, x, y, tom(cor, -0.05 if n % 2 else 0.1))
                if cor == espuma:
                    q.ponto(lado, x, y + 1, tom(claro, -0.1))
                n += 1
    for lado, x, y in (("frente", 3, 5), ("tras", 7, 5), ("esquerda", 2, 5), ("direita", 5, 5)):
        p.ponto(lado, x, y, luz, True), p.ponto(lado, x + 1, y, luz, True), p.ponto(lado, x + 2, y - 1, tom(luz, -0.3), True)
    b.balanca("saia_barra", "x", 1.2, 0.05, 0.6), b.balanca("saia_barra", "z", 1.5, 0.04, 0)
    # mangas compridas e abertas como nadadeira
    for lado, x, xx in (("d", -8, "bd"), ("e", 4, "be")):
        osso = "right_arm" if lado == "d" else "left_arm"
        c[xx].pintar(azul, "pano", y1=8).pintar(pele, "pele", y0=9)
        m = b.caixa(osso, (x if lado == "d" else 4, 14, -3), (4, 6, 6), f"manga_{lado}").pintar(azul, "pano")
        m.linha(-1, espuma), m.linha(-2, claro), m.pintar(tom(azul, -0.55), "liso", "baixo")
        b.osso(f"asa_{lado}", osso, (x + 2 if lado == "d" else 6, 14, 2))
        a = b.caixa(f"asa_{lado}", (x + 1 if lado == "d" else 5, 8, 1), (2, 6, 2), f"asa_{lado}").pintar(claro, "pano").linha(-1, espuma)
        a.franja("tras", sorte=3, maximo=2)
        b.balanca(f"asa_{lado}", "x", 4, 0.06, 0.5, passo=14)
        q = b.caixa(osso, (x - 0 if lado == "d" else 4, 12, -2), (3, 2, 4), f"pulseira_{lado}", inflar=0.25).pintar(prata, "metal").linha(1, luz, passo=3, brilha=True)
    # pés com sandália
    for xx in ("pd", "pe"):
        c[xx].pintar(tom(azul, -0.25), "pano", y1=8).pintar(pele, "pele", y0=9).linha(-1, "#7A5534").linha(9, "#D9B98A")
        c[xx].coluna("frente", 1, "#D9B98A", 10, 10), c[xx].coluna("frente", 2, "#D9B98A", 10, 10)
    # remo atravessado nas costas
    b.osso("costas_remo", "body", (0, 18, 4), (0, 0, 38))
    b.caixa("costas_remo", (-1, 6, 5), (1, 22, 1), "cabo").pintar("#8A5C36", "madeira").linha(10, prata).linha(12, coral)
    q = b.caixa("costas_remo", (-3, 27, 5), (5, 8, 1), "pa").pintar("#A8713F", "madeira")
    q.desenho("tras", 0, 0, ["_...._"[:5], ".....", "..c..", ".ccc.", "..c..", ".....", ".....", "_..._"], {"c": claro})
    q.desenho("frente", 0, 7, ["_..._"], {})
    q.ponto("tras", 0, 0, None), q.ponto("tras", 4, 0, None), q.ponto("frente", 0, 0, None), q.ponto("frente", 4, 0, None)
    return b


def verdejar():
    """Uma árvore velha que resolveu andar: galhos floridos no cabelo, manto de musgo e folhas, cogumelos no ombro e o cajado de raiz com a semente acesa."""
    b = Boneco("verdejar")
    pele, cabelo = "#8E5A3C", "#4A3524"
    musgo, folha, broto, raiz, flor, semente = "#4C6B35", "#6E9A3C", "#A9CC5A", "#7A5233", "#F4C542", "#D8FF8A"
    c = b.corpo(fino=True)
    k = rosto(c["cabeca"], pele, olho="#5B8A2A", sobrancelha="#3A2A1C", bochecha="#B0603E", idade=1)
    k.pintar(cabelo, "cabelo", ("cima", "tras")), k.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=3), k.pintar(cabelo, "cabelo", "frente", y1=1)
    for x, y in ((0, 2), (7, 2), (0, 3), (7, 3), (0, 4)):
        k.ponto("frente", x, y, tom(cabelo, 0.05))
    for x, y in ((1, 6), (6, 6), (3, 2)):  # sardas de musgo
        k.ponto("frente", x, y, mistura(pele, folha, 0.55))
    h = b.caixa("hat", (-4, 24, -4), (8, 8, 8), "cabelo", inflar=0.4)
    h.pintar(cabelo, "cabelo", ("cima", "tras")), h.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=2)
    for lado, xs in (("direita", (0, 1, 2)), ("esquerda", (5, 6, 7))):
        for x in xs:
            h.coluna(lado, x, cabelo, 3, 7, k=-0.06 * (x % 2))
    for lado in ("cima", "tras", "direita", "esquerda"):  # folhas miúdas no cabelo
        w, a = h.medida(lado)
        for i in range(9):
            x, y = h.r.randrange(w), h.r.randrange(a if lado in ("cima", "tras") else 3)
            h.ponto(lado, x, y, h.r.choice((folha, broto, musgo)))
    # galhos: dois de cada lado, com folhas e flores de ipê
    for s in (-1, 1):
        o = b.osso(f"galho{s}", "head", (3.0 * s, 31.5, 0), (0, 0, 20 * s))
        x = 2 if s > 0 else -4
        b.caixa(o, (x, 31, -1), (2, 6, 2), f"galho_a{s}").pintar(raiz, "madeira")
        p = b.osso(f"galho_b{s}", o, (3 * s, 36, 0), (-12, 0, 30 * s))
        b.caixa(p, (x if s > 0 else -4, 36, 0), (2, 5, 1), f"galho_c{s}").pintar(tom(raiz, 0.08), "madeira")
        p2 = b.osso(f"galho_d{s}", o, (3 * s, 35, 0), (10, 0, -34 * s))
        b.caixa(p2, (x if s > 0 else -4, 35, -1), (1, 5, 1), f"galho_e{s}").pintar(tom(raiz, 0.08), "madeira")
        for i, (oo, pos, t, cor) in enumerate(((p, (x - 1, 40, -1), (4, 2, 3), folha), (p2, (x - 2, 39, -2), (4, 2, 3), broto), (o, (x - 1, 34, -2), (3, 2, 2), musgo))):
            q = b.caixa(oo, pos, t, f"tufo{s}{i}").pintar(cor, "pedra")
            q.franja("frente", sorte=i, maximo=1), q.franja("tras", sorte=i + 5, maximo=1)
        q = b.caixa(p, (x, 42, 0), (2, 1, 2), f"flor{s}").pintar(flor, "pano")
        q.ponto("cima", 0, 0, tom(flor, 0.5))
        b.balanca(o, "z", 1.0, 0.04, s)
    # tranças com cipó
    for s in (-1, 1):
        o = b.osso(f"tranca{s}", "head", (4 * s, 25, -3))
        q = b.caixa(o, (3 if s > 0 else -5, 16, -4), (2, 9, 2), f"tranca{s}").pintar(cabelo, "cabelo")
        for y in range(1, 9, 2):
            q.linha(y, folha if y % 4 == 1 else tom(cabelo, -0.35), passo=2, fase=y // 2)
        q.linha(-1, flor)
        b.balanca(o, "x", 2.5, 0.05, s, passo=5)
    # vestido de baixo e avental de casca com bolsos de semente
    c["corpo"].pintar("#6B4A30", "linho")
    a = b.caixa("body", (-3, 10, -3), (6, 11, 1), "avental").pintar("#8A6440", "couro")
    a.linha(4, tom(raiz, -0.3), "frente", passo=2)
    for x, cor in ((0, flor), (3, "#C8553A")):
        a.desenho("frente", x, 7, ["bbb", "ccc", "ccc"], {"b": tom(raiz, -0.25), "c": tom("#8A6440", 0.12)})
        a.ponto("frente", x + 1, 6, cor), a.ponto("frente", x + 2, 6, tom(cor, -0.2))
    f = b.caixa("body", (-5, 12, -3), (10, 2, 6), "cinto", inflar=0.05).pintar(raiz, "madeira")
    f.linha(0, folha, passo=3)
    # saia de raízes e folhas em duas camadas
    b.osso("saia", "body", (0, 12, 0))
    s = b.caixa("saia", (-5, 6, -3), (10, 6, 6), "saia").pintar(musgo, "pano", k=-0.10)
    b.osso("saia_barra", "saia", (0, 6, 0))
    p = b.caixa("saia_barra", (-6, 1, -4), (12, 6, 8), "saia_barra").pintar(tom(musgo, -0.15), "pano")
    for q, cor in ((s, folha), (p, musgo)):
        for lado in ("direita", "frente", "esquerda", "tras"):
            w, alt = q.medida(lado)
            for x in range(w):
                y = 2 + (x * 5 % 3)
                q.ponto(lado, x, y, tom(cor, 0.1)), q.ponto(lado, x, y + 1, tom(cor, -0.12))
            q.franja(lado, sorte=w + alt, maximo=2 if q is p else 1)
    b.balanca("saia_barra", "z", 1.4, 0.04), b.balanca("saia_barra", "x", 1.0, 0.05, 0.7)
    for xx in ("pd", "pe"):
        c[xx].pintar(tom(pele, -0.08), "pele").linha(8, raiz).linha(10, raiz, passo=2)
        b.caixa("right_leg" if xx == "pd" else "left_leg", (-4 if xx == "pd" else 1, 0, -3), (3, 1, 1), f"dedos_{xx}").pintar(pele, "pele")
    for xx, osso, x in (("bd", "right_arm", -7), ("be", "left_arm", 4)):
        c[xx].pintar(tom(musgo, -0.1), "linho", y1=5).pintar(pele, "pele", y0=6)
        for y, xs in ((6, (0, 2)), (7, (1,)), (8, (0, 2)), (9, (1,))):  # cipó enrolado no braço
            for lado in ("frente", "tras", "direita", "esquerda"):
                for x2 in xs:
                    c[xx].ponto(lado, x2, y, folha)
        b.caixa(osso, (x, 14, -2), (3, 1, 4), f"pulseira_{xx}", inflar=0.3).pintar(raiz, "madeira")
    # manto: três fileiras de folhas nos ombros e a capa de musgo
    for i, (y, w, d, cor) in enumerate(((20, 14, 8, musgo), (22, 12, 7, folha), (23, 9, 6, broto))):
        q = b.caixa("body", (-w / 2, y, -d / 2), (w, 3, d), f"folhas{i}").pintar(cor, "pedra", k=-0.05)
        for lado in ("direita", "frente", "esquerda", "tras"):
            q.franja(lado, sorte=11 * i + len(lado), maximo=2)
            for x in range(1, q.medida(lado)[0], 3):
                q.ponto(lado, x, 0, tom(cor, 0.35)), q.ponto(lado, x, 1, tom(cor, 0.2))
    v = b.caixa("body", (-2, 20, -5), (4, 3, 1), "broche").pintar(raiz, "madeira")
    v.desenho("frente", 0, 0, [".aa.", "abba", ".aa."], {"a": tom(raiz, 0.25), "b": semente}, brilha="b")
    b.osso("capa", "body", (0, 22, 3), (5, 0, 0))
    q = b.caixa("capa", (-6, 10, 3), (12, 12, 1), "capa").pintar(musgo, "pano", k=-0.05)
    b.osso("capa_barra", "capa", (0, 10, 3.5))
    p = b.caixa("capa_barra", (-7, 3, 3), (14, 7, 1), "capa_barra").pintar(tom(musgo, -0.12), "pano")
    for z in (q, p):
        w, alt = z.medida("tras")
        for i in range(w * alt // 7):
            x, y = z.r.randrange(w), z.r.randrange(alt - 1)
            z.ponto("tras", x, y, z.r.choice((folha, tom(musgo, 0.12), broto))), z.ponto("tras", x, y + 1, tom(musgo, -0.3))
    for x in range(14):
        n = (2, 0, 1, 3, 1, 0, 2, 1, 3, 0, 1, 2, 0, 3)[x]
        for y in range(n):
            p.ponto("tras", x, 6 - y, None), p.ponto("frente", 13 - x, 6 - y, None)
    p.pintar(musgo, "liso", "baixo")
    for x in range(14):
        p.ponto("baixo", x, 0, None)
    b.balanca("capa", "x", 2, 0.05, 0.4, passo=20), b.balanca("capa_barra", "x", 3, 0.05, 1.3, passo=10)
    # cogumelos no ombro direito
    for i, (x, z, a, w) in enumerate(((-7, -2, 3, 3), (-5, 1, 2, 3), (-8, 1, 2, 2))):
        b.caixa("body", (x + (w - 1) / 2, 23, z + (w - 1) / 2), (1, a, 1), f"pe{i}").pintar("#E8DCC0", "pele")
        q = b.caixa("body", (x, 23 + a, z), (w, 1, w), f"chapeu{i}").pintar("#C8553A" if i != 1 else "#D98A3A", "pano")
        q.ponto("cima", 0, 0, semente, True), q.ponto("cima", w - 1, w - 2, semente, True), q.ponto("frente", 1, 0, semente, True)
    # cajado de raiz na mão esquerda, com a semente flutuando no meio da forquilha
    o = b.osso("cajado", "left_arm", (5.5, 13, 0), (0, 0, 0))
    b.caixa(o, (5, 1, -4), (1, 30, 1), "cabo").pintar(raiz, "madeira")
    b.caixa(o, (4, 9, -5), (3, 2, 3), "no1").pintar(tom(raiz, -0.12), "madeira")
    b.caixa(o, (4, 26, -5), (3, 3, 3), "no2").pintar(tom(raiz, -0.12), "madeira").linha(0, folha, passo=2)
    for i, (x, y, t, g) in enumerate(((3.5, 28, 6, -28), (6.5, 28, 6, 28), (0.8, 33, 5, 30), (9.2, 33, 6, -22))):  # a forquilha abre e fecha em volta da semente
        b.caixa(o, (x, y, -4), (1, t, 1), f"raiz{i}", giro=(0, 0, g), pivo=(x + 0.5, y, -3.5)).pintar(raiz, "madeira", k=0.05 * (i % 2))
    b.caixa(o, (8, 38, -5), (3, 1, 2), "folha_cajado", giro=(0, 0, 20)).pintar(folha, "pano").linha(0, broto, passo=2)
    b.osso("semente", o, (5.5, 34, -3.5))
    q = b.caixa("semente", (4, 32, -5), (3, 4, 3), "semente")
    q.pintar(semente, "pele", brilha=True), q.linha(0, "#F6FFD8", brilha=True), q.linha(-1, broto, brilha=True)
    b.balanca("semente", "y", 24, 0.05), b.balanca("semente", "z", 6, 0.07, 1)
    return b


def cascalho():
    """Um morro com barba: corpo largo, punhos de pedra, ombros de rocha com cristal aceso e a marreta nas costas."""
    b = Boneco("cascalho")
    pele, barba = "#8A5B3E", "#8C8A86"
    couro, pedra, clara, ferro, cristal = "#6B4329", "#6E6F73", "#9A9B9C", "#4C4F57", "#FFB347"
    c = b.corpo(tronco=(10, 12, 6), braco=(5, 12, 5), perna=(5, 11, 5))
    k = rosto(c["cabeca"], pele, olho="#C47A2A", sobrancelha=barba, bravo=1, idade=2)
    k.pintar(mistura(pele, "#5A4030", 0.35), "pele", "cima")
    for y in range(1, 6):  # cicatriz no olho esquerdo dele
        k.ponto("frente", 6, y, mistura(pele, "#E8C0A0", 0.55))
    k.ponto("frente", 6, 4, "#F0E9DC")
    # crista de rocha, partida, com um veio aceso
    for i, (z, w, h, g) in enumerate(((-4, 4, 3, -12), (-2, 3, 5, -4), (1, 4, 4, 8), (3, 3, 4, 24))):
        q = b.caixa("hat", (-w / 2, 30, z), (w, h, 3), f"crista{i}", giro=(g, 0, 0)).pintar(pedra, "pedra")
        q.pintar(clara, "pedra", "cima")
        q.ponto("frente", w // 2, h - 1, cristal, True), q.ponto("direita", 1, 0, cristal, True), q.ponto("esquerda", 1, h - 1, cristal, True)
    # barba de calçamento: pedras encaixadas que descem até o peito
    for i, (o, t) in enumerate((((-4, 22, -5.5), (8, 3, 3)), ((-3.5, 19, -6.5), (7, 3, 3)), ((-2.5, 16, -6.5), (5, 3, 2)), ((-1, 14, -6.5), (2, 2, 2)))):
        q = b.caixa("head", o, t, f"barba{i}").pintar(barba, "pedra", k=0.04 * i)
        for lado in ("frente", "direita", "esquerda"):
            w, h = q.medida(lado)
            for y in range(h):
                for x in range(w):
                    if (y + i) % 2 == 1 and (x + y) % 3 == 0 or (y + i) % 2 == 0 and x % 4 == 1:
                        q.ponto(lado, x, y, tom(barba, -0.42))
    q = b.caixas["barba0"]
    for x in (3, 4):
        q.ponto("frente", x, 0, "#6A3A30")
    for s in (-1, 1):  # bigode
        b.caixa("head", (0.5 if s > 0 else -4.5, 24, -6.5), (4, 1, 2), f"bigode{s}", giro=(0, 0, 14 * s)).pintar(clara, "pedra")
        b.caixa("head", (4 if s > 0 else -5, 23, -2), (1, 4, 3), f"costeleta{s}").pintar(barba, "pedra")
    # colete de couro cru aberto, camisa de saco e cinturão de geodo
    c["corpo"].pintar("#A08A66", "linho")
    v = b.caixa("body", (-5, 11, -3), (10, 12, 6), "colete", inflar=0.4).pintar(couro, "couro")
    for y in range(12):
        for x in range(4, 6) if y > 2 else range(3, 7):
            v.ponto("frente", x, y, None)
    for y in range(3, 12, 3):  # amarração
        v.ponto("frente", 3, y, "#D8B884"), v.ponto("frente", 6, y, "#D8B884")
        c["corpo"].ponto("frente", 4, y, "#D8B884"), c["corpo"].ponto("frente", 5, y, "#D8B884")
    v.linha(-1, tom(couro, -0.35)), v.linha(0, tom(couro, 0.2), ("tras", "direita", "esquerda"))
    f = b.caixa("body", (-6, 10, -4), (12, 3, 8), "cinto").pintar(tom(couro, -0.4), "couro").linha(1, "#C89A5A", passo=3)
    g = b.caixa("body", (-2, 9, -5), (4, 4, 1), "geodo").pintar(pedra, "pedra")
    g.desenho("frente", 0, 0, [".cc.", "cCCc", "cCwc", ".cc."], {"c": tom(cristal, -0.35), "C": cristal, "w": "#FFF0C0"}, brilha="cCw")
    # ombros de rocha em degraus, com cristais
    for s, osso in ((-1, "right_arm"), (1, "left_arm")):
        x = lambda a, w: a if s > 0 else -a - w
        for i, (a, y, z, t) in enumerate(((4, 20, -5, (8, 4, 10)), (5, 24, -4, (6, 2, 7)), (9, 22, -3, (4, 4, 6)))):
            q = b.caixa(osso, (x(a, t[0]), y, z), t, f"rocha{s}{i}").pintar(pedra, "pedra", k=0.05 * i).pintar(clara, "pedra", "cima")
            for lado in ("frente", "tras", "direita", "esquerda"):  # rachaduras e musgo
                w, h = q.medida(lado)
                m = q.r.randrange(1, max(2, w - 1))
                for y2 in range(h):
                    q.ponto(lado, m, y2, tom(pedra, -0.5))
                    m = max(0, min(w - 1, m + q.r.choice((-1, 0, 1))))
                q.ponto(lado, q.r.randrange(w), 0, "#6F8A45"), q.ponto(lado, q.r.randrange(w), 0, "#5C7A3A")
        for i, (a, y, z, h, g1, g2) in enumerate(((6, 25, 0, 6, 12, 14), (9, 25, -2, 5, -14, 30), (6, 25, 2, 4, 26, 4))):
            q = b.caixa(osso, (x(a, 2), y, z), (2, h, 2), f"cristal{s}{i}", giro=(g1, 0, g2 * s)).pintar(cristal, "pele", brilha=True)
            q.pintar("#FFF0C0", "liso", "cima", brilha=True), q.linha(-1, tom(cristal, -0.4), brilha=True)
        c["bd" if s < 0 else "be"].pintar("#A08A66", "linho", y1=4).pintar(pele, "pele", y0=5)
        # punhos de pedra com cinta de ferro
        q = b.caixa(osso, (x(4, 7), 10, -4), (7, 7, 8), f"punho{s}").pintar(pedra, "pedra")
        q.linha(0, ferro).linha(1, tom(ferro, 0.3), passo=3)
        for lado in ("frente", "direita", "esquerda", "tras"):
            w, h = q.medida(lado)
            for x2 in range(1, w, 2):  # nós dos dedos
                q.ponto(lado, x2, h - 1, tom(pedra, -0.5)), q.ponto(lado, x2, h - 2, tom(pedra, -0.35))
            q.ponto(lado, 2, 3, cristal, True), q.ponto(lado, 3, 4, cristal, True), q.ponto(lado, 3, 3, tom(cristal, -0.3), True)
    # calça e botas de bigorna
    for xx, osso, x in (("pd", "right_leg", -6), ("pe", "left_leg", 0)):
        c[xx].pintar("#4A3626", "pano")
        b.caixa(osso, (x, 7, -4), (6, 3, 2), f"joelho_{xx}").pintar(pedra, "pedra").pintar(clara, "pedra", "cima")
        q = b.caixa(osso, (x, 0, -4), (6, 5, 7), f"bota_{xx}").pintar(tom(couro, -0.25), "couro").linha(0, tom(couro, 0.2)).linha(-1, ferro)
        q.pintar(ferro, "metal", "frente", y0=2)
    # marreta de pedra atravessada
    o = b.osso("costas_marreta", "body", (0, 17, 5), (0, 0, -42))
    b.caixa(o, (-1, 5, 4), (2, 24, 2), "cabo").pintar("#7A5230", "madeira").linha(3, "#D8B884").linha(5, "#D8B884").linha(4, tom("#7A5230", -0.3))
    q = b.caixa(o, (-4, 27, 2), (8, 6, 6), "marreta").pintar(pedra, "pedra").pintar(clara, "pedra", "cima")
    for lado in ("frente", "tras", "cima", "baixo"):
        w, h = q.medida(lado)
        for y in range(h):
            q.ponto(lado, 1, y, ferro), q.ponto(lado, w - 2, y, ferro)
    q.ponto("tras", 3, 2, cristal, True), q.ponto("tras", 4, 3, cristal, True), q.ponto("tras", 4, 2, "#FFF0C0", True)
    return b


def ventania():
    """Ninguém nunca viu o cabelo dela parado: fios e lenço sempre soprados para o lado, mangas de pena e uma pipa às costas."""
    b = Boneco("ventania")
    pele, cabelo = "#D9A880", "#E4E6EE"
    linho, ceu, fundo, prata, sol, rubro = "#F2EEE0", "#7EC3EE", "#3F86C4", "#C9D3DE", "#F6C64A", "#E0584A"
    c = b.corpo(tronco=(7, 12, 4), braco=(3, 13, 3), perna=(3, 13, 3))
    k = rosto(c["cabeca"], pele, olho="#3F86C4", sobrancelha="#A9AEBE", boca="#C4685A", bochecha="#EBA68C", moca=True)
    k.pintar(cabelo, "cabelo", ("cima", "tras")), k.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=2), k.pintar(cabelo, "cabelo", "frente", y1=0)
    for x, y in ((0, 1), (1, 1), (2, 1), (0, 2), (7, 1)):
        k.ponto("frente", x, y, cabelo)
    for x, y in ((0, 5), (7, 5)):  # risco de azul no canto dos olhos
        k.ponto("frente", x, y, ceu)
    # cabelo soprado para a esquerda dela: franja, topete e quatro mechas que ondulam
    q = b.caixa("hat", (-4, 32, -4), (9, 2, 8), "topete", giro=(0, 0, 5)).pintar(cabelo, "cabelo")
    q = b.caixa("hat", (-1, 33, -5), (7, 2, 5), "topete2", giro=(0, 0, 14)).pintar(tom(cabelo, 0.2), "cabelo")
    for i, (y, z, L, h, d) in enumerate(((31, -3, 6, 3, 4), (28, -1, 7, 3, 4), (25, 0, 6, 3, 4), (33, -1, 5, 2, 5))):
        o = b.osso(f"mecha{i}", "head", (3.5, y, z + 2), (0, 18, (8, 4, 0, -2)[i]))
        b.caixa(o, (3 - (i == 3), y - h + 1, z), (L, h, d), f"mecha{i}").pintar(cabelo, "cabelo", k=-0.04 * i).linha(-1, tom(ceu, 0.2), passo=2)
        p = b.osso(f"mecha{i}_ponta", o, (3 + L - (i == 3), y, z + 2), (0, 10, (-10, -10, -10, 14)[i]))
        t = b.caixa(p, (3 + L - (i == 3), y - h + 1, z + 1), (5, h - 1, 2), f"mecha{i}_ponta").pintar(tom(cabelo, 0.15), "cabelo")
        t.pintar(ceu, "cabelo", ("frente", "tras"), x0=3)
        b.balanca(o, "z", 5, 0.11, i * 0.9, vento=10), b.balanca(p, "z", 9, 0.11, i * 0.9 - 0.9, vento=16), b.balanca(p, "y", 8, 0.09, i)
    h = b.caixa("hat", (-4, 25, 3), (8, 7, 2), "nuca").pintar(cabelo, "cabelo")
    h.franja("tras", sorte=4, maximo=2), h.franja("frente", sorte=4, maximo=2)
    # duas penas compridas atrás da orelha direita
    for i, (g, L, cor) in enumerate(((34, 9, linho), (58, 7, ceu))):
        o = b.osso(f"pena{i}", "head", (-4.5, 29, 0.5), (-12, 0, g))
        q = b.caixa(o, (-6, 29, 0.5), (3, L, 0), f"pena{i}")
        for lado in ("frente", "tras"):
            q.pintar(cor, "pena", lado)
            q.ponto(lado, 0, 0, None), q.ponto(lado, 2, 0, None), q.ponto(lado, 0, L - 1, None), q.ponto(lado, 2, L - 1, None)
            q.ponto(lado, 1, 0, rubro if i == 0 else sol), q.ponto(lado, 1, 1, rubro if i == 0 else sol)
        b.balanca(o, "z", 4, 0.13, i, vento=8)
    # blusa leve, colete azul e o cinto de argolas
    c["corpo"].pintar(linho, "pano")
    v = b.caixa("body", (-4, 18, -2), (8, 7, 4), "colete", inflar=0.3).pintar(ceu, "pano")
    v.desenho("frente", 2, 0, ["____", "p__p", ".__.", "....", "s..s", "...."], {"p": prata, "s": sol})
    v.linha(-1, sol), v.linha(-2, fundo)
    f = b.caixa("body", (-4, 12, -3), (8, 2, 6), "cinto").pintar(prata, "metal").linha(1, tom(prata, -0.3), passo=2)
    # calça larga, presa no tornozelo
    for xx, osso, x in (("pd", "right_leg", -5), ("pe", "left_leg", 0)):
        c[xx].pintar(linho, "pano", y1=9).pintar(pele, "pele", y0=10)
        q = b.caixa(osso, (x, 6, -3), (5, 6, 6), f"balao_{xx}").pintar(linho, "pano", k=-0.02)
        q.linha(-1, ceu), q.linha(-2, tom(linho, -0.15))
        for lado in ("frente", "tras", "direita", "esquerda"):
            q.escurecer(lado, 2, 1, 2, 4, -0.10)
        b.caixa(osso, (x + (1 if x < 0 else 0), 4, -2), (4, 2, 4), f"tornozelo_{xx}").pintar(prata, "metal")
        b.caixa(osso, (x + (1.5 if x < 0 else 0), 0, -3), (3, 1, 4), f"sapatilha_{xx}", inflar=0.1).pintar(fundo, "couro")
    # mangas de pena: cinco lâminas por braço, abrindo como asa
    for s, osso, xx in ((-1, "right_arm", "bd"), (1, "left_arm", "be")):
        c[xx].pintar(linho, "pano", y1=7).pintar(pele, "pele", y0=8)
        x = 4 if s > 0 else -7
        b.caixa(osso, (x, 22, -2), (3, 4, 4), f"ombro{s}", inflar=0.35).pintar(ceu, "pano").linha(-1, sol)
        for y in (13, 16):
            b.caixa(osso, (x, y, -2), (3, 1, 4), f"bracelete{s}{y}", inflar=0.25).pintar(prata, "metal")
        for i in range(5):
            y, L = 23 - 2 * i, (8, 9, 9, 8, 6)[i]
            o = b.osso(f"asa{s}{i}", osso, ((5.5) * s, y, 1.5), (52 - 7 * i, 0, 0))
            q = b.caixa(o, (5.5 * s - 0.0, y - L, 0), (0, L, 3), f"asa{s}{i}")
            for lado in ("direita", "esquerda"):
                q.pintar((linho, ceu, linho, ceu, fundo)[i], "pena", lado)
                q.linha(-1, (ceu, fundo, ceu, fundo, "#2C5F94")[i], lado), q.linha(-2, (ceu, fundo, ceu, fundo, "#2C5F94")[i], lado, passo=2)
                q.ponto(lado, 0, -1, None), q.ponto(lado, 2, -1, None)
            b.balanca(o, "x", 3, 0.09, -0.5 * i, passo=8, vento=9)
    # lenço comprido: volta no pescoço e quatro lances ao vento
    q = b.caixa("body", (-5, 23, -3), (10, 3, 7), "lenco").pintar(fundo, "pano", k=0.1)
    q.linha(1, tom(fundo, 0.3), passo=2)
    pai, x, y = "body", 3.0, 25.0
    for i in range(4):
        o = b.osso(f"lenco{i}", pai, (x, y, 4), (0, 28 if i == 0 else 4, -20 if i == 0 else 7))
        q = b.caixa(o, (x, y - 3, 4), (7, 4, 1) if i < 3 else (6, 4, 1), f"lenco{i}").pintar(mistura(fundo, ceu, i / 3), "pano")
        for lado in ("frente", "tras"):
            q.linha(0, sol if i % 2 else linho, lado, passo=2), q.linha(-1, tom(fundo, -0.2), lado)
        if i == 3:
            for lado, xs in (("tras", (0, 1)), ("frente", (4, 5))):
                for a in xs:
                    for y2 in (1, 3):
                        q.ponto(lado, a, y2, None)
            for a in range(6):
                q.ponto("esquerda", 0, a, None)
        b.balanca(o, "z", 4 + 2 * i, 0.10, -0.9 * i, passo=0, vento=8), b.balanca(o, "y", 6 + 3 * i, 0.08, -0.8 * i, passo=-6)
        pai, x = o, x + 7
    # pipa às costas, com a rabiola
    o = b.osso("costas_pipa", "body", (0, 20, 5), (-6, 0, 45))
    q = b.caixa(o, (-6, 14, 5), (12, 12, 0), "pipa")
    for lado in ("frente", "tras"):
        for y in range(12):
            for x2 in range(12):
                cor = (rubro, sol, ceu, linho)[(x2 >= 6) + 2 * (y >= 6)]
                q.ponto(lado, x2, y, tom(cor, q.r.uniform(-0.03, 0.03) + (0.05 if (x2 + y) % 2 else 0)))
        for i in range(12):
            q.ponto(lado, i, 11 - i, "#8A6440"), q.ponto(lado, i, i, "#8A6440"), q.ponto(lado, i, 0, tom(linho, -0.1)), q.ponto(lado, 0, i, tom(linho, -0.1))
            q.ponto(lado, i, 11, tom(linho, -0.1)), q.ponto(lado, 11, i, tom(linho, -0.1))
    pai, y = "body", 12.0
    for i in range(3):
        o = b.osso(f"rabiola{i}", pai, (0, y, 5.5), (10 if i == 0 else 4, 0, 0))
        q = b.caixa(o, (-2, y - 5, 5.5), (4, 5, 0), f"rabiola{i}")
        for lado in ("frente", "tras"):
            for j, l in enumerate((".kk.", "aakb", "aakb", ".kk.", ".kk.")):
                for x2, ch in enumerate(l):
                    if ch != "." and not (ch == "k" and x2 == 2 and l[1] == "k"):
                        q.ponto(lado, x2, j, {"k": "#8A6440", "a": (rubro, sol, ceu)[i], "b": (sol, ceu, rubro)[i]}[ch])
        b.balanca(o, "x", 5 + 2 * i, 0.09, -0.8 * i, passo=16 - 4 * i, vento=10), b.balanca(o, "z", 5 + 2 * i, 0.07, -0.7 * i)
        pai, y = o, y - 5
    return b


def faisca():
    """Inventor que levou o raio para casa: cabelo em pé, óculos de lente acesa, casaca com luvas de cobre e um par de bobinas chiando nas costas."""
    b = Boneco("faisca")
    pele, cabelo = "#A9714A", "#2A1D18"
    casaca, amarelo, cobre, zinabre, aco, raio, lente = "#24325E", "#F2C230", "#B9683A", "#5AA892", "#8E9AA8", "#FFF27A", "#7FF0FF"
    c = b.corpo()
    k = rosto(c["cabeca"], pele, olho="#3E5C9A", sobrancelha=cabelo, bravo=-1, bochecha="#C8704E")
    k.pintar(cabelo, "cabelo", ("cima", "tras")), k.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=3), k.pintar(cabelo, "cabelo", "frente", y1=1)
    k.pintar(mistura(pele, cabelo, 0.5), "cabelo", "tras", y0=6)
    for x in (2, 3, 4, 5):  # bigodinho e um risco de fuligem
        k.ponto("frente", x, 6, tom(cabelo, 0.1))
    k.ponto("frente", 3, 7, tom(cabelo, 0.15)), k.ponto("frente", 4, 7, tom(cabelo, 0.15))
    k.ponto("frente", 1, 5, mistura(pele, "#2A2020", 0.5)), k.ponto("frente", 1, 6, mistura(pele, "#2A2020", 0.3))
    # cabelo em pé: tufos que abrem para todo lado, com a ponta faiscando
    tufos = ((-4, 31, -4, 3, 5, -20, -26), (-1, 32, -4, 3, 6, -24, -4), (2, 31, -4, 3, 5, -18, 24), (-4, 31, -1, 3, 6, 0, -30), (-1, 32, -1, 3, 7, 0, 2), (2, 31, -1, 3, 6, 2, 30),
             (-4, 30, 2, 3, 5, 24, -28), (-1, 31, 2, 3, 6, 26, 0), (2, 30, 2, 3, 5, 24, 26))
    for i, (x, y, z, w, h, gx, gz) in enumerate(tufos):
        q = b.caixa("hat", (x + 0.5, y, z), (2, h, 2), f"tufo{i}", giro=(gx, 0, gz), pivo=(x + 1.5, y, z + 1)).pintar(cabelo, "cabelo")
        q.linha(0, amarelo, brilha=True), q.pintar(raio, "liso", "cima", brilha=True), q.linha(1, tom(amarelo, -0.45))
    # óculos: tira de couro, aros de cobre e lentes acesas
    q = b.caixa("hat", (-4, 27, -4), (8, 2, 8), "tira", inflar=0.35).pintar("#5A3A24", "couro")
    for x, nome in ((-4, "d"), (0.99, "e")):
        q = b.caixa("hat", (x, 26, -6), (3, 3, 2), f"oculo_{nome}", inflar=0.2).pintar(cobre, "metal")
        q.ponto("frente", 1, 1, lente, True), q.ponto("frente", 1, 0, "#D8FFFF", True), q.ponto("frente", 0, 1, "#D8FFFF", True), q.ponto("frente", 2, 1, tom(lente, -0.3), True), q.ponto("frente", 1, 2, tom(lente, -0.3), True)
    b.caixa("hat", (-1, 27, -6), (2, 1, 1), "ponte").pintar(cobre, "metal")
    # casaca: gola alta, botões de fusível e raios bordados
    c["corpo"].pintar("#E4DCC8", "linho")
    v = b.caixa("body", (-4, 12, -2), (8, 12, 4), "casaca", inflar=0.45).pintar(casaca, "pano")
    raioz = ["..y", ".y.", "yyy", ".y.", "y.."]
    v.desenho("frente", 0, 2, raioz, {"y": amarelo}), v.desenho("frente", 5, 5, raioz, {"y": amarelo}), v.desenho("tras", 1, 2, ["....y.", "...yy.", "..yy..", ".yyyy.", "..yy..", ".yy...", ".y...."], {"y": amarelo})
    for y in range(12):
        v.ponto("frente", 4, y, tom(casaca, -0.45))
        if y % 3 == 1:
            v.ponto("frente", 3, y, cobre)
    v.desenho("frente", 3, 0, ["__", "_."], {})
    q = b.caixa("body", (-4, 22, -3), (8, 3, 6), "gola", inflar=0.3).pintar(casaca, "pano", k=0.08).linha(0, amarelo)
    for x in range(2, 6):
        for y in range(3):
            q.ponto("frente", x, y, None)
        q.ponto("cima", x, 5, None), q.ponto("cima", x, 4, None)
    q.pintar(tom(casaca, -0.4), "liso", "cima", x0=1, x1=6, y0=1, y1=4)
    for x in range(1, 7):
        for y in range(1, 6):
            q.ponto("cima", x, y, None)
    # cinto de ferramentas
    f = b.caixa("body", (-5, 11, -3), (10, 2, 6), "cinto").pintar("#5A3A24", "couro").linha(0, tom("#5A3A24", 0.25))
    b.caixa("body", (-1, 11, -4), (2, 2, 1), "fivela").pintar(amarelo, "metal")
    b.caixa("body", (-5, 9, -4), (3, 3, 2), "bolsa").pintar("#7A5230", "couro").linha(0, cobre)
    q = b.caixa("body", (3, 8, -4), (1, 5, 1), "chave", giro=(0, 0, 10)).pintar(aco, "metal")
    b.caixa("body", (2, 7, -4), (3, 2, 1), "chave2", giro=(0, 0, 10)).pintar(aco, "metal").ponto("frente", 1, 1, None)
    # abas da casaca, que abanam
    for s in (-1, 1):
        o = b.osso(f"aba{s}", "body", (2.5 * s, 12, 2.5), (6, 0, 2 * s))
        q = b.caixa(o, (0 if s > 0 else -5, 2, 2), (5, 10, 1), f"aba{s}").pintar(casaca, "pano", k=-0.05)
        q.linha(-1, amarelo), q.linha(-2, tom(casaca, -0.35)), q.coluna("tras", 0 if s > 0 else 4, amarelo, 0, 9)
        for i in range(2):
            q.ponto("tras", 4 if s > 0 else 0, 9 - i, None), q.ponto("frente", 0 if s > 0 else 4, 9 - i, None)
        b.balanca(o, "x", 3, 0.07, s, passo=30)
    # mangas e luvas de cobre
    for s, osso, xx, x in ((-1, "right_arm", "bd", -8), (1, "left_arm", "be", 4)):
        c[xx].pintar(casaca, "pano").linha(1, amarelo, passo=2)
        q = b.caixa(osso, (x - 0.5, 11, -2.5), (5, 6, 5), f"luva{s}").pintar(cobre, "metal")
        q.linha(0, amarelo).linha(2, tom(cobre, -0.35)), q.linha(-1, tom(cobre, -0.3), passo=2)
        q.ponto("frente", 1, 3, zinabre), q.ponto("frente", 2, 3, zinabre), q.ponto("tras", 3, 4, zinabre), q.ponto("direita", 1, 4, zinabre), q.ponto("esquerda", 3, 3, zinabre)
        b.caixa(osso, (x + 0.5 if s < 0 else x + 0.5, 14, -4), (3, 2, 2), f"bobininha{s}").pintar(amarelo, "metal").linha(0, raio, "frente", brilha=True)
        b.caixa(osso, (x + 1, 9, -1), (2, 2, 2), f"ponta{s}").pintar(raio, "liso", brilha=True)
    # calça e botas de borracha
    for xx, osso, x in (("pd", "right_leg", -5), ("pe", "left_leg", 0)):
        c[xx].pintar("#3A3A44", "pano")
        q = b.caixa(osso, (x, 0, -3), (5, 6, 6), f"bota_{xx}").pintar("#22242C", "couro").linha(0, amarelo).linha(-1, "#4A4E5A")
        for y in (2, 4):
            q.ponto("frente", 2, y, cobre)
    # nas costas: a caixa das bobinas, o para-raios e o arco que pula de uma para a outra
    b.osso("costas_bobina", "body", (0, 18, 3))
    q = b.caixa("costas_bobina", (-4, 14, 3), (8, 8, 4), "caixa").pintar(cobre, "metal", k=-0.08).linha(0, amarelo).linha(-1, tom(cobre, -0.4))
    q.desenho("tras", 1, 2, ["aaaaaa", "abbyba", "abyyba", "aybbba", "aaaaaa"], {"a": tom(cobre, -0.4), "b": "#1E2430", "y": raio}, brilha="y")
    q.ponto("direita", 1, 5, zinabre), q.ponto("direita", 2, 6, zinabre), q.ponto("esquerda", 1, 6, zinabre), q.ponto("esquerda", 0, 5, zinabre)
    for s in (-1, 1):
        x = 2 if s > 0 else -4
        q = b.caixa("costas_bobina", (x, 22, 4), (2, 9, 2), f"torre{s}")
        for y in range(9):
            q.linha(y, amarelo if y % 2 else cobre, k=0.1)
        b.caixa("costas_bobina", (x - 1, 31, 3), (4, 2, 4), f"anel{s}").pintar(aco, "metal")
        b.caixa("costas_bobina", (x, 33, 4), (2, 2, 2), f"bola{s}").pintar(raio, "liso", brilha=True).pintar("#FFFFFF", "liso", "cima", brilha=True)
    for i, (y, linhas) in enumerate(((31, ["a......a", ".aa.aa..", "...a..aa", "........"]), (29, ["........", "a..aa...", ".aa..a.a", "......a."]))):
        o = b.osso(f"arco{i}", "costas_bobina", (0, y + 2, 5 + 0.2 * i))
        q = b.caixa(o, (-4, y, 5 + 0.2 * i), (8, 4, 0), f"arco{i}")
        for lado in ("frente", "tras"):
            q.desenho(lado, 0, 0, linhas, {"a": raio if i == 0 else lente}, brilha="a")
        b.balanca(o, "x", 40, 0.9 + 0.3 * i, i * 2), b.balanca(o, "z", 5, 1.3, i)
    # fios que ligam a caixa às luvas
    for s, osso in ((-1, "right_arm"), (1, "left_arm")):
        x = 7.5 if s > 0 else -8.5
        for i, (y, h, z) in enumerate(((17, 6, 2.2), (15, 3, 2.6))):
            b.caixa(osso, (x if s > 0 else x, y, z), (1, h, 1), f"fio{s}{i}").pintar("#1E2430", "couro").linha(1, amarelo)
    return b


def terreiro():
    """O velho do terreiro: roupa branca surrada, faixa preta de ponta gasta, chapéu de palha às costas, barba de milho e mãos enfaixadas. Não precisa de mais nada."""
    b = Boneco("terreiro")
    pele, barba = "#6E4329", "#E9E4D6"
    branco, terra, preto, palha, faixa_mao, rubro = "#F0E8D6", "#8A6242", "#1E1B1D", "#D9B364", "#E2D6BC", "#B23A2E"
    c = b.corpo()
    k = rosto(c["cabeca"], pele, olho="#2A1A10", sobrancelha=barba, idade=2)
    k.pintar(mistura(pele, barba, 0.25), "pele", ("tras",), y1=5)
    for x in (1, 2, 5, 6):  # sobrancelha cheia
        k.ponto("frente", x, 3, barba)
    k.ponto("frente", 0, 3, tom(barba, -0.1)), k.ponto("frente", 7, 3, tom(barba, -0.1))
    # bandana com nó e uma pena de galo enfiada
    q = b.caixa("hat", (-4, 29, -4), (8, 3, 8), "bandana", inflar=0.4).pintar(branco, "pano").linha(1, terra).linha(-1, tom(branco, -0.22))
    q.pintar(tom(branco, -0.05), "pano", "cima")
    for x in range(1, 7):
        for y in range(1, 7):
            q.ponto("cima", x, y, None)
    k.pintar(mistura(pele, barba, 0.12), "pele", "cima")
    b.caixa("hat", (-1, 29, 4), (2, 2, 2), "no").pintar(branco, "pano", k=-0.08)
    for s in (-1, 1):
        o = b.osso(f"ponta{s}", "hat", (s * 0.8, 30, 5.5), (18, 0, 16 * -s))
        q = b.caixa(o, (0 if s > 0 else -2, 23, 5), (2, 7, 1), f"ponta{s}").pintar(branco, "pano")
        q.linha(-1, terra), q.linha(-2, tom(branco, -0.25))
        b.balanca(o, "x", 4, 0.06, s, passo=20, vento=6)
    o = b.osso("pena", "hat", (4.6, 29, 1), (-26, 0, 14))
    q = b.caixa(o, (5, 29, -1), (0, 11, 4), "pena")
    for lado in ("direita", "esquerda"):
        q.pintar("#2E6B4A", "pena", lado), q.linha(0, "#1B3E5E", lado), q.linha(1, "#1F4E66", lado), q.linha(-1, rubro, lado)
        for x, y in ((0, 0), (3, 0), (0, 1), (0, 10), (3, 10), (3, 9), (0, 9)):
            q.ponto(lado, x if lado == "direita" else 3 - x, y, None)
        for y in range(1, 11):
            q.ponto(lado, 2 if lado == "direita" else 1, y, "#D9C27A")
    b.balanca(o, "z", 3, 0.08, vento=6)
    # barba e bigode de cabelo de milho
    for s in (-1, 1):
        q = b.caixa("head", (0 if s > 0 else -3, 24, -6), (3, 2, 2), f"bigode{s}", giro=(0, 0, 12 * s), pivo=(0, 25, -5)).pintar(barba, "cabelo")
        o = b.osso(f"fio{s}", "head", (3 * s, 24.5, -5), (0, 0, 6 * s))
        b.caixa(o, (2 if s > 0 else -3, 18, -5), (1, 6, 1), f"fio{s}").pintar(barba, "cabelo", k=0.05).linha(-1, tom(palha, -0.1))
        b.balanca(o, "z", 3, 0.05, s, vento=5)
    b.caixa("head", (-2, 21, -5), (4, 3, 2), "barba").pintar(barba, "cabelo")
    o = b.osso("barba_ponta", "head", (0, 21, -4))
    b.caixa(o, (-1, 16, -5), (2, 5, 2), "barba_ponta").pintar(barba, "cabelo", k=-0.04).linha(1, terra).linha(-1, tom(barba, -0.2))
    b.balanca(o, "x", 3, 0.05, passo=6)
    # kimono de saco alvejado, aberto no peito, com remendo e costura
    c["corpo"].pintar(pele, "pele")
    c["corpo"].desenho("frente", 2, 1, ["d..d", ".dd.", "....", "d..d", ".dd."], {"d": tom(pele, -0.18)})
    v = b.caixa("body", (-4, 12, -2), (8, 12, 4), "kimono", inflar=0.4).pintar(branco, "linho")
    v.desenho("frente", 0, 0, ["..t___t.", "..t___t.", "...t_t..", "...ttt..", "....tt..", "....tt.."], {"t": terra})
    v.linha(0, terra, "tras"), v.linha(0, terra, ("direita", "esquerda"))
    v.desenho("frente", 0, 8, ["aba", "bab", "aba"], {"a": tom(palha, -0.1), "b": tom(palha, -0.3)})
    v.pintar(tom(branco, -0.12), "linho", ("frente", "tras", "direita", "esquerda"), y0=11)
    v.desenho("tras", 2, 3, ["..rr", ".rrr", "rrr.", ".rrr", ".r.r"], {"r": rubro})  # um galo riscado nas costas
    # colar de sementes com um grão de milho
    q = b.caixa("body", (-4, 20, -3), (8, 5, 6), "colar", inflar=0.2)
    q.pintar("#000000", "liso")
    for lado in ("frente", "tras", "direita", "esquerda", "cima", "baixo"):
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                q.ponto(lado, x, y, None)
    for x, y in ((1, 0), (2, 1), (2, 2), (3, 3), (5, 2), (5, 1), (6, 0)):
        q.ponto("frente", x, y, terra if (x + y) % 2 else rubro)
    q.ponto("frente", 4, 3, palha), q.ponto("frente", 4, 4, tom(palha, 0.3))
    # faixa preta com as duas pontas gastas
    f = b.caixa("body", (-5, 11, -3), (10, 3, 6), "faixa").pintar(preto, "pano").linha(1, tom(preto, 0.14), passo=3)
    b.caixa("body", (-1, 11, -4), (3, 3, 1), "no_faixa").pintar(preto, "pano", k=0.1)
    for s in (0, 1):
        o = b.osso(f"faixa{s}", "body", (0.5, 11.5, -3.5), (0, 0, -9 if s else 12))
        q = b.caixa(o, (0 if s else -1, 4 - s, -4), (2, 7 + s, 1), f"faixa{s}").pintar(preto, "pano")
        q.linha(-1, "#8C7E6A", passo=2), q.linha(-2, "#5A5048", passo=2, fase=1), q.linha(-3, rubro if s else "#C9A86A")
        b.balanca(o, "x", 3, 0.06, s, passo=-24), b.balanca(o, "z", 2, 0.05, s)
    # calça dobrada e pé no chão, com tornozelo enfaixado
    for xx, osso, x in (("pd", "right_leg", -5), ("pe", "left_leg", 0)):
        c[xx].pintar(branco, "linho", y1=6).pintar(pele, "pele", y0=7)
        q = b.caixa(osso, (x, 5, -3), (5, 7, 6), f"calca_{xx}").pintar(branco, "linho")
        q.linha(-1, tom(branco, -0.18)), q.linha(-2, terra, passo=2)
        q.pintar(tom(terra, 0.1), "pano", "frente", x0=1, y0=2, x1=3, y1=4) if xx == "pe" else None
        for y in (8, 9, 10):
            c[xx].linha(y, faixa_mao, k=0.05 if y % 2 else -0.12)
        b.caixa(osso, (-4 if xx == "pd" else 1, 0, -3), (3, 1, 1), f"dedos_{xx}").pintar(pele, "pele")
    # braços: manga curta larga e mão enfaixada
    for xx, osso, x in (("bd", "right_arm", -9), ("be", "left_arm", 4)):
        c[xx].pintar(pele, "pele")
        for y in range(6, 12):
            c[xx].linha(y, faixa_mao, k=(0.05, -0.14)[y % 2])
        c[xx].pintar(pele, "pele", "baixo"), c[xx].linha(5, terra)
        q = b.caixa(osso, (x, 19, -3), (5, 6, 6), f"manga_{xx}").pintar(branco, "linho").linha(-1, terra).linha(-2, tom(branco, -0.2))
    # chapéu de palha pendurado às costas
    o = b.osso("costas_chapeu", "body", (0, 21, 3), (-76, 0, 0))
    for i, (w, d) in enumerate(((16, 10), (14, 14), (10, 16))):
        q = b.caixa(o, (-w / 2, 21, 3 - d / 2), (w, 1, d), f"aba{i}", inflar=0.01 * i).pintar(palha, "palha")
        q.linha(0, tom(palha, -0.3), passo=2)
    q = b.caixa(o, (-4, 22, -1), (8, 4, 8), "copa").pintar(palha, "palha")
    q.linha(-1, rubro), q.linha(-2, tom(rubro, -0.25))
    b.balanca("costas_chapeu", "x", 1.5, 0.05, passo=8)
    b.caixa("body", (-3, 23, -2), (1, 2, 4), "cordao_d", inflar=0.45).pintar(terra, "couro")
    b.caixa("body", (2, 23, -2), (1, 2, 4), "cordao_e", inflar=0.45).pintar(terra, "couro")
    return b


def granizo():
    """Escultor de gelo do fim do mundo: capuz de pele, óculos de fenda na testa, barba com pingentes e, nas costas, um bloco de gelo com uma pena presa dentro."""
    b = Boneco("granizo")
    pele, barba = "#B9805A", "#DCE8F0"
    casaco, forro, pelo, gelo, fundo, osso_, couro, coral = "#2F6F9E", "#1F4A70", "#F1EEE4", "#A6E4F5", "#5DB4DC", "#E6D9BC", "#6B4430", "#EE6A4C"
    c = b.corpo()
    k = rosto(c["cabeca"], pele, olho="#2E7FB0", sobrancelha=barba, bochecha="#D8705A", idade=1)
    for x in (1, 2, 5, 6):
        k.ponto("frente", x, 3, barba)
    # capuz com a beira de pele alta, em volta do rosto
    q = b.caixa("hat", (-4, 24, -4), (8, 8, 8), "capuz", inflar=0.55).pintar(casaco, "couro")
    q.linha(-1, tom(casaco, -0.25)), q.coluna("tras", 3, tom(casaco, -0.3), 0, 7), q.coluna("tras", 4, tom(casaco, -0.3), 0, 7)
    for x in range(8):
        for y in range(8):
            q.ponto("frente", x, y, None)
    for i, (x, y, w, h) in enumerate(((-5, 31, 10, 3), (-6, 24, 2, 8), (4, 24, 2, 8), (-4, 22, 8, 1))):
        q = b.caixa("hat", (x, y, -5), (w, h, 3), f"pelo{i}", inflar=0.1 * (i % 2)).pintar(pelo, "cabelo")
        q.linha(-1, tom(pelo, -0.16), passo=2)
    for i, (x, y, g) in enumerate(((-4, 33, -16), (-1, 33.6, 4), (2, 33, 20))):  # tufos espetados, como uma crista de geada
        b.caixa("hat", (x, y, -4), (2, 2 + i % 2, 2), f"tufo{i}", giro=(-10, 0, g)).pintar(pelo, "cabelo").linha(0, gelo)
    # óculos de osso com a fenda, levantados na testa
    q = b.caixa("hat", (-4, 29, -6), (8, 2, 1), "fenda", inflar=0.15).pintar(osso_, "madeira")
    q.linha(0, tom(osso_, 0.2), "frente")
    for x in (1, 2, 5, 6):
        q.ponto("frente", x, 1, "#2B2320")
    # barba em três pontas, cada uma com um pingente de gelo aceso
    q = b.caixa("head", (-4, 23, -5), (8, 3, 2), "barba").pintar(barba, "cabelo")
    q.ponto("frente", 3, 0, tom("#8A4A3A", -0.1)), q.ponto("frente", 4, 0, tom("#8A4A3A", -0.1))
    for i, (x, h) in enumerate(((-3.5, 4), (-1, 6), (1.5, 4))):
        o = b.osso(f"ponta{i}", "head", (x + 1, 23, -4.5), (0, 0, (8, 0, -8)[i]))
        b.caixa(o, (x, 23 - h, -5.5), (2, h, 2), f"ponta{i}").pintar(barba, "cabelo", k=-0.04 * i).linha(-1, tom(gelo, 0.2))
        q = b.caixa(o, (x + 0.5, 21 - h, -5), (1, 2, 1), f"pingente{i}").pintar(gelo, "liso", brilha=True).linha(-1, "#FFFFFF", brilha=True)
        b.balanca(o, "x", 3, 0.05, i, passo=6)
    # casaco comprido, com a barra bordada de galos e geada
    c["corpo"].pintar(casaco, "couro")
    v = b.caixa("body", (-4, 12, -2), (8, 12, 4), "casaco", inflar=0.6).pintar(casaco, "couro")
    v.coluna("frente", 3, pelo, 0, 11), v.coluna("frente", 4, tom(pelo, -0.12), 0, 11)
    v.desenho("tras", 1, 2, ["..gg..", "g.gg.g", ".gggg.", "gggggg", ".gggg.", "g.gg.g", "..gg.."], {"g": gelo})
    for y in (2, 5, 8):
        v.ponto("frente", 2, y, osso_), v.ponto("frente", 5, y, osso_)
    q = b.caixa("body", (-5, 5, -3), (10, 7, 6), "saia", inflar=0.35).pintar(casaco, "couro", k=-0.04)
    q.linha(3, coral), q.linha(4, forro)
    for lado in ("frente", "tras", "direita", "esquerda"):
        for x in range(q.medida(lado)[0]):
            q.ponto(lado, x, 4, coral if x % 3 == 0 else gelo if x % 3 == 1 else forro)
    q.linha(-1, pelo), q.linha(-2, tom(pelo, -0.1))
    f = b.caixa("body", (-5, 11, -3), (10, 2, 6), "cinto", inflar=0.5).pintar(couro, "couro")
    f.ponto("frente", 4, 0, osso_), f.ponto("frente", 5, 0, osso_), f.ponto("frente", 4, 1, osso_), f.ponto("frente", 5, 1, osso_)
    # as ferramentas de esculpir: formão de um lado, martelinho do outro
    b.caixa("body", (-6, 7, -3), (1, 4, 1), "formao_cabo", giro=(0, 0, -6)).pintar(couro, "madeira")
    b.caixa("body", (-6.5, 4, -3), (2, 3, 1), "formao", giro=(0, 0, -6)).pintar("#9FB3C4", "metal")
    b.caixa("body", (5.5, 5, -1), (1, 6, 1), "martelo_cabo", giro=(0, 0, 6)).pintar(couro, "madeira")
    b.caixa("body", (5, 10, -2.5), (2, 2, 4), "martelo", giro=(0, 0, 6)).pintar("#9FB3C4", "metal")
    # mangas largas de punho peludo e luvas
    for xx, osso, x in (("bd", "right_arm", -9), ("be", "left_arm", 4)):
        c[xx].pintar(casaco, "couro").pintar(couro, "couro", y0=9)
        q = b.caixa(osso, (x, 15, -3), (5, 10, 6), f"manga_{xx}").pintar(casaco, "couro")
        q.linha(2, coral), q.linha(3, gelo, passo=2)
        b.caixa(osso, (x, 13, -3), (5, 2, 6), f"punho_{xx}", inflar=0.35).pintar(pelo, "cabelo")
        b.caixa(osso, (x + 0.5, 11, -2), (4, 3, 4), f"luva_{xx}", inflar=0.2).pintar(couro, "couro")
    # calça grossa e bota de pele, com a sola de garra para o gelo
    for xx, osso, x in (("pd", "right_leg", -5), ("pe", "left_leg", 0)):
        c[xx].pintar(forro, "pano")
        b.caixa(osso, (x, 0, -3), (5, 5, 6), f"bota_{xx}").pintar(osso_, "couro").linha(-1, "#5A6A78")
        b.caixa(osso, (x, 5, -3), (5, 2, 6), f"cano_{xx}", inflar=0.3).pintar(pelo, "cabelo")
        for i in range(2):
            b.caixa(osso, (x + 0.5 + 2.5 * i, 0, -4), (1, 1, 1), f"garra_{xx}{i}").pintar("#9FB3C4", "metal")
    # nas costas: o bloco de gelo amarrado, com a pena vermelha dentro
    o = b.osso("costas_gelo", "body", (0, 18, 3), (4, 0, 0))
    b.caixa(o, (-1, 14, 6), (2, 8, 1), "pena").pintar(coral, "pena").linha(0, "#FFC24A").coluna("tras", 0, "#FFE3A0", 1, 7)
    q = b.caixa(o, (-5, 12, 3.5), (10, 11, 7), "bloco").pintar(gelo, "liso")
    for lado in ("frente", "tras", "direita", "esquerda", "cima"):
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                beira = x in (0, w - 1) or y in (0, h - 1)
                risco = (x + y) % 7 == 0
                q.ponto(lado, x, y, tom(gelo, 0.45) if beira else tom(gelo, 0.25) if risco else mistura(gelo, fundo, 0.25 + 0.5 * y / h), brilha=beira)
    for x, y, L in ((3, 2, 7),):  # a janela limpa: a pena aparece inteira
        for a in range(4):
            for j in range(L):
                q.ponto("tras", x + a, y + j, mistura(fundo, "#1E5C86", 0.5))
        q.desenho("tras", x, y, [".cc.", ".cc.", "cccc", "cyyc", "cyyc", ".yy.", "..y."], {"c": coral, "y": "#FFC24A"}, brilha="y")
    for x in (-3.5, 2.5):
        b.caixa(o, (x, 11.5, 3), (1, 12, 8), f"corda{x}").pintar(couro, "couro")
    return b


def penumbra():
    """Titereira do teatro de sombras: chapéu de lua minguante, vestido de céu estrelado, uma lanterna acesa às costas e um galinho de sombra em cada vareta."""
    b = Boneco("penumbra")
    pele, cabelo = "#8A5A48", "#1B1626"
    noite, ameixa, lua, papel, breu, rosa = "#2B2350", "#5A3A86", "#F4E3A8", "#FFD98A", "#14101E", "#D86FA8"
    c = b.corpo(tronco=(7, 12, 4), braco=(3, 13, 3), perna=(3, 13, 3))
    k = rosto(c["cabeca"], pele, olho="#B58AE8", sobrancelha=cabelo, boca="#8E3A58", bochecha="#A8605E", moca=True)
    k.pintar(cabelo, "cabelo", ("cima", "tras")), k.pintar(cabelo, "cabelo", ("direita", "esquerda"), y1=6), k.pintar(cabelo, "cabelo", "frente", y1=1)
    for y in range(2, 8):  # metade do rosto na sombra do cabelo
        k.ponto("frente", 0, y, cabelo), k.ponto("frente", 7, y, cabelo)
    k.ponto("frente", 1, 2, cabelo), k.ponto("frente", 2, 2, cabelo), k.ponto("frente", 1, 3, cabelo)
    k.ponto("frente", 6, 6, lua)
    # cabelo comprido e liso, com contas de prata, que balança inteiro
    o = b.osso("cabelo_costas", "head", (0, 30, 4))
    q = b.caixa(o, (-4.5, 15, 3), (9, 17, 2), "cabelo_costas").pintar(cabelo, "cabelo")
    for x, y in ((1, 5), (4, 9), (7, 6), (2, 12), (6, 13), (4, 3)):
        q.ponto("tras", x, y, lua, True)
    q.franja("tras", sorte=7, maximo=3)
    b.balanca(o, "x", 3, 0.05, passo=10, vento=5)
    for s in (-1, 1):
        o = b.osso(f"mecha{s}", "head", (4.5 * s, 30, -2))
        q = b.caixa(o, (4 if s > 0 else -5, 17, -3), (1, 14, 3), f"mecha{s}").pintar(cabelo, "cabelo", k=0.04).linha(-1, ameixa)
        q.linha(9, lua)
        b.balanca(o, "z", 3, 0.05, s, vento=4)
    # chapéu: copa baixa e a lua minguante em pé, acesa por dentro
    q = b.caixa("hat", (-6, 32, -6), (12, 1, 12), "aba").pintar(noite, "pano")
    q.linha(0, lua, passo=2)
    for x, y in ((2, 3), (9, 2), (10, 8), (3, 10), (6, 11)):
        q.ponto("cima", x, y, lua, True)
    b.caixa("hat", (-4, 33, -4), (8, 2, 8), "copa").pintar(noite, "pano", k=0.05).linha(-1, ameixa)
    o = b.osso("lua", "hat", (0, 35, 0), (0, 0, -14))
    for i, (x, y, w, h) in enumerate(((-3, 34, 6, 2), (-5, 35, 3, 3), (-6, 37, 3, 5), (-5, 41, 3, 3), (-3, 43, 4, 2), (2, 35, 2, 2), (0, 44, 2, 1), (3, 36.5, 1, 1))):
        q = b.caixa(o, (x, y, -1), (w, h, 2), f"lua{i}", inflar=0.01 * i).pintar(lua, "pedra", brilha=True)
        if i in (1, 2, 3):
            q.ponto("frente", 1, 1, tom(lua, -0.18), True), q.ponto("tras", 1, 1, tom(lua, -0.18), True)
    e = b.osso("estrela", o, (1.5, 42, 0))  # a estrela pendurada na ponta da lua
    b.caixa(e, (1, 39, -0.5), (1, 3, 0), "fio").pintar(lua, "liso")
    b.caixa(e, (0.5, 37, -1), (2, 2, 1), "estrela", giro=(0, 0, 45)).pintar("#FFFFFF", "liso", brilha=True)
    b.balanca(e, "z", 14, 0.08, vento=12), b.balanca(o, "z", 2, 0.05)
    # vestido: corpete ameixa e a saia em três degraus, do lusco-fusco à noite
    c["corpo"].pintar(noite, "pano")
    v = b.caixa("body", (-4, 12, -2), (8, 12, 4), "corpete", inflar=0.35).pintar(ameixa, "pano")
    v.desenho("frente", 2, 1, ["l..l", ".ll.", ".ll.", "l..l"], {"l": lua}), v.coluna("frente", 3, tom(ameixa, -0.3), 5, 11), v.coluna("frente", 4, tom(ameixa, -0.3), 5, 11)
    v.linha(0, breu)
    for i, (y, w, d, cor) in enumerate(((9, 9, 6, ameixa), (5, 11, 8, mistura(ameixa, noite, 0.6)), (1, 12, 9, noite))):
        q = b.caixa("body", (-w / 2, y, -d / 2), (w, 4 if i else 3, d), f"saia{i}").pintar(cor, "pano")
        q.linha(-1, tom(cor, 0.25), passo=2), q.pintar(breu, "liso", "baixo")
        r = q.r
        for lado in ("frente", "tras", "direita", "esquerda"):
            L, h = q.medida(lado)
            for _ in range(2 + i):
                q.ponto(lado, r.randrange(L), r.randrange(h - 1), lua, True)
    f = b.caixa("body", (-5, 11, -3), (10, 2, 6), "faixa").pintar(breu, "pano").linha(0, rosa, passo=3)
    for xx, osso, x in (("pd", "right_leg", -4), ("pe", "left_leg", 0)):
        c[xx].pintar(breu, "pano")
        b.caixa(osso, (x, 0, -3), (4, 2, 5), f"sapato_{xx}").pintar(noite, "couro").linha(0, lua, passo=2)
    # mangas que terminam em ponta, como asa de morcego, e a vareta com o galinho de sombra
    for s, osso, xx, x in ((-1, "right_arm", "bd", -8), (1, "left_arm", "be", 4)):
        c[xx].pintar(noite, "pano", y1=8).pintar(pele, "pele", y0=9)
        q = b.caixa(osso, (x, 18, -2), (4, 6, 4), f"manga{s}", inflar=0.35).pintar(ameixa, "pano").linha(-1, lua, passo=2)
        o = b.osso(f"asa{s}", osso, (6 * s, 18, 1.5), (14, 0, 0))
        q = b.caixa(o, (6 * s, 8, -1), (0, 10, 6), f"asa{s}")
        for lado in ("direita", "esquerda"):
            q.pintar(ameixa, "pano", lado), q.linha(0, lua, lado)
            for xq in range(6):
                fim = (10, 8, 9, 7, 8, 5)[xq if lado == "esquerda" else xq]
                for y in range(fim, 10):
                    q.ponto(lado, xq if lado == "esquerda" else 5 - xq, y, None)
        b.balanca(o, "x", 4, 0.07, s, passo=10, vento=6)
        # a vareta sai da mão para cima; o galinho é um recorte preto com o olho aceso
        v = b.osso(f"vareta{s}", osso, (6 * s, 11, -2), (30, 0, -24 * s))
        b.caixa(v, (5.5 * s - 0.5, 8, -2.5), (1, 9, 1), f"vareta{s}").pintar("#B98A4E", "madeira")
        g = b.osso(f"galinho{s}", v, (5.5 * s, 17, -2), (-22, 0, 20 * s))
        q = b.caixa(g, (5.5 * s - 4, 16, -2), (8, 8, 0), f"galinho{s}")
        figura = ["..rr....", ".nnn....", "ynon...n", ".nnn..nn", ".nnnnnnn", "..nnnnn.", "...nnn..", "...n.n.."]
        for lado in ("frente", "tras"):
            q.desenho(lado, 0, 0, figura if (lado == "frente") == (s < 0) else [l[::-1] for l in figura], {"n": breu, "r": rosa, "y": lua, "o": papel}, brilha="oy")
        b.balanca(g, "z", 10, 0.12, s * 1.2, passo=8)
    # nas costas: a lanterna de papel que faz as sombras
    o = b.osso("costas_lanterna", "body", (0, 20, 3))
    b.caixa(o, (-3, 22, 6), (6, 1, 5), "tampa").pintar(breu, "madeira"), b.caixa(o, (-3, 13, 6), (6, 1, 5), "fundo").pintar(breu, "madeira")
    q = b.caixa(o, (-2.5, 14, 6.5), (5, 8, 4), "papel").pintar(papel, "liso", brilha=True)
    q.desenho("tras", 0, 1, ["..n..", ".nn.n", "nonnn", ".nnn.", "..n..", ".n.n."], {"n": breu, "o": papel}, brilha="o")
    for lado in ("direita", "esquerda"):
        q.desenho(lado, 0, 2, [".n..", "nnnn", ".nn.", ".n.n"], {"n": breu})
    for x in (-3, 2):
        for z in (6, 10):
            b.caixa(o, (x, 14, z), (1, 8, 1), f"quina{x}{z}").pintar(breu, "madeira")
    b.caixa(o, (-1, 23, 4), (2, 1, 5), "alca").pintar("#B98A4E", "madeira")
    b.balanca(o, "x", 2, 0.05, passo=6)
    return b


MESTRES = {f.__name__: f for f in (braseiro, mare, verdejar, cascalho, ventania, faisca, terreiro, granizo, penumbra)}

if __name__ == "__main__":
    a = sys.argv[1:]
    pasta = None
    if "--ver" in a:
        i = a.index("--ver")
        pasta = Path(a[i + 1])
        del a[i:i + 2]
    for nome in a or MESTRES:
        b = MESTRES[nome]().salvar()
        if pasta:
            b.ver(pasta / f"{nome}.png")
        print(nome, sum(len(o["cubes"]) for o in b.ossos.values()), "caixas")

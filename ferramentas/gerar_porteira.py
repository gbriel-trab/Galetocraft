"""A porteira de corrida: dois mastros enrolados de pano, a travessa com o pano que balança, a medalha do número e a faixa da largada.

    python3 ferramentas/gerar_porteira.py                 grava tudo
    python3 ferramentas/gerar_porteira.py --ver FOLHA.png só desenha a folha de conferência

No mundo ela é um bloco só, a chapa de pisar no meio (models/block/porteira). O arco é desenho, sem corpo: ninguém bate no mastro, e o
chão pode ser torto. Quem o desenha é client/corrida/PorteiraRenderer.java, com o modelo gente/corrida/porteira.geo.json daqui. O que tem
{@code tinta} no nome é pintado em tons de cinza e o jogo tinge com a cor que a pessoa escolheu. Se mudar o vão, a altura da medalha ou o
comprimento da estaca, mude lá também (CorridaTest confere).
"""
import json
import math
import sys

import numpy as np
from PIL import Image

import render_geo
from gente import RECURSOS, Boneco, rgb, tom
from gerar_bancas import LATAO
from gerar_postos import CLARA, CORDA, CREME, ESCURA, MADEIRA
from itens import Item
from moveis import Movel, faces_do_bloco

# meio vão entre os mastros, onde começa a travessa, até onde o pano desce, e o meio e o raio da medalha
VAO, TRAVESSA, PANO, MEDALHA, RAIO = 32, 98, 80, 91, 11
ALTO = TRAVESSA + 8 # até onde vai a madeira dos mastros, sem a ponta de latão
PRETO, BRANCO, CHAMA = "#26201E", "#F2ECDC", "#FFC861"


def cinza(k):
    v = int(255 * max(0, min(1, k)))
    return (v, v, v)


def pano_de_cinza(q, lados, desenho):
    """Pinta as faces com {@code desenho(x, y, w, h)}: um claro de 0 a 1, ou None para furo."""
    for lado in lados:
        w, h = q.medida(lado)
        for x in range(w):
            for y in range(h):
                k = desenho(x, y, w, h)
                q.ponto(lado, x, y, None if k is None else cinza(k + q.r.uniform(-0.02, 0.02)))


def disco(q, lado, raio, cor, cx, cy):
    w, h = q.medida(lado)
    for x in range(w):
        for y in range(h):
            if math.hypot(x + 0.5 - cx, y + 0.5 - cy) <= raio:
                q.ponto(lado, x, y, tom(cor, q.r.uniform(-0.03, 0.03)))


def porteira():
    k = Boneco("porteira", 128)
    for osso in ("mastros", "tinta_mastros", "travessa", "medalha", "largada", "crista", "lampiao", "estaca"):
        k.osso(osso)
    # os mastros, em dois pedaços cada um, com a ponta de latão
    baixo = cima = ponta = None
    for s, x in ((-1, -VAO - 4), (1, VAO)):
        baixo = k.caixa("mastros", (x, 0, -2), (4, 48, 4), f"baixo{s}", igual=baixo) if baixo else k.caixa("mastros", (x, 0, -2), (4, 48, 4), f"baixo{s}").pintar(MADEIRA, "madeira")
        cima = k.caixa("mastros", (x, 48, -2), (4, ALTO - 48, 4), f"cima{s}", igual=cima) if cima else k.caixa("mastros", (x, 48, -2), (4, ALTO - 48, 4), f"cima{s}").pintar(MADEIRA, "madeira", k=0.04)
        ponta = k.caixa("mastros", (x, ALTO, -2), (4, 4, 4), f"ponta{s}", 0.5, igual=ponta) if ponta else k.caixa("mastros", (x, ALTO, -2), (4, 4, 4), f"ponta{s}", 0.5).pintar(LATAO, "metal", k=0.08)
    # o pé: um calço de corda em volta
    pe = None
    for s, x in ((-1, -VAO - 4), (1, VAO)):
        pe = k.caixa("mastros", (x, 0, -2), (4, 5, 4), f"pe{s}", 0.7, igual=pe) if pe else k.caixa("mastros", (x, 0, -2), (4, 5, 4), f"pe{s}", 0.7).pintar(CORDA, "palha")
    # as voltas de pano, da cor escolhida
    volta = None
    for s, x in ((-1, -VAO - 4), (1, VAO)):
        for i, y in enumerate((9, 26, 43, 60, 77)):
            nome = f"volta{s}_{i}"
            if volta is None:
                volta = k.caixa("tinta_mastros", (x, y, -2), (4, 9, 4), nome, 0.35)
                pano_de_cinza(volta, ("direita", "frente", "esquerda", "tras", "cima", "baixo"), lambda x, y, w, h: 1.0 if (x + y) % 4 == 0 and h > 4 else 0.86 - 0.02 * y)
            else:
                k.caixa("tinta_mastros", (x, y, -2), (4, 9, 4), nome, 0.35, igual=volta)
    # a travessa e as duas mãos-francesas, amarradas com corda
    trave = k.caixa("travessa", (-VAO - 6, TRAVESSA, -1.5), (38, 4, 3), "trave0").pintar(CLARA, "madeira")
    k.caixa("travessa", (0, TRAVESSA, -1.5), (38, 4, 3), "trave1", igual=trave, espelho=True)
    no = None
    for i, x in enumerate((-VAO - 4, VAO)):
        no = k.caixa("travessa", (x, TRAVESSA - 1, -2), (4, 6, 4), f"no{i}", 0.6, igual=no) if no else k.caixa("travessa", (x, TRAVESSA - 1, -2), (4, 6, 4), f"no{i}", 0.6).pintar(CORDA, "palha")
    # o pano: quatro bandeirolas largas, duas de cada lado da medalha, cada uma no seu vento
    for i, (x, w) in enumerate(((-32, 10), (-22, 10), (12, 10), (22, 10))):
        k.osso(f"tinta_pano{i}", pivo=(x + w / 2, TRAVESSA, 0))
        q = k.caixa(f"tinta_pano{i}", (x, PANO, 0), (w, TRAVESSA - PANO, 0), f"pano{i}")
        fora = i in (0, 3)

        def bandeirola(x, y, w, h):
            bico = h - 1 - abs(x + 0.5 - w / 2) * 1.1 # termina em bico
            if y > bico:
                return None
            if y > bico - 3:
                return 1.0
            return (0.70 if (x // 5 + y // 5) % 2 else 0.84) if fora else (0.84 if (x // 5 + y // 5) % 2 else 0.70)
        pano_de_cinza(q, ("frente",), bandeirola)
        k.balanca(f"tinta_pano{i}", "x", 5, 0.09, i * 1.3, vento=9)
    # as flâmulas do alto dos mastros
    for i, x in enumerate((-VAO - 2, VAO + 2)):
        k.osso(f"tinta_flamula{i}", pivo=(x, ALTO, 0))
        q = k.caixa(f"tinta_flamula{i}", (x if x > 0 else x - 14, ALTO - 6, 0), (14, 7, 0), f"flamula{i}")

        # larga no mastro e fina na ponta de fora (a coluna 0 da frente é o menor x)
        pano_de_cinza(q, ("frente",), lambda px, y, w, h, vira=x < 0: (lambda d: None if abs(y - 3) > 3.4 - d * 0.24 else 1.0 if abs(y - 3) < 1 else 0.82)(w - 1 - px if vira else px))
        k.balanca(f"tinta_flamula{i}", "y", 14, 0.13, i * 2.1, vento=16)
    # a medalha do número, igual dos dois lados
    for i, (l, a) in enumerate(((22, 10), (18, 16), (12, 20), (6, 22))):
        k.caixa("medalha", (-l / 2, MEDALHA - a / 2, -1), (l, a, 2), f"aro{i}", 0.02 * (4 - i)).pintar(LATAO, "metal")
    q = k.caixa("medalha", (-RAIO, MEDALHA - RAIO, -1.25), (2 * RAIO, 2 * RAIO, 0), "cara")
    disco(q, "frente", RAIO, tom(LATAO, 0.18), RAIO, RAIO), disco(q, "frente", RAIO - 1.4, tom(CREME, 0.1), RAIO, RAIO), disco(q, "tras", RAIO, tom(LATAO, 0.18), RAIO, RAIO)
    k.caixa("medalha", (-RAIO, MEDALHA - RAIO, 1.25), (2 * RAIO, 2 * RAIO, 0), "costas", igual=q)
    # a crista em cima da travessa (na largada o jogo a sobe para cima da faixa)
    for i, (x, h) in enumerate(((-6, 4), (-2, 6), (2, 4))):
        k.caixa("crista", (x, TRAVESSA + 4, -1), (4, h, 2), f"dente{i}", -0.02 * i).pintar("#C8342C", "liso")
        k.caixa("crista", (x + 1, TRAVESSA + 4 + h, -1), (2, 1, 2), f"bico{i}", -0.02 * i).pintar("#C8342C", "liso", k=0.08)
    # a faixa quadriculada, só na largada
    for i in range(2):
        q = k.caixa("largada", (-32 + 32 * i, TRAVESSA + 4, -0.5), (32, 6, 1), f"largada{i}")
        for lado in ("direita", "frente", "esquerda", "tras", "cima", "baixo"):
            w, h = q.medida(lado)
            for x in range(w):
                for y in range(h):
                    q.ponto(lado, x, y, tom(PRETO if (x // 3 + y // 3 + i) % 2 else BRANCO, q.r.uniform(-0.03, 0.03)))
    # os dois lampiões da próxima porteira
    vidro = None
    for i, x in enumerate((-VAO - 4, VAO)):
        if vidro is None:
            vidro = k.caixa("lampiao", (x, 63, -6.4), (4, 5, 4), f"vidro{i}").pintar(CHAMA, "liso", brilha=True)
            for lado in ("direita", "frente", "esquerda", "tras"):
                for y in range(5):
                    vidro.ponto(lado, 0, y, tom(ESCURA, -0.1)), vidro.ponto(lado, 3, y, tom(ESCURA, -0.1))
            tampa = k.caixa("lampiao", (x, 68, -6.4), (4, 1, 4), f"tampa{i}", 0.4).pintar(ESCURA, "metal")
        else:
            k.caixa("lampiao", (x, 63, -6.4), (4, 5, 4), f"vidro{i}", igual=vidro), k.caixa("lampiao", (x, 68, -6.4), (4, 1, 4), f"tampa{i}", 0.4, igual=tampa)
    # um metro a mais de mastro, para o lado em que o chão é mais baixo
    k.caixa("estaca", (-2, -16, -2), (4, 16, 4), "estaca").pintar(MADEIRA, "madeira", k=-0.06)
    return k


def chapa():
    """A chapa de pisar: oito lados, com o aro de latão."""
    m = Movel("porteira")
    for i, (l, a) in enumerate(((14, 8), (12, 12), (8, 14))):
        q = m.peca((-l / 2, 0, -a / 2), (l, 1, a), f"aro{i}", -0.01 * i).pintar(LATAO, "metal")
    q = m.peca((-6, 1.02, -6), (12, 0, 12), "tampo")
    w, h = q.medida("cima")
    for x in range(w):
        for y in range(h):
            r = math.hypot(x + 0.5 - 6, y + 0.5 - 6)
            if r <= 5.6:
                q.ponto("cima", x, y, tom(ESCURA, -0.1) if r > 4.9 else tom(CREME, 0.05 if (x + y) % 2 else -0.02))
    return m


def seta_da_tela():
    """A seta de quem corre, por cima do jogo: clara, para o jogo tingir, com beirada escura para se ler em qualquer chão. 20 x 20."""
    linhas = ["....................",
              ".........##.........",
              "........####........",
              ".......######.......",
              "......########......",
              ".....##########.....",
              "....############....",
              "...##############...",
              "..################..",
              "..################..",
              "......########......",
              "......########......",
              "......########......",
              "......########......",
              "......########......",
              "......########......",
              ".....##########.....",
              ".....####..####.....",
              ".....##......##.....",
              "...................."]
    dentro = np.array([[c == "#" for c in l] for l in linhas])
    im = np.zeros((20, 20, 4), np.uint8)
    for y in range(20):
        for x in range(20):
            if dentro[y, x]:
                beira = any(not dentro[y + b, x + a] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                im[y, x] = (38, 22, 12, 255) if beira else (255, 255, 255, 255) if x < 10 else (218, 214, 206, 255)
    return Image.fromarray(im, "RGBA")


def item():
    """No inventário: a porteira de largada vista de frente."""
    i = Item("porteira_de_corrida")
    i.cano([(5, 30), (5, 4)], 1.5, MADEIRA, "madeira"), i.cano([(27, 30), (27, 4)], 1.5, MADEIRA, "madeira")
    for y in (26, 20, 14):
        i.placa([(3, y), (7, y - 1.6), (7, y + 1.4), (3, y + 3)], "#C8362E", "pano"), i.placa([(25, y), (29, y - 1.6), (29, y + 1.4), (25, y + 3)], "#C8362E", "pano")
    i.placa([(6, 9), (12, 9), (12, 14), (9, 17), (6, 14)], "#C8362E", "pano"), i.placa([(20, 9), (26, 9), (26, 14), (23, 17), (20, 14)], "#C8362E", "pano")
    i.cano([(2.5, 7.5), (29.5, 7.5)], 1.7, CLARA, "madeira")
    i.placa([(6, 2), (26, 2), (26, 6), (6, 6)], BRANCO, "liso")
    for x in range(10):
        for y in range(2):
            if (x + y) % 2:
                i.desenho(6 + 2 * x, 2 + 2 * y, ("pp", "pp"), {"p": PRETO})
    i.bola(16, 12, 5, 5, LATAO, "metal"), i.bola(16, 12, 3.7, 3.7, CREME, "liso", borda=False)
    i.desenho(15, 9, (".t", "tt", ".t", ".t", ".t", ".t"), {"t": PRETO})
    i.bola(5, 3.5, 1.8, 1.8, LATAO, "metal"), i.bola(27, 3.5, 1.8, 1.8, LATAO, "metal")
    return i


def _escrever(onde, dado):
    onde.parent.mkdir(parents=True, exist_ok=True)
    onde.write_text(json.dumps(dado, ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")


def seta():
    """A seta da chapa, que o jogo gira para a porteira seguinte: 16 x 16, a ponta para cima."""
    im = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            d = abs(x + 0.5 - 8)
            if 2 <= y < 9 and d <= (y - 1) * 0.8 or 9 <= y < 14 and d <= 2:
                im.putpixel((x, y), (*rgb(PRETO), 255))
    return im


def gravar():
    porteira().salvar("corrida")
    chapa().salvar_bloco("porteira")
    _escrever(RECURSOS / "blockstates/porteira_de_corrida.json", {"variants": {"": {"model": "galetocraft:block/porteira/porteira"}}})
    seta().save(RECURSOS / "textures/entity/corrida/seta.png", optimize=True)
    seta_da_tela().save(RECURSOS / "textures/entity/corrida/seta_clara.png", optimize=True)
    item().salvar()


CORES = {"vermelho": (176, 46, 38), "anil": (60, 68, 170), "limao": (128, 199, 31), "amarelo": (254, 216, 61)}


def tingida(k, cor, so_se):
    """A foto como o jogo desenha: o que é tinta sai na cor, e só aparecem os ossos que {@code so_se(nome)} deixa."""
    import copy
    b = copy.copy(k)
    b.ossos = {n: dict(o) for n, o in k.ossos.items() if so_se(n)}
    b.img = k.img.copy()
    px = b.img.load()
    for nome, c in k.caixas.items():
        if nome.startswith(("volta", "pano", "flamula")):
            for lado in ("direita", "frente", "esquerda", "tras", "cima", "baixo"):
                x0, y0, w, h = c.face(lado)
                for x in range(w):
                    for y in range(h):
                        p = px[x0 + x, y0 + y]
                        if p[3] and p[0] == p[1] == p[2]:
                            px[x0 + x, y0 + y] = tuple(p[0] * v // 255 for v in cor) + (255,)
    b._finas = lambda: None
    k._finas()
    return b


def ver(saida):
    k = porteira()
    k._finas()
    vento = {"tinta_pano0": {"rotation": [7, 0, 0]}, "tinta_pano1": {"rotation": [-4, 0, 0]}, "tinta_pano2": {"rotation": [9, 0, 0]}, "tinta_pano3": {"rotation": [-6, 0, 0]},
             "tinta_flamula0": {"rotation": [0, 18, 0]}, "tinta_flamula1": {"rotation": [0, -24, 0]}}
    largada = tingida(k, CORES["vermelho"], lambda n: n not in ("estaca", "lampiao"))
    outra = tingida(k, CORES["anil"], lambda n: n not in ("largada", "estaca"))
    largada.ossos["crista"]["cubes"] = [{**c, "origin": [c["origin"][0], c["origin"][1] + 6, c["origin"][2]]} for c in largada.ossos["crista"]["cubes"]]
    ims = [largada.vista(0, 0, 5, vento), outra.vista(35, -12, 5, vento), outra.vista(180, 0, 5, vento), outra.vista(90, 0, 5, vento)]
    m = chapa()
    faces, tex = faces_do_bloco(m.bloco("x"), m.lado), np.asarray(m.img).astype(np.float32)
    ims += [render_geo.desenhar(faces, tex, 28, -40, 12, (150, 176, 140)), seta().resize((160, 160), Image.NEAREST).convert("RGB")]
    ic = Image.new("RGB", (260, 260), (139, 139, 139))
    q = item().imagem()
    ic.paste(q.resize((256, 256), Image.NEAREST), (2, 2), q.resize((256, 256), Image.NEAREST))
    ims.append(ic)
    f = Image.new("RGB", (sum(i.width for i in ims[:4]), max(i.height for i in ims[:4]) + 300), (150, 176, 140))
    x = 0
    for i in ims[:4]:
        f.paste(i, (x, 0))
        x += i.width
    x = 0
    for i in ims[4:]:
        f.paste(i, (x, f.height - 290))
        x += i.width + 20
    f.save(saida)
    print(saida, f.size)


if __name__ == "__main__":
    ver(sys.argv[sys.argv.index("--ver") + 1]) if "--ver" in sys.argv else gravar()

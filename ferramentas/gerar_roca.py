"""O ninho do mato (cheio e vazio) e o pé de milho em cada idade: texturas, modelos e blockstates.

O ninho usa as peças de arte_blocos.py (medidas em pixels, 16 = um bloco). O milho é desenhado por conta, sem sorteio: o talo
sobe, as folhas abrem dos dois lados, e nas últimas idades vêm as espigas e o pendão. O pé passa da altura de um bloco, por isso a
folha de desenho tem 32 x 32.

Uso: python3 ferramentas/gerar_roca.py
"""
import math

from PIL import Image

from arte_blocos import ATIVOS, CORES, Folha, Modelo, Tela, aplicar, giro, gravar, gravar_folhas, gravar_json, tufo, vezes

CORES.update({
    "casca": ("8D7350", "C4A97C", "E9D6AE", "FBF1D6"),
    "casca_azul": ("47706E", "77A7A1", "A9D2C8", "D6EFE6"),
    "casca_parda": ("6E3F22", "9E6236", "C98A55", "E6B585"),
    "pluma": ("7E1F1B", "B5352B", "DA5B44", "F39A78"),
})

# ---------------------------------------------------------------- ninho

TRANCA = """
3423442334243243
2344324423443423
4233443244234432
3442234432344234
1223122312231223
"""


def tranca(larg, alt, dx=0, soma=0):
    d = TRANCA.split()
    t = Tela(larg, alt)
    for y in range(alt):
        for x in range(larg):
            t.p(x, y, "palha", int(d[y % len(d)][(x + dx) % 16]) + soma)
    return t


def ovo(cor, pinta):
    """As faces de um ovo pequeno: claro em cima e à esquerda, com pintas."""
    def lado(k):
        t = Tela(3, 3)
        for y in range(3):
            for x in range(3):
                t.p(x, y, cor, 3 - (y + (x == 2)) if not (pinta and (x + 2 * y + k) % 5 == 0) else 0)
        return t
    return {**{l: lado(k) for k, l in enumerate(("north", "south", "west", "east"))}, "up": Tela(3, 3).liso(cor, 3), "down": Tela(3, 3).liso(cor, 1)}


PENA = """
..Yz.
.YYz.
.YzX.
YYzX.
YYzX.
.XzX.
..zX.
..z..
..z..
"""


def ninho(cheio):
    m = Modelo(Folha("ninho_do_mato", 64, ("palha", 2)), Folha("ninho_do_mato_recorte", 64), "galetocraft:block/ninho_do_mato")
    # a roda de palha, em oito gomos deitados para fora
    for k in range(8):
        r = giro(0, 45 * k)
        d = aplicar(r, (0, 0, -4.9))
        alto = 4.2 + 0.5 * (k % 2)
        faces = {"north": tranca(5, 5, 3 * k), "south": tranca(5, 5, 3 * k + 7, -1), "up": tranca(5, 3, 5 * k, 1), "west": tranca(3, 5, k), "east": tranca(3, 5, k + 4)}
        m.solta((8 + d[0], alto / 2, 8 + d[2]), (5.2, alto, 2.7), faces, vezes(r, giro(-9)))
    m.placa((8, 1.1, 8), 10, 10, tranca(10, 10, 2, -2), deitada=True)
    # as pontas de palha que escapam
    for k in range(8):
        lado = 45 * k + 22
        r = giro(0, -lado)
        d = aplicar(r, (0, 0, -5.4))
        t = tufo().recorte(1 + k % 3, 2, 8, 6)
        m.palha((8 + d[0], 3.1, 8 + d[2]), 8, 6, t if k % 2 else t.espelho(), vezes(r, giro(-38 - 6 * (k % 2))))
    if cheio:
        for x, z, g, cor, pinta in ((6.3, 6.9, 14, "casca", False), (9.8, 7.4, -22, "casca_parda", True), (7.8, 10.1, 40, "casca_azul", True)):
            m.solta((x, 2.9, z), (3, 3.4, 3), ovo(cor, pinta), giro(6, g, -5))
            m.solta((x, 4.9, z), (2, 0.8, 2), {**{l: Tela(2, 1).liso(cor, 3) for l in ("north", "south", "west", "east")}, "up": Tela(2, 2).liso(cor, 3)}, giro(6, g, -5))
        pena = Tela(5, 9).mapa(0, 0, PENA, {"Y": ("pluma", 3), "X": ("pluma", 2), "z": ("pluma", 0)})
        m.palha((11.6, 6.2, 10.8), 5, 9, pena, giro(-18, 30, -22))
    return m


# ---------------------------------------------------------------- milho

VERDES = ("24451C", "35652A", "4C8A38", "6DAE4C", "9BD067")
SECOS = ("6E5A20", "93792C", "BBA03E", "D9C463")
GRAOS = ("B5730F", "E2A41E", "F9CC3E", "FFEC94")
PENDAO = ("9A6A24", "C99438", "E9C36A")
ALTURAS = (4, 6, 9, 13, 18, 23, 27, 30)


def cor(c):
    return tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def pe_de_milho(idade):
    im = Image.new("RGBA", (32, 32))
    alto = ALTURAS[idade]

    def p(x, y, c):  # y conta do chão para cima
        if 0 <= x < 32 and 0 <= y < 32:
            im.putpixel((int(x), 31 - int(y)), cor(c))

    talo = max(1, alto - (4 if idade >= 6 else 2))
    if idade >= 2:
        for y in range(talo):
            p(15, y, VERDES[2] if y % 6 else VERDES[4])
            p(16, y, VERDES[1] if y % 6 else VERDES[3])
    else:
        for y in range(alto - 1):
            p(15 + (y % 2), y, VERDES[2])

    def folha(y0, lado, comp, cai, tons):
        """Uma folha: sai do talo, sobe um pouco e verga para baixo na ponta."""
        for k in range(comp):
            s = k / max(1, comp - 1)
            y = y0 + (6.4 * math.sin(s * math.pi * 0.60) - 1.7 * cai * s * s) * min(1, comp / 9)
            x = (16 if lado > 0 else 15) + lado * (k + 1)
            grossa = 1 if s > 0.86 or comp < 5 else 3 if s < 0.6 and comp > 7 else 2
            for g in range(grossa):
                p(x, round(y) - g, tons[(3, 2, 1)[g]] if s < 0.86 else tons[2])
            if grossa > 1 and k % 3 == 1:
                p(x, round(y), tons[4])

    quantas = (1, 1, 2, 3, 4, 5, 6, 6)[idade]
    for n in range(quantas):
        y0 = 1 + n * max(2, (talo - 3) / max(1, quantas))
        comp = round(min(11, 3 + alto * 0.42) - abs(n - quantas / 2) * 0.8)
        for lado in (-1, 1):
            if idade < 2 or (n + (lado > 0)) % 2 == 0 or idade >= 5 and n % 3 != 1:
                velha = idade == 7 and n == 0
                folha(y0 + (lado > 0), lado, max(2, comp), 2.5 + n % 2, (SECOS[0], SECOS[0], SECOS[1], SECOS[2], SECOS[3]) if velha else VERDES)

    def espiga(x0, y0, lado, madura):
        for k in range(8):
            larg = (2, 3, 4, 4, 4, 4, 3, 2)[k]
            for w in range(larg):
                x = x0 + lado * w
                if madura and k >= 2 and w < larg - (k < 5):
                    p(x, y0 + k, GRAOS[(k + w) % 2 + (1 if w == 0 else 0) + (1 if k > 4 else 0)])
                else:
                    p(x, y0 + k, VERDES[4 if w == 0 else 3])
        p(x0 + lado, y0 + 8, PENDAO[1]), p(x0 + 2 * lado, y0 + 9, PENDAO[2]), p(x0, y0 + 8, PENDAO[2])

    if idade >= 5:
        espiga(17, 9, 1, idade == 7)
        if idade >= 6:
            espiga(14, 14, -1, idade == 7)
    if idade >= 6:
        for k in range(alto - talo + 1):
            p(15 + k % 2, talo + k, PENDAO[1])
        for lado in (-1, 1):
            for k in range(1, 4):
                p((16 if lado > 0 else 15) + lado * k, talo + 1 + (k if k < 3 else 2), PENDAO[2 if k % 2 else 0])
                p((16 if lado > 0 else 15) + lado * k, talo - 1 + (k if k < 3 else 2), PENDAO[1])
    return im


def modelo_do_milho(idade):
    """Dois planos cruzados de 24 x 32, claros dos dois lados como toda planta do jogo."""
    faces = {"north": {"uv": [2, 0, 14, 16], "texture": "#pe"}, "south": {"uv": [14, 0, 2, 16], "texture": "#pe"}}
    plano = lambda g: {"from": [-4, -1, 8], "to": [20, 31, 8], "shade": False, "rotation": {"origin": [8, 8, 8], "axis": "y", "angle": g}, "faces": faces}
    t = f"galetocraft:block/milho/idade_{idade}"
    return {"ambientocclusion": False, "textures": {"particle": t, "pe": t}, "elements": [plano(45), plano(-45)]}


if __name__ == "__main__":
    # as peças do vazio são as primeiras do cheio, na mesma ordem: caem nos mesmos lugares da folha de desenho
    cheio, vazio = ninho(True), ninho(False)
    gravar_json({"parent": "minecraft:block/block", **cheio.json()}, ATIVOS / "models/block/ninho_do_mato.json")
    gravar_folhas(cheio)
    gravar_json(vazio.json(), ATIVOS / "models/block/ninho_do_mato_vazio.json")
    gravar_json({"variants": {"cheio=true": {"model": "galetocraft:block/ninho_do_mato"}, "cheio=false": {"model": "galetocraft:block/ninho_do_mato_vazio"}}},
                ATIVOS / "blockstates/ninho_do_mato.json")
    gravar_json({"model": {"type": "minecraft:model", "model": "galetocraft:block/ninho_do_mato"}}, ATIVOS / "items/ninho_do_mato.json")
    for k in range(8):
        gravar(pe_de_milho(k), ATIVOS / f"textures/block/milho/idade_{k}.png")
        gravar_json(modelo_do_milho(k), ATIVOS / f"models/block/milho/idade_{k}.json")
    gravar_json({"variants": {f"age={k}": {"model": f"galetocraft:block/milho/idade_{k}"} for k in range(8)}}, ATIVOS / "blockstates/pe_de_milho.json")
    print("ninho e milho desenhados")

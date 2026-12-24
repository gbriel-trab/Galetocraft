"""A altura de uma rua no morro, e como ela é escrita nele: a mesma conta de vila/Nivel.java e vila/Calcamento.java, para desenhar e conferir.

De lado a lado a rua é plana; ao longo dela, sobe ou desce um bloco de cada vez. Onde o morro é íngreme demais ela entra nele, ou é aterrada,
e por cima d'água vira ponte. As casas nascem na altura em que ela passa na porta delas.

Rodado sozinho (python3 -m vilas.estrada), ele escreve a altura de ruas em morros sorteados: NivelTest.java compara com a conta do jogo.
"""
import random

from .pecas import girar

LARGURA, ADIANTE, CORTE, TEIMA, VOLTA = 9, 12, 3, .75, 1.6
GROTA, TUNEL, VAO, FUNDO_DA_ESTACA = 7, 9, 5, 14
PISTA = range(2, 7)                                                              # onde se anda: a ponte e o degrau vão de um lado ao outro
SEM_MAR = -10 ** 6
AR, AGUA = "minecraft:air", "minecraft:water"
_SOLTO = {"minecraft:" + b for b in "dirt grass_block podzol coarse_dirt mycelium rooted_dirt moss_block pale_moss_block mud muddy_mangrove_roots sand red_sand suspicious_sand".split()}


def passos(partida, chao, comprido, mar=SEM_MAR):
    """O primeiro bloco livre em cima da rua em cada passo. chao: o do terreno, com ADIANTE passos além do fim."""
    r = _seguir(partida, chao, comprido, mar, .5)
    return r if all(abs(a - b) <= CORTE for a, b in zip(r, chao)) else _seguir(partida, chao, comprido, mar, 1)


def _seguir(partida, chao, comprido, mar, rampa):
    r, y, ultimo = [], partida, 0
    for t in range(comprido):
        corta = min(c + rampa * abs(t - u) for u, c in enumerate(chao))
        aterra = max(c - rampa * abs(t - u) for u, c in enumerate(chao))
        alvo = max(min(max((corta + aterra) / 2, partida - rampa * t), partida + rampa * t), min(mar, partida))
        para = 1 if alvo > y else -1
        if abs(alvo - y) > (VOLTA if para == -ultimo else TEIMA):
            y, ultimo = y + para, para
        r.append(y)
    return r


def lugar(canto, giro, comprido, x, t):
    """(x, z) no mundo do passo t, na coluna x da rua. canto: a posição da peça."""
    dx, dz = girar(x, comprido - 1 - t, giro)
    return canto[0] + dx, canto[2] + dz


def passo(canto, giro, comprido, x, z):
    return comprido - 1 - girar(x - canto[0], z - canto[2], -giro % 4)[1]


def da_rua(canto, giro, comprido, altura, mar=SEM_MAR):
    return passos(canto[1] + 1, [altura(*lugar(canto, giro, comprido, LARGURA // 2, t)) for t in range(comprido + ADIANTE)], comprido, mar)


def escrever(planta, rua, canto, giro, altura, em, de):
    """Os blocos da rua no mundo: {(x, y, z): (nome, props ainda sem girar)}. em: o que há num lugar do morro; de: os materiais."""
    comprido, colunas, r = planta.tam[2], {}, {}
    for (x, y, z), (nome, props, _) in planta.b.items():
        if nome != "minecraft:jigsaw" and nome != AR:
            colunas.setdefault((x, comprido - 1 - z), {})[y] = nome, props
    for t in range(comprido):
        for x in range(LARGURA):
            _coluna(colunas.get((x, t), {}), rua, x, t, lugar(canto, giro, comprido, x, t), altura, em, de, r)
    return r


def _coluna(planta, rua, x, t, onde, altura, em, de, r):
    wx, wz = onde
    topo = altura(wx, wz)
    capa = em(wx, topo - 1, wz)
    molhado = capa[0] == AGUA
    livre = max(rua[t], topo) if molhado else rua[t]
    piso, em_cima = planta.get(0), len(planta) - (0 in planta)
    calcado = x in PISTA or piso is not None and piso[0] not in _SOLTO
    if molhado or livre - topo >= GROTA:
        if not calcado and em_cima < 2:                                         # flor e capim não ficam boiando; o lampião, sim
            return
        r[wx, livre - 1, wz] = piso if piso and piso[0].endswith(("_planks", "_log")) else de["ponte"]
        if x in (PISTA[0], PISTA[-1]) and t % 4 == 1:
            for i in range(FUNDO_DA_ESTACA):
                if em(wx, livre - 2 - i, wz)[0] not in (AR, AGUA):
                    break
                r[wx, livre - 2 - i, wz] = de["estaca"]
    else:
        for y in range(topo - 1, livre - 1):
            r[wx, y, wz] = de["arrimo"] if x in (0, LARGURA - 1) and livre - topo > 1 else de["aterro"]
        for y in range(livre, livre + VAO if topo - livre > TUNEL else topo):
            r[wx, y, wz] = AR, {}
        if piso or livre != topo:
            r[wx, livre - 1, wz] = piso or capa
    for y, b in planta.items():
        if y:
            r[wx, livre - 1 + y, wz] = b
    sobe = subida(rua, t)
    if sobe and not em_cima and calcado and livre == rua[t]:
        r[wx, livre, wz] = de["degrau"][0], dict(de["degrau"][1], facing=sobe, half="bottom", shape="straight")


def subida(rua, t):
    """Para que lado da planta este passo sobe: o norte é o fim da rua."""
    adiante, atras = t + 1 < len(rua) and rua[t + 1] > rua[t], t > 0 and rua[t - 1] > rua[t]
    return None if adiante == atras else "north" if adiante else "south"


def morros(quantos=40, comprido=21):
    """Morros de todo tipo, sempre os mesmos: (partida, mar, chão de cada passo)."""
    s = random.Random(2412)
    for i in range(quantos):
        y, ladeira, chao = 70, s.choice((0, .2, -.2, .5, -.5, 1, -1, 2, -2)), []
        for t in range(comprido + ADIANTE):
            y += ladeira + s.choice((0, 0, 0, 1, -1)) + (s.choice((9, -9)) if s.random() < .02 else 0)
            chao.append(round(y))
        yield chao[0] + s.choice((0, 0, 0, 2, -3)), s.choice((63, 72)), chao


if __name__ == "__main__":
    for partida, mar, chao in morros():
        print(partida, mar, *chao, "=", *passos(partida, chao, len(chao) - ADIANTE, mar))

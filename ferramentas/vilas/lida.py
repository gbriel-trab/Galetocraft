"""Onde os galetos da vila trabalham: as marcas {@code lida_<talento>}.

Quase nunca se põe uma à mão. Com a peça pronta, procura-se nela o que dá serviço (o forno, a horta, o poço, o lampião, a pilha de barris) e,
do lado, um lugar livre onde um galeto chega andando, vindo da porta ou do ladrilho. A marca é esse lugar; o lado dela aponta para a coisa.
O que não dá para adivinhar pelo bloco (lenha empilhada, pedra de cantaria, parede em conserto) quem desenha diz com {@code servico}, em kit.py.
"""
import math

from . import montagem
from .pecas import PASSO

FOGO, ROCA, AGUA = ("campfire", "smoker", "furnace"), ("farmland", "composter", "sugar_cane"), ("water_cauldron", "water")
LUZ, CARGA, PEDRA = ("lantern", "copper_bulb", "bell", "redstone_lamp"), ("barrel",), ("stonecutter", "raw_copper_block", "raw_iron_block")
SERVE = dict(fogo=FOGO, plantio=ROCA, rega=AGUA, energia=LUZ, carga=CARGA, mina=PEDRA, cuidado=("galetocraft:poleiro",))
TALENTOS = (*SERVE, "lenha", "obra", "pesca")
CADA = dict(energia=6, plantio=3, carga=3)                                       # quantas marcas de cada uma por peça (o resto, duas)
LAGO = 12                                                                        # menos água do que isto não tem peixe


def _coisas(b, chao):
    """(talento, onde) de tudo o que dá serviço, pelo que o bloco é. chao: a altura dos pés de quem anda por ali; água acima disso é de tanque, e não de peixe."""
    agua = {k for k, v in b.items() if v[0] == "minecraft:water" and b.get((k[0], k[1] + 1, k[2]), ("minecraft:air",))[0].endswith(("air", "lily_pad"))}
    while agua:
        fila = [agua.pop()]
        lago = set(fila)
        while fila:
            x, y, z = fila.pop()
            for dx, dz in PASSO.values():
                q = x + dx, y, z + dz
                if q in agua:
                    agua.remove(q), lago.add(q), fila.append(q)
        yield from (("pesca", q) for q in sorted(lago) if len(lago) >= LAGO and q[1] < chao)
    for k, (nome, props, *_) in b.items():
        for t, fins in SERVE.items():
            if nome.endswith(fins) and props.get("half") != "upper":
                yield t, k


def _em_pe(coisa, talento, chega):
    """De onde um galeto alcança esta coisa: (onde fica de pé, para que lado olha). Lampião fica no alto do poste, e água, um passo abaixo."""
    x, y, z = coisa
    alturas = range(y - 4, y + 1) if talento == "energia" else (y, y + 1) if talento in ("rega", "pesca", "plantio", "mina") else (y,)
    for lado, (dx, dz) in PASSO.items():
        for h in alturas:
            q = x - dx, h, z - dz
            if q in chega:
                yield q, lado


def marcar(p, em_volta=None):
    """Acrescenta as marcas de serviço desta peça. em_volta: os blocos do que sempre se encaixa nela (as barracas da praça)."""
    donos = [(x, y + (t == "ladrilho"), z) for t, x, y, z, _ in p.marcas if t in ("capacho", "ladrilho")]
    ditas = [(m[0][len("servico_"):], m[1:4]) for m in p.marcas if m[0].startswith("servico_")]
    p.marcas = [m for m in p.marcas if not m[0].startswith("servico_")]
    if not donos:
        return p
    b = {**{k: v[:2] for k, v in p.b.items()}, **(em_volta or {})}
    chega = set().union(*(montagem.alcance(b, d, gente=False) for d in donos))
    ocupado = {m[1:4] for m in p.marcas} | {(x, y + 1, z) for t, x, y, z, _ in p.marcas if t == "ladrilho"}
    livre = {q for q in chega if q not in ocupado and not p.na_roda(q[0], q[2])}
    # nunca no caminho de quem sai da porta
    livre -= {(x + dx, y, z + dz) for x, y, z in donos for dx, dz in PASSO.values()} if p.roda is None else set()
    postas = []
    longe = lambda q: min(math.dist(q, d) for d in donos)
    for talento in TALENTOS:
        achados = sorted({(longe(q), q, lado) for t, onde in (*ditas, *_coisas(b, min(y for _, y, _ in donos))) if t == talento for q, lado in _em_pe(onde, t, livre)})
        dele = []
        for _, q, lado in achados:
            if len(dele) < CADA.get(talento, 2) and all(math.dist(q, o) >= 5 for o in dele) and all(math.dist(q, o) >= 1.5 for o in postas):
                dele.append(q)
                p.marcar("lida_" + talento, *q, lado)
        postas += dele
    return p

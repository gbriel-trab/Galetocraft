"""Monta uma vila inteira como o jogo monta (JigsawPlacement da 1.21.11), sem abrir o jogo: para ver, contar e achar encaixe errado.

O sorteio não é o do Java: a mesma semente dá outra vila no jogo. As regras de encaixe, distância e colisão são as mesmas. O terreno é
uma função altura(x, z), a primeira altura livre; o jogo ainda ajeita o morro em volta das peças, e isso aqui não aparece.
"""
import heapq
import itertools
import random
from collections import Counter

from .pecas import GIRO, OPOSTO, PASSO, estado, girar

VAZIO = "minecraft:empty"
SOBE = {"up": 1, "down": -1}


def _dir(lado):
    return (PASSO[lado][0], 0, PASSO[lado][1]) if lado in PASSO else (0, SOBE[lado], 0)


def _vira(lado, giro):
    return GIRO[(GIRO.index(lado) + giro) % 4] if lado in GIRO else lado


class Peca:
    """Uma peça já posta no mundo."""

    def __init__(self, nome, planta, rigida, pos, giro, prof, caixa):
        self.nome, self.planta, self.rigida, self.pos, self.giro, self.prof, self.caixa = nome, planta, rigida, pos, giro, prof, caixa


def _encaixes(planta):
    if not hasattr(planta, "_encaixes"):
        planta._encaixes = []
        for (x, y, z), (nome, props, n) in planta.b.items():
            if nome == "minecraft:jigsaw":
                frente, topo = props["orientation"].split("_")
                planta._encaixes.append(dict(pos=(x, y, z), frente=frente, topo=topo, nome=n["name"], alvo=n["target"], pool=n["pool"], junta=n["joint"],
                                             ordem=n["placement_priority"], escolha=n["selection_priority"]))
    return planta._encaixes


def _virados(planta, pos, giro, sorte):
    l = []
    for j in _encaixes(planta):
        x, z = girar(j["pos"][0], j["pos"][2], giro)
        l.append(dict(j, pos=(x + pos[0], j["pos"][1] + pos[1], z + pos[2]), frente=_vira(j["frente"], giro), topo=_vira(j["topo"], giro)))
    sorte.shuffle(l)
    l.sort(key=lambda j: -j["escolha"])
    return l


def _caixa(planta, pos, giro):
    x, z = girar(planta.tam[0] - 1, planta.tam[2] - 1, giro)
    return (min(0, x) + pos[0], pos[1], min(0, z) + pos[2], max(0, x) + pos[0], pos[1] + planta.tam[1] - 1, max(0, z) + pos[2])


class _Livre:
    def __init__(self, limite):
        self.limite, self.postas = limite, []

    def cabe(self, c):
        l = self.limite
        return all(c[i] >= l[i] and c[i + 3] <= l[i + 3] for i in range(3)) and not any(all(c[i] <= p[i + 3] and c[i + 3] >= p[i] for i in range(3)) for p in self.postas)


def montar(obra, tamanho, semente=0, altura=lambda x, z: 0, giro=None):
    """Devolve (peças postas, encaixes que ficaram vazios)."""
    from .obra import TAMANHOS
    sorte = random.Random(semente)
    fundo, alcance = TAMANHOS[tamanho]["size"], TAMANHOS[tamanho]["alcance"]
    curto = lambda pool: None if pool == VAZIO else pool[len(obra.raiz):]
    sortear = lambda pool: sorte.sample(l := [n for n, w in obra.conjuntos[pool] for _ in range(w)], len(l))
    nome = sortear(tamanho + "/praca")[0]
    planta, giro = obra.pecas[nome], sorte.randrange(4) if giro is None else giro
    c = _caixa(planta, (0, 0, 0), giro)
    j, k = (c[3] + c[0]) // 2, (c[5] + c[2]) // 2
    y = altura(j, k) - 1
    primeira = Peca(nome, planta, True, (0, y, 0), giro, 0, _caixa(planta, (0, y, 0), giro))
    fora = _Livre((j - alcance, y + 1 - alcance, k - alcance, j + alcance, y + 1 + alcance, k + alcance))
    fora.postas.append(primeira.caixa)
    postas, vazios, fila, vez = [primeira], [], [], itertools.count()

    def filhos(p, livre):
        dentro = None
        for a in _virados(p.planta, p.pos, p.giro, sorte):
            pool = curto(a["pool"])
            if pool is None:
                continue
            d = _dir(a["frente"])
            q = tuple(u + v for u, v in zip(a["pos"], d))
            interno = all(p.caixa[i] <= q[i] <= p.caixa[i + 3] for i in range(3))
            if interno and dentro is None:
                dentro = _Livre(p.caixa)
            espaco = dentro if interno else livre
            if p.prof != fundo and _por(p, a, q, d, pool, espaco):
                continue
            vazios.append((p.nome, a["alvo"], pool))

    def _por(p, a, q, d, pool, espaco):
        for n in dict.fromkeys(sortear(pool)):
            nova = obra.pecas[n]
            rigida = n not in obra.solo
            for g in sorte.sample(range(4), 4):
                for b in _virados(nova, (0, 0, 0), g, sorte):
                    if b["frente"] != OPOSTO[a["frente"]] or a["alvo"] != b["nome"] or a["junta"] != "rollable" and a["topo"] != b["topo"]:
                        continue
                    if p.rigida and rigida:
                        base = p.caixa[1] + a["pos"][1] - p.caixa[1] - b["pos"][1] + d[1]
                    else:
                        base = altura(a["pos"][0], a["pos"][2]) - b["pos"][1]
                    pos = (q[0] - b["pos"][0], base, q[2] - b["pos"][2])
                    c = _caixa(nova, pos, g)
                    if espaco.cabe(c):
                        espaco.postas.append(c)
                        posta = Peca(n, nova, rigida, pos, g, p.prof + 1, c)
                        postas.append(posta)
                        if posta.prof <= fundo:
                            heapq.heappush(fila, (-a["ordem"], next(vez), posta, espaco))
                        return True
        return False

    filhos(primeira, fora)
    while fila:
        _, _, p, livre = heapq.heappop(fila)
        filhos(p, livre)
    return postas, vazios


def blocos(postas, altura=lambda x, z: 0, chao="minecraft:grass_block", folga=8, morro=True):
    """O que se veria no mundo: {(x, y, z): (nome, props)}, com o terreno em volta."""
    from .pecas import _girar
    mundo = {}
    xs = [p.caixa[i] for p in postas for i in (0, 3)]
    zs = [p.caixa[i] for p in postas for i in (2, 5)]
    if morro:
        for x in range(min(xs) - folga, max(xs) + folga + 1):
            for z in range(min(zs) - folga, max(zs) + folga + 1):
                h = altura(x, z)
                mundo[x, h - 1, z] = (chao, {"snowy": "false"} if chao.endswith("grass_block") else {})
                for y in range(h - 5, h - 1):
                    mundo[x, y, z] = ("minecraft:dirt", {})
    for p in postas:
        for (x, y, z), (nome, props, n) in p.planta.b.items():
            if nome == "minecraft:jigsaw":
                if n["final_state"] == "minecraft:structure_void":
                    continue
                nome, props = estado(n["final_state"])
            dx, dz = girar(x, z, p.giro)
            wx, wz = dx + p.pos[0], dz + p.pos[2]
            if p.rigida:
                wy = y + p.pos[1]
            elif nome == "minecraft:air":
                continue
            else:
                wy = altura(wx, wz) - 1 + y
            mundo[wx, wy, wz] = (nome, _girar(props, p.giro, False))
    return mundo


def contar(postas):
    r = Counter()
    for p in postas:
        r["peças"] += 1
        for tipo, *_ in p.planta.marcas:
            r[tipo] += 1
        r["gente"] += sum(n.get("gente", 0) for _, _, n in p.planta.b.values() if n)
        r["casas"] += sum(t == "capacho" for t, *_ in p.planta.marcas)
    return r

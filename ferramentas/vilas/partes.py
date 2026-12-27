"""Mais partes de casa e de quintal, para os povos do mundo: escada de dentro, toldo, silo, picota, tear, tijolo secando, casco de barco.

Tudo recebe os materiais de quem chama. Peça que muda de forma aqui muda em todo povo que a usa: para um jeito próprio, faça a sua no estilo.
"""
from .kit import *


# ------------------------------------------------------------------ subir e fazer sombra
def subida(p, x, y, z, lado, n, degrau, corpo=None, larg=1, livre=3):
    """Escada de n degraus que sobe para o lado dito e abre o próprio vão no teto. (x, y, z) é o primeiro degrau, o de menor x e z.

    corpo: o que a enche por baixo; sem ele, a escada é vazada. Devolve (x, z) de onde se chega, um passo depois do último degrau.
    """
    dx, dz = PASSO[lado]
    for i in range(n):
        for k in range(larg):
            a, b = x + dx * i + abs(dz) * k, z + dz * i + abs(dx) * k
            if i and corpo:
                p.encher((a, y, b), (a, y + i - 1, b), corpo)
            elif i:
                p.por(a, y + i - 1, b, "%s_stairs[facing=%s,half=top]" % (degrau, OPOSTO[lado]))
            p.encher((a, y + i + 1, b), (a, y + i + livre, b), "air").por(a, y + i, b, "%s_stairs[facing=%s]" % (degrau, lado))
    return x + dx * n, z + dz * n


def sombra(p, x0, z0, x1, z1, y, pano, claro="smooth_quartz", vara=None, alto=2, listra="x", postes=None):
    """Pano esticado em varas, listrado. y: o chão delas. pano e claro: famílias com laje. postes: os (x, z) das varas (os quatro cantos)."""
    for x, z in postes if postes is not None else ((x0, z0), (x1, z0), (x0, z1), (x1, z1)):
        p.encher((x, y, z), (x, y + alto - 1, z), vara or "bamboo_fence")
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            p.por(x, y + alto, z, "%s_slab[type=bottom]" % (claro if (x - x0 if listra == "x" else z - z0) % 2 else pano))
    return p


def pontas_de_viga(p, x0, x1, y, z, lado, botao="jungle_button", cada=2):
    """As pontas das vigas do forro, que aparecem do lado de fora de uma parede que corre em x."""
    for x in range(x0, x1 + 1, cada):
        if p.ver(x, y, z + PASSO[lado][1]) is None:
            p.por(x, y, z + PASSO[lado][1], "%s[face=wall,facing=%s]" % (botao, lado))
    return p


# ------------------------------------------------------------------ guardar e tirar água
def colmeia(p, cx, cz, y, r, alto, corpo, faixas=None, curva=2.3, piso=None, vazio=4, ponta=None):
    """Silo em forma de ovo, oco embaixo. curva: quanto maior, mais em pé é a parede. faixas: {altura: bloco}. Devolve os lugares (x, z) de dentro."""
    raio = lambda h: r * max(0, 1 - (h / alto) ** curva) ** .5
    faixas = {k % alto: v for k, v in (faixas or {}).items()}
    dentro = disco(r - 1)
    for x, z in disco(r):
        p.encher((cx + x, 0, cz + z), (cx + x, y - 1, cz + z), corpo)
        if piso and (x, z) in dentro:
            p.por(cx + x, y - 1, cz + z, piso)
    for h in range(alto):
        agora, acima = disco(max(raio(h), .6)), disco(raio(h + 1)) if h + 1 < alto else set()
        for x, z in agora:
            casca = (x, z) not in disco(max(raio(h) - 1, 0)) or (x, z) not in acima or h >= vazio
            p.por(cx + x, y + h, cz + z, faixas.get(h, corpo) if casca else "air")
    if ponta:
        p.por(cx, y + alto, cz, ponta)
    return {(cx + x, cz + z) for x, z in dentro}


def vara_deitada(p, x, y, z, n, madeira, sobe="east"):
    """Uma vara grossa a 45 graus, de n passos, que sobe para o lado dito a partir de (x, y, z)."""
    dx, dz = PASSO[sobe]
    for i in range(n):
        p.por(x + dx * i, y + i, z + dz * i, "%s_stairs[facing=%s]" % (madeira, sobe))
        if i:
            p.por(x + dx * i, y + i - 1, z + dz * i, "%s_stairs[facing=%s,half=top]" % (madeira, OPOSTO[sobe]))
    return p


def picota(p, x, y, z, sobe="east", n=3, alto=3, madeira="jungle", barro="packed_mud", balde="flower_pot", corda="iron_chain[axis=y]"):
    """A vara de tirar água: dois pés de barro, a vara com um peso numa ponta e, na outra, a corda com o balde.

    (x, z) é o eixo e y o chão dele; n: quantos passos a vara anda de cada lado; a água fica debaixo da ponta que sobe. Devolve (x, z) da corda.
    """
    dx, dz = PASSO[sobe]
    for k in (-1, 1):
        p.encher((x + dz * k, y, z + dx * k), (x + dz * k, y + alto, z + dx * k), barro)
    p.por(x, y + alto, z, "stripped_%s_log[axis=%s]" % (madeira, "z" if dx else "x"))
    m = min(n, alto)
    vara_deitada(p, x - dx * m, y + alto - m + 1, z - dz * m, m + n + 1, madeira, sobe)
    p.por(x - dx * m, y + alto - m, z - dz * m, barro)
    a, b = x + dx * n, z + dz * n
    p.encher((a, y + 1, b), (a, y + alto + n - 1, b), corda).por(a, y, b, balde)
    return a, b


# ------------------------------------------------------------------ trabalho no quintal
def tear_no_chao(p, x, y, z, comprido=5, larg=3, pano="white", barra="light_blue", madeira="jungle", giro=0):
    """O tear deitado: duas varas presas em estacas e a trama entre elas, com um pedaço já pronto."""
    v = p.em(x, y, z, giro)
    for j in (0, comprido - 1):
        for i in range(-1, larg + 1):
            v.por(i, 0, j, madeira + "_fence" if i in (-1, larg) else "stripped_%s_log[axis=x]" % madeira)
    for i in range(larg):
        for j in range(1, comprido - 1):
            v.por(i, 0, j, "%s_carpet" % (barra if j == comprido - 2 else pano))
    return p


def tijolos_no_sol(p, x0, z0, x1, z1, y, tijolo="mud_brick_slab[type=bottom]", chao="packed_mud"):
    """Fileiras de tijolo cru secando, com a passagem de quem vira um por um."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if chao:
                p.por(x, y - 1, z, chao)
            if (z - z0) % 2 == 0:
                p.por(x, y, z, tijolo)
    return p


def canal(p, pontos, y, beira=None):
    """Água de regar na altura do chão (y), com a beira de pedra ou barro onde ainda não há nada."""
    pontos = set(pontos)
    for x, z in pontos:
        p.por(x, y, z, "water").por(x, y - 1, z, beira or "packed_mud")
        for a, b in PASSO.values():
            if (x + a, z + b) not in pontos and p.ver(x + a, y, z + b) is None and p.dentro(x + a, y, z + b):
                p.por(x + a, y, z + b, beira or "packed_mud")
    return p


def jarros(p, y, *onde):
    """Jarros grandes encostados. onde: (x, z)."""
    for x, z in onde:
        p.por(x, y, z, "decorated_pot")
    return p


# ------------------------------------------------------------------ cobrir e fechar uma casa de madeira
def cobrir(p, e, x0, z0, x1, z1, y, jeito="bt", eixo="x", aba=1, telha=None, cume=None, oitao=None, tabua=None):
    """Telhado de duas águas em cima das paredes (x0, z0)-(x1, z1): o perfil se repete até a cumeeira e a empena sobe sozinha.

    y: a altura da beira; jeito: os passos que se repetem (bt, e, E ou uma mistura, da beira para o alto); aba: o quanto passa da parede;
    tabua: Telha da beirada das empenas. Devolve (a altura da cumeeira, o telhado).
    """
    X0, X1, Z0, Z1 = x0 - aba, x1 + aba, z0 - aba, z1 + aba
    n = Z1 - Z0 if eixo == "x" else X1 - X0
    assert n % 2 == 0, "o vão de %d não tem meio para a cumeeira" % (n + 1)
    perfil = (jeito * 20)[:n // 2]
    t = Telhado(e, telha, cume)
    topo = t.duas_aguas(X0, X1, Z0, Z1, y, perfil, perfil, eixo)
    xs, zs = ((x0, x1), range(z0, z1 + 1)) if eixo == "x" else (range(x0, x1 + 1), (z0, z1))
    t.oitao(p, xs, zs, y, oitao)
    t.por(p, [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1) if x in (x0, x1) or z in (z0, z1)])
    if tabua:
        fora = [(x, z) for x, z in t.c if (x in (X0, X1) if eixo == "x" else z in (Z0, Z1))]
        t.beirada(p, fora, tabua)
    return topo, t


def enxaimel(p, e, x0, z0, x1, z1, y, alto, cheio, esteio, baixo=None, cada=4, trave=True):
    """Casa de esteio à vista: quatro paredes com um esteio em cada quina e a cada tantos blocos, e a trave em cima. Por dentro fica ar.

    baixo: (quantas fiadas, bloco) da saia de tábua. trave: a última fiada vira viga.
    """
    eixo = lambda k: "%s[axis=%s]" % (esteio, k)
    p.encher((x0 + 1, y, z0 + 1), (x1 - 1, y + alto - 1, z1 - 1), "air").paredes((x0, y, z0), (x1, y + alto - 1, z1), cheio)
    if baixo:
        p.paredes((x0, y, z0), (x1, y + baixo[0] - 1, z1), baixo[1])
    if trave:
        for z in (z0, z1):
            p.encher((x0, y + alto - 1, z), (x1, y + alto - 1, z), eixo("x"))
        for x in (x0, x1):
            p.encher((x, y + alto - 1, z0 + 1), (x, y + alto - 1, z1 - 1), eixo("z"))
    for x in [k for k in range(x0, x1 + 1) if (k - x0) % cada == 0 and x1 - k >= 2 or k == x1]:
        for z in (z0, z1):
            p.encher((x, y, z), (x, y + alto - 1, z), eixo("y"))
    for z in [k for k in range(z0, z1 + 1) if (k - z0) % cada == 0 and z1 - k >= 2 or k == z1]:
        for x in (x0, x1):
            p.encher((x, y, z), (x, y + alto - 1, z), eixo("y"))
    return p


def cortina(p, x0, x1, y, z, lado, cor, linha="white", desenhos=("curly_border",)):
    """Pano pendurado em cima de um vão ou de uma porta, um por bloco. (y, z): o bloco do pano; atrás dele tem de haver parede ou viga."""
    a, b = PASSO[horario(lado)]
    for x in range(x0, x1 + 1):
        pano_de_parede(p, x if a else z, y, z if a else x, lado, cor, linha, desenhos)
    return p


def bambuzal_de(p, lugares, semente=1, baixo=5, alto=9):
    """Touceiras de bambu que não crescem mais, de alturas diferentes."""
    for x, z in lugares:
        n = baixo + int(acaso(x, 0, z, semente) * (alto - baixo + 1))
        for h in range(n):
            y = CHAO + 1 + h
            if not p.dentro(x, y, z) or p.ver(x, y, z) is not None:
                break  # debaixo de um beiral ela para: acima dele ficaria no ar
            p.por(x, y, z, "bamboo[age=1,leaves=%s,stage=1]" % ("large" if h >= n - 2 else "small" if h >= n - 4 else "none"))
    return p


# ------------------------------------------------------------------ casa redonda de qualquer forma, telhado plantado e cata-vento
def bolhas(p, e, rodas, y, alto, bloco, faixas=None, piso=None):
    """Parede de uma casa de rodas que se encontram: no encontro não há parede, e tudo vira um cômodo só. rodas: [(cx, cz, r)].

    faixas: {altura contada do pé: bloco}; -1 é a do alto. Devolve os lugares (x, z) de dentro.
    """
    tudo = {(cx + x, cz + z) for cx, cz, r in rodas for x, z in disco(r)}
    dentro = {(cx + x, cz + z) for cx, cz, r in rodas for x, z in disco(r) - aro(r)}
    faixas = {k % alto: v for k, v in (faixas or {}).items()}
    for x, z in tudo:
        p.encher((x, 0, z), (x, y - 1, z), e.base)
        if (x, z) in dentro:
            p.por(x, y - 1, z, piso or e.piso)
        for h in range(alto):
            p.por(x, y + h, z, "air" if (x, z) in dentro else faixas.get(h, bloco))
    return dentro


def abaulado(rodas, jeito="meia"):
    """Quanto sobe uma cúpula em cima de cada roda; onde duas se encontram, vale a mais alta. É o que casco() pede."""
    alto = {}
    for cx, cz, r in rodas:
        a, beira = r * dict(baixa=.62, meia=1, alta=1.4)[jeito], aro(r)
        for x, z in disco(r):
            h = round(2 * a * math.sqrt(1 - ((r - .2 if (x, z) in beira else math.hypot(x, z)) / (r + .35)) ** 2)) / 2
            alto[cx + x, cz + z] = max(h, alto.get((cx + x, cz + z), 0))
    return alto


def casco(p, alto, y, telha):
    """Casca oca de qualquer forma. alto: {(x, z): até onde ela sobe ali, contado de y, de meio em meio bloco}.

    telha: uma Telha, um bloco inteiro ("glass") ou uma função (x, z) que diz qual dos dois vai ali.
    """
    for (x, z), h in alto.items():
        de = telha(x, z) if callable(telha) else telha
        viz = {l: alto.get((x + a, z + b), 0) for l, (a, b) in PASSO.items()}
        fora, lado = min(viz.values()), max(viz, key=viz.get)
        if isinstance(de, str):
            n = int(h + .5)
            p.encher((x, y + max(0, min(int(fora + .5), n - 1)), z), (x, y + n - 1, z), de) if n else None
            continue
        n = int(h)
        if n:
            p.encher((x, y + max(0, min(int(fora) - 1, n - 1)), z), (x, y + n - 1, z), de.cheio())
        if h > n:
            p.por(x, y + n, z, de.escada(lado) if h - fora > 1 else de.laje("bottom"))
        elif h - fora >= 1 and n:
            p.por(x, y + n - 1, z, de.escada(lado))


def teto_verde(p, x0, z0, x1, z1, y, semente=1, cheio=.5, plantas="short_grass*5|fern*2|wildflowers[flower_amount=3]*3|azalea|cornflower|oxeye_daisy", beira="smooth_quartz_slab[type=bottom]", terra="moss_block*2|grass_block*3"):
    """Telhado plantado: a terra no piso y, capim e flor em cima e, na beira, a laje que segura tudo. O que já está em cima fica."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            na_beira = beira and (x in (x0, x1) or z in (z0, z1))
            p.por(x, y, z, sortear(terra, acaso(x, 0, z, semente)))
            if (p.ver(x, y + 1, z) or ("minecraft:air",))[0] != "minecraft:air":
                continue
            if na_beira:
                p.por(x, y + 1, z, beira)
            elif acaso(x, 1, z, semente) < cheio:
                p.por(x, y + 1, z, sortear(plantas, acaso(x, 2, z, semente)))


def painel(p, y, *onde):
    """Painel de sol deitado. Longe de porta, alçapão e lâmpada de cobre: de noite ele manda sinal para quem está encostado."""
    for x, z in onde:
        p.por(x, y, z, "daylight_detector[inverted=true]")


VOLTA = ((1, 0), (1, 1), (0, 1), (-1, 1), (-1, 0), (-1, -1), (0, -1), (1, -1))


def helice(p, x, y, z, n, pa="smooth_quartz", mastro="waxed_copper_bars", raio=1):
    """Cata-vento de eixo em pé, que roda com vento de qualquer lado: duas pás que sobem torcidas em volta do mastro, n blocos."""
    p.encher((x, y, z), (x, y + n - 1, z), mastro)
    for i in range(2 * n):
        for lado in (0, 4):
            dx, dz = VOLTA[(i + lado) % 8]
            for k in range(1, raio + 1):
                if p.dentro(x + dx * k, y + i // 2, z + dz * k):
                    p.por(x + dx * k, y + i // 2, z + dz * k, "%s_slab[type=%s]" % (pa, "top" if i % 2 else "bottom"))

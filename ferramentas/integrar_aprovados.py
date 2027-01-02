"""Coloca no mod os 52 Cocorídeos aprovados (modelos/aprovados), sem mudar nenhum arquivo aprovado.

Uso (na raiz do repositório):
  python ferramentas/integrar_aprovados.py                 # copia modelo e textura e gera as animações das 52
  python ferramentas/integrar_aprovados.py <id> [<id>...]  # só estas espécies
  python ferramentas/integrar_aprovados.py --conferir      # não grava: confere se o mod tem os arquivos aprovados (SHA-256)

1. Copia <id>.geo.json, <id>.png e <id>_glowmask.png BYTE A BYTE: das 24 numeradas, conferidos pelo manifesto da coleção; das que
   vieram depois (NOVOS), tirados do zip de cada uma, conferido pela ficha dela; das primeiras formas, do zip da leva dela (três na V2,
   cinco na V1), conferido pelo manifesto de cada uma; dos dez da leva do mar e do Nidhárok (DEZ_NOVOS), do mesmo jeito. Modelo e textura aprovados nunca são reescritos aqui (menos a escala das peças
   do Cocórvolt V7.1: ESCALA_DAS_PECAS).
2. Tira dos clipes aprovados o que as animações novas aproveitam: a pose de descanso, o olho fechado e o movimento dos efeitos
   (fogo, corvos, coroa...), em ferramentas/animacao/base/<id>.json (ver animacao/mestre/base.py). O que o pacote não traz, como a
   pose de dormir, vem do gerador antigo (ferramentas/animacao/galo.py, danca.py e trabalho.py), numa pasta que se apaga no fim.
3. Chama ferramentas/animacao/mestre/gerar_galetos.py, que faz TODOS os clipes do jogo em <id>.animation.json e a ficha deles em
   galetocraft_dados/animacoes.json (duração, velocidade em que o pé não patina, anel de estrelas, espaço da dança). Aqui só entram
   nela as cores das penas que ele solta quando se sacode.
4. Ovo gerador e nomes das espécies que ainda não tinham.
"""
import hashlib, json, math, re, subprocess, sys, tempfile, unicodedata, zipfile
from pathlib import Path

AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parent
sys.path[:0] = [str(AQUI / "animacao"), str(AQUI)]
import numpy as np
import adicionar_palpebras, bedrock, estilo, mascara_de_brilho
from estilo import Animacao, _n
from rig import Rig
from galo import Gerador
from gerar import ASSETS, perfil
from danca import dancar
from trabalho import trabalhar

APROVADOS = RAIZ / "modelos/aprovados"
DADOS = RAIZ / "galetocraft/src/main/resources/galetocraft_dados"
FPS = 20                       # amostragem dos clipes convertidos (os aprovados são animados de 0,05 em 0,05 s)
TOL = {"rotation": 0.05, "position": 0.005, "scale": 0.001}   # erro aceito ao tirar keyframes redundantes
LACOS = ("idle", "walk", "corrida", "briga")
PADRAO = {"rotation": (0.0, 0.0, 0.0), "position": (0.0, 0.0, 0.0), "scale": (1.0, 1.0, 1.0)}
# nome do gerador -> nome no jogo
DO_GERADOR = {"cry": "cantar", "status": "exibir", "faint": "desmaio", "levantar": "levantar", "quirk_ciscar": "ciscar",
              "quirk_sacudir": "sacudir", "quirk_olhar": "olhar"}
FLUTUA = {"libeloco", "wukoco"}   # não alcançam o chão para ciscar
# Aprovados depois da coleção numerada, na ordem em que chegaram: o manifesto dela só cobre #001 a #024, e cada um traz a sua
# ficha (.md) e o seu zip. O número é o do Galetário de hoje: o dono ainda pode trocar.
NOVOS = [(25, "garnaparte", "Garnaparte", "V7_2"), (26, "karakanto", "Karakanto", "V7_2"), (27, "alvorante", "Alvorante", "V7_2"),
         (28, "esporacus", "Esporacus", "V7_3"), (29, "kintsugema", "Kintsugema", "V7_3"), (30, "cisnevao", "Cisnevão", "V7_5"),
         (31, "corveu", "Corvéu", "V7_5"), (32, "alectarion", "Alectarion", "V7_5")]
# As primeiras formas (28/12/2026): cada leva vem num zip só, e cada uma traz o manifesto dela, com o SHA-256 de cada recurso.
PRIMEIRAS_FORMAS = [(33, "cinerim", "Cinerim", "V2", "Iniciais"), (34, "marulino", "Marulino", "V2", "Iniciais"), (35, "oleana", "Oleana", "V2", "Iniciais"),
                    (36, "dunico", "Dunico", "V1", "Cinco_Iniciais"), (37, "ventisco", "Ventisco", "V1", "Cinco_Iniciais"), (38, "trovim", "Trovim", "V1", "Cinco_Iniciais"),
                    (39, "cisneve", "Cisneve", "V1", "Cinco_Iniciais"), (40, "corvino", "Corvino", "V1", "Cinco_Iniciais")]

# Aprovados sem movimento nenhum além do efeito (a fumaça do Vésperon): corpo e textura vêm do pacote, conferidos pelo manifesto dele; todo
# o resto nasce no esqueleto-mestre, a partir da pose em que ele foi modelado.
SO_O_CORPO = [(41, "vesperon", "Vésperon", "V5", "fumaca")]

# Os dez de 31/12/2026: a turma do mar e o Nidhárok. Vêm em zips de dois ou três, cada um com o manifesto dele. O corpo de quase todos não tem
# perna de galo, e por isso o gerador antigo não passa por eles: pose de descanso, olho fechado e efeitos saem direto dos clipes aprovados.
DEZ_NOVOS = [(42, "tartugalo", "Tartugalo", "V1", "Tartugalo_Martelion_Morsgard"), (43, "polvoco", "Polvocó", "V1", "Polvoco_Baiaco"), (44, "baiaco", "Baiacó", "V1", "Polvoco_Baiaco"),
             (45, "martelion", "Martélion", "V1", "Tartugalo_Martelion_Morsgard"), (46, "morsgard", "Morsgard", "V1", "Tartugalo_Martelion_Morsgard"),
             (47, "medusiria", "Medusíria", "V1", "Medusiria_Abissolume"), (48, "abissolume", "Abissolume", "V1", "Medusiria_Abissolume"),
             (49, "glacibala", "Glacibala", "V1", "Glacibala_Orcarrasco"), (50, "orcarrasco", "Orcarrasco", "V1", "Glacibala_Orcarrasco"), (51, "nidharok", "Nidhárok", "V5", "Nidharok")]
# 02/01/2027: o Abissário, com o zip e o manifesto dele.
DEZ_NOVOS.append((52, "abissario", "Abissário", "V1", "Abissario"))
DIRETO = {id_ for _, id_, *_ in DEZ_NOVOS}
# Corpo novo de quem já estava na coleção numerada, aprovado só no visual, sem clipe nem máscara de brilho: modelo e textura vêm byte a byte
# destes arquivos, todo movimento nasce no esqueleto-mestre e a máscara sai da própria textura (mascara_de_brilho.py).
CORPO_NOVO = {"pirococo": {"geometria": ("Pirococo_V10.geo.json", "3b4ac101c2d925db6c75c096e8cfde4c2f5de67323b0ffe7795de84ba1f7267b"),
                           "textura": ("Pirococo_V10.png", "9c5352ed2042aaaca91dea795e9000702cb46ffd404b55c7fc201f0e91c108d9")}}

# ---------------------------------------------------------------- leitura
def valor(anim, osso, canal, t):
    c = anim.ossos.get(osso, {}).get(canal)
    if c is None: return PADRAO[canal]
    return tuple(c.valor(t, {"anim_time": t, "life_time": t}))

def instantes(dur, fps=FPS):
    n = max(2, round(dur * fps))
    return [dur * i / n for i in range(n + 1)]

def media(anim, osso, canal):
    ts = instantes(anim.duracao, 40)[:-1]
    vs = [valor(anim, osso, canal, t) for t in ts]
    return tuple(sum(v[k] for v in vs) / len(vs) for k in range(3))

# ---------------------------------------------------------------- escrita
def reduzir(pontos, tol):
    """Tira keyframes que a reta entre os vizinhos já reproduz (Ramer-Douglas-Peucker por componente)."""
    if len(pontos) <= 2: return pontos
    (t0, a), (t1, b) = pontos[0], pontos[-1]
    pior, i_pior = -1.0, 0
    for i in range(1, len(pontos) - 1):
        t, v = pontos[i]; f = (t - t0) / (t1 - t0)
        erro = max(abs(v[k] - (a[k] + (b[k] - a[k]) * f)) for k in range(3))
        if erro > pior: pior, i_pior = erro, i
    if pior <= tol: return [pontos[0], pontos[-1]]
    return reduzir(pontos[:i_pior + 1], tol)[:-1] + reduzir(pontos[i_pior:], tol)

def keyframes(pontos, canal):
    pontos = reduzir(pontos, TOL[canal])
    if all(max(abs(v[k] - pontos[0][1][k]) for k in range(3)) < 1e-9 for _, v in pontos):
        return [_n(x) for x in pontos[0][1]]                       # constante: vetor fixo
    return {f"{_n(t)}": [_n(x) for x in v] for t, v in pontos}

def nula(canal, v):
    p = PADRAO[canal]
    return max(abs(v[k] - p[k]) for k in range(3)) < TOL[canal]

# ---------------------------------------------------------------- pálpebras (um osso só: 'palpebras', ou 'piscar' nas primeiras formas)
def palpebra_fechada(rig, anims, idle):
    """Como o idle aprovado fecha os olhos: (osso, canal, aberto, fechado). O modelo esconde as pálpebras um pouco atrás da
    superfície do olho e pisca empurrando o osso para a frente (posição) ou inchando-o (escala)."""
    n = rig.palpebra_unica
    if not n or n not in anims[idle].ossos: return None
    a = anims[idle]; melhor = None
    for canal in ("position", "scale"):
        if canal not in a.ossos[n]: continue
        aberto = valor(a, n, canal, 0.0)
        for i in range(int(a.duracao * 100) + 1):
            v = valor(a, n, canal, i / 100)
            d = max(abs(v[k] - aberto[k]) for k in range(3))
            if d > 1e-4 and (melhor is None or d > melhor[0]): melhor = (d, n, canal, aberto, v)
    return melhor and melhor[1:]

def olhos(anim, olho, pontos, aditiva):
    """pontos: {tempo: 0 aberto .. 1 fechado}, em degraus (o olho fecha de uma vez, como no Cobblemon)."""
    if not olho: return
    osso, canal, aberto, fechado = olho
    def v(f):
        if aditiva:
            return tuple((fechado[k] / aberto[k]) ** f if canal == "scale" else (fechado[k] - aberto[k]) * f for k in range(3))
        return tuple(aberto[k] + (fechado[k] - aberto[k]) * f for k in range(3))
    chaves, ant = {}, None
    for t in sorted(pontos):
        f = pontos[t]
        if ant is None or f == ant: chaves[f"{_n(t)}"] = [_n(x) for x in v(f)]
        else: chaves[f"{_n(t)}"] = {"pre": [_n(x) for x in v(ant)], "post": [_n(x) for x in v(f)]}
        ant = f
    anim.ossos.setdefault(osso, {})[canal] = chaves

# ---------------------------------------------------------------- conversões
def aditiva(nome, anim, rig, bases):
    """Golpe de pose inteira -> diferença aditiva. bases: os laços que tocam por baixo (decidem a referência)."""
    T = anim.duracao; ts = instantes(T)
    a = Animacao(nome, _n(T), laco=False)
    for osso, canais in anim.ossos.items():
        if not rig.tem(osso): continue
        saida = {}
        for canal in ("rotation", "position", "scale"):
            if canal not in canais: continue
            no_laco = any(canal in b.ossos.get(osso, {}) for b in bases)
            v0, vT = valor(anim, osso, canal, 0.0), valor(anim, osso, canal, T)
            pts = []
            for t in ts:
                v = valor(anim, osso, canal, t); f = t / T if T else 0
                ref = tuple(v0[k] + (vT[k] - v0[k]) * f for k in range(3)) if no_laco else PADRAO[canal]
                if canal == "scale":
                    d = tuple(v[k] / ref[k] if abs(ref[k]) > 1e-6 else 1.0 for k in range(3))
                else:
                    d = tuple(v[k] - ref[k] for k in range(3))
                pts.append((t, d))
            if all(nula(canal, d) for _, d in pts): continue
            saida[canal] = pts
        if not saida: continue
        rep = rig.repouso(osso)
        rot = saida.get("rotation") or [(0.0, (0.0, 0.0, 0.0)), (T, (0.0, 0.0, 0.0))]
        saida["rotation"] = [(t, tuple(d[k] + rep[k] for k in range(3))) for t, d in rot]   # compensação do repouso
        a.ossos[osso] = {c: keyframes(p, c) for c, p in saida.items()}
    return a

def sono(rig, anims, idle, gerado, olho):
    a = por_cima("dormir", rig, anims[idle], gerado, 10)
    olhos(a, olho, {0: 1}, aditiva=False)
    return a

def por_cima(nome, rig, base, gerado, fps):
    """Pose média do idle aprovado + um laço do gerador (os dois em offsets da pose de montagem)."""
    g = bedrock.Animacao(nome, gerado.json("x")[1])
    T = g.duracao; ts = instantes(T, fps)
    a = Animacao(nome, _n(T))
    for osso in dict.fromkeys(list(base.ossos) + list(g.ossos)):
        if not rig.tem(osso) or osso == rig.palpebra_unica: continue
        canais = {}
        for canal in ("rotation", "position", "scale"):
            if canal not in base.ossos.get(osso, {}) and canal not in g.ossos.get(osso, {}): continue
            m = media(base, osso, canal) if canal in base.ossos.get(osso, {}) else PADRAO[canal]
            pts = []
            for t in ts:
                v = valor(g, osso, canal, t)
                pts.append((t, tuple(m[k] * v[k] if canal == "scale" else m[k] + v[k] for k in range(3))))
            canais[canal] = keyframes(pts, canal)
        if canais: a.ossos[osso] = canais
    return a

def acordado(dorme, olho):
    """A pose de dormir, de barriga no chão, com os olhos abertos: ele deitou porque quis. Pisca devagar, uma vez por volta."""
    a = Animacao("deitado", dorme.duracao)
    a.ossos = {o: c for o, c in dorme.ossos.items() if not olho or o != olho[0]}
    meio = 0.55 * a.duracao
    olhos(a, olho, {0: 0, meio: 1, meio + 0.3: 0, a.duracao: 0}, aditiva=False)
    return a

def sono_em_pe(repouso, olho):
    """O 'repouso' aprovado, sem mudar nada nele, de olhos fechados e com a cabeça baixa."""
    a = Animacao("dormir", _n(repouso.duracao))
    baixa = {"pescoco": 8, "cabeca": 16}
    for osso, canais in repouso.ossos.items():
        if olho and osso == olho[0]: continue
        a.ossos[osso] = {}
        for canal in canais:
            graus = baixa.get(osso, 0) if canal == "rotation" else 0
            pts = [(t, tuple(v + (graus if k == 0 else 0) for k, v in enumerate(valor(repouso, osso, canal, t))))
                   for t in instantes(repouso.duracao, 10)]
            a.ossos[osso][canal] = keyframes(pts, canal)
    olhos(a, olho, {0: 1}, aditiva=False)
    return a

def bicada(rig, ciscar):
    """O gerador soma 118 graus (corpo, pescoço e cabeça) na bicada: em quem é ereto a cabeça entrava no peito. Com o
    pescoço e a cabeça a 70%, o bico aponta para o chão."""
    for osso in ("pescoco", "cabeca"):
        if not rig.tem(osso) or "rotation" not in ciscar.ossos.get(osso, {}): continue
        rep = rig.repouso(osso)[0]
        for chave in ciscar.ossos[osso]["rotation"].values():
            for v in ([chave[k] for k in ("pre", "post") if k in chave] if isinstance(chave, dict) else [chave]):
                v[0] = _n(rep + (v[0] - rep) * 0.7)

# ---------------------------------------------------------------- ovo gerador e nomes
def ovo(textura, destino):
    """Ovo 16x16 com as cores da textura (fundo = a mais comum; pintas = a mais viva que contrasta), sombreado."""
    from PIL import Image
    import numpy as np
    rgba = np.asarray(Image.open(textura).convert("RGBA")).reshape(-1, 4)
    px = [tuple(int(c) for c in p[:3]) for p in rgba if p[3] > 200]
    q = Image.new("RGB", (len(px), 1)); q.putdata(px)
    q = q.quantize(colors=8, method=Image.Quantize.MEDIANCUT)
    pal = q.getpalette(); cont = sorted(q.getcolors(), reverse=True)
    cores = [tuple(pal[i * 3:i * 3 + 3]) for _, i in cont]
    def dist(a, b): return sum((a[k] - b[k]) ** 2 for k in range(3)) ** 0.5
    def viva(c): return max(c) - min(c) + 0.3 * sum(c) / 3
    fundo = cores[0]                                                   # a cor que mais aparece
    outras = [c for c in cores[1:] if dist(c, fundo) > 90]
    pinta = max(outras, key=viva) if outras else (40, 40, 40)          # a mais viva das que contrastam
    def tom(c, k): return tuple(max(0, min(255, int(x * k))) for x in c) + (255,)
    ovo_img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    meio_x, meio_y, a, b = 7.5, 9.0, 5.6, 6.6
    pintas = {(5, 5), (6, 5), (9, 7), (10, 7), (10, 8), (5, 10), (6, 10), (6, 11), (9, 12), (10, 12), (8, 3), (4, 8)}
    for y in range(16):
        for x in range(16):
            dy = (y + 0.5 - meio_y) / b
            larg = a * (1 + 0.12 * dy) if dy < 0 else a
            dx = (x + 0.5 - meio_x) / larg
            r = dx * dx + dy * dy
            if r > 1: continue
            c = pinta if (x, y) in pintas else fundo
            luz = 1.15 if (dx < -0.25 and dy < -0.2) else 1.0
            sombra = 0.78 if (dx > 0.45 or dy > 0.6) else 1.0
            ovo_img.putpixel((x, y), tom(c, luz * sombra * (0.7 if r > 0.8 else 1.0)))
    ovo_img.save(destino)

def idiomas(id_, nome):
    for arq, item in (("pt_br", f"Ovo Gerador de {nome}"), ("en_us", f"{nome} Spawn Egg")):
        c = ASSETS / f"lang/{arq}.json"
        d = json.loads(c.read_text(encoding="utf-8") or "{}")
        if d.get(f"entity.galetocraft.{id_}") == nome: continue
        d[f"entity.galetocraft.{id_}"] = nome
        d[f"item.galetocraft.{id_}_spawn_egg"] = item
        c.write_text(json.dumps(d, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

def item_ovo(id_, textura):
    nome = f"{id_}_spawn_egg"
    (ASSETS / "items").mkdir(parents=True, exist_ok=True)
    (ASSETS / "models/item").mkdir(parents=True, exist_ok=True)
    (ASSETS / "textures/item").mkdir(parents=True, exist_ok=True)
    (ASSETS / f"items/{nome}.json").write_text(json.dumps(
        {"model": {"type": "minecraft:model", "model": f"galetocraft:item/{nome}"}}, indent=2) + "\n", encoding="utf-8")
    (ASSETS / f"models/item/{nome}.json").write_text(json.dumps(
        {"parent": "minecraft:item/generated", "textures": {"layer0": f"galetocraft:item/{nome}"}}, indent=2) + "\n", encoding="utf-8")
    ovo(textura, ASSETS / f"textures/item/{nome}.png")

# ---------------------------------------------------------------- passada: medidas e corrida
def _matriz(pivo, rot, pos=(0, 0, 0), esc=(1, 1, 1)):
    x, y, z = [math.radians(a) for a in rot]
    X = np.array([[1, 0, 0], [0, math.cos(x), -math.sin(x)], [0, math.sin(x), math.cos(x)]])
    Y = np.array([[math.cos(y), 0, math.sin(y)], [0, 1, 0], [-math.sin(y), 0, math.cos(y)]])
    Z = np.array([[math.cos(z), -math.sin(z), 0], [math.sin(z), math.cos(z), 0], [0, 0, 1]])
    m = np.eye(4); m[:3, :3] = Z @ Y @ X @ np.diag(esc); p = np.array(pivo, float)
    m[:3, 3] = p + np.array(pos) - m[:3, :3] @ p
    return m

def _pontos_do_pe(rig, pe):
    """Cantos dos cubos do pé e do que está preso nele (dedos, garras), na pose de montagem."""
    ossos, fila = [], [pe]
    while fila:
        n = fila.pop(); ossos.append(n); fila += rig.filhos.get(n, [])
    pts = {}
    for n in ossos:
        for c in rig.ossos[n]["cubos"]:
            m = _matriz(c["pivo"], c["rot"])
            for x in (c["de"][0], c["ate"][0]):
                for y in (c["de"][1], c["ate"][1]):
                    for z in (c["de"][2], c["ate"][2]): pts.setdefault(n, []).append((m @ np.array([x, y, z, 1]))[:3])
    return {n: np.array(p) for n, p in pts.items()}

def pe_no_ciclo(rig, anim, n=24):
    """Por lado: (y mais baixo, z médio) do pé em n+1 instantes do ciclo, em unidades do modelo."""
    saida = {}
    for lado, pe in rig.pes.items():
        pts = _pontos_do_pe(rig, pe)
        if not pts: continue
        linha = []
        for i in range(n + 1):
            am = anim.amostrar(anim.duracao * i / n * 0.9999)
            def mundo(osso):
                o = rig.ossos[osso]; r, p, s = am.get(osso, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
                m = _matriz(o["pivo"], [o["rot"][k] + r[k] for k in range(3)], p, s)
                return mundo(o["pai"]) @ m if o["pai"] else m
            q = np.concatenate([(mundo(b) @ np.c_[P, np.ones(len(P))].T)[:3].T for b, P in pts.items()])
            linha.append((float(q[:, 1].min()), float(q[:, 2].mean())))
        saida[lado] = linha
    return saida


def corrida(rig, walk):
    """Corrida a partir do walk aprovado, com a receita das corridas aprovadas (medida em Esporocó, Cocórak, Faíscocó):
    ciclo de 0,65 s, coxa 1/3 mais aberta (o pé contragira o mesmo tanto e continua plano), corpo +2,5° e peito +4,5°
    para a frente, cabeça -5° (continua olhando reto). A altura de cada perna é refeita pela geometria: o pé apoia no
    mesmo chão do walk e levanta 40% a mais."""
    T = 0.65; esc = T / walk.duracao; n = 16
    a = Animacao("corrida", T)
    coxas = {}                                              # osso que gira a perna -> osso do pé
    for lado, pe in rig.pes.items():
        o = pe; cadeia = []
        while o: cadeia.append(o); o = rig.ossos[o]["pai"]
        giram = [o for o in cadeia[1:] if "rotation" in walk.ossos.get(o, {}) and o.startswith(("coxa", "perna"))]
        if giram: coxas[giram[0]] = pe
    soma_x = {rig.papel.get("corpo"): 2.5, rig.papel.get("peito"): 4.5, rig.papel.get("cabeca"): -5.0}
    pts = {}
    for osso, canais in walk.ossos.items():
        if not rig.tem(osso): continue
        for canal in canais:
            linha = []
            for i in range(n + 1):
                t = walk.duracao * i / n
                v = list(valor(walk, osso, canal, t))
                if canal == "rotation":
                    if osso in coxas: v[0] *= 1.33
                    for c, pe in coxas.items():
                        if osso == pe: v[0] -= 0.33 * valor(walk, c, "rotation", t)[0]
                    v[0] += soma_x.get(osso, 0)
                linha.append((t * esc, tuple(v)))
            pts[osso, canal] = linha
    def montar():
        a.ossos = {}
        for (osso, canal), linha in pts.items(): a.ossos.setdefault(osso, {})[canal] = keyframes(linha, canal)
        return bedrock.Animacao("corrida", a.json("x")[1])
    antes = pe_no_ciclo(rig, walk, n)
    for coxa, pe in coxas.items():                          # acerta a altura do pé (2 passadas: a cadeia não é linear)
        lado = next(l for l, p in rig.pes.items() if p == pe)
        chao = min(y for y, _ in antes[lado])
        pts.setdefault((coxa, "position"), [(T * i / n, (0.0, 0.0, 0.0)) for i in range(n + 1)])
        for _ in range(2):
            agora = pe_no_ciclo(rig, montar(), n)[lado]
            pts[coxa, "position"] = [(t, (v[0], v[1] + (chao + 1.4 * (antes[lado][i][0] - chao)) - agora[i][0], v[2]))
                                     for i, (t, v) in enumerate(pts[coxa, "position"])]
    montar()
    return a

def queda_do_chao(rig, clipe, solo, caido, minimo=-math.inf):
    """O gerador calcula a queda a partir da pose de montagem (o Wukocó em cima da nuvem), mas ele desmaia no chão, com o
    'solo' por baixo, que já o baixa: devolve essa descida na mesma medida em que o corpo cai, para ele não afundar. No
    'levantar' é o mesmo, ao contrário. caido: o instante do clipe em que ele está deitado; minimo: 0 = o pulo não conta."""
    acima, osso = [], rig.ossos["corpo"]["pai"]
    while osso: acima.append(osso); osso = rig.ossos[osso]["pai"]
    desce = {o: media(solo, o, "position")[1] for o in acima if "position" in solo.ossos.get(o, {})}
    fim = bedrock.Animacao("queda", clipe.json("x")[1])
    total = valor(fim, "corpo", "position", caido)[1]
    for osso, y in desce.items():
        if abs(y) > 1 and osso not in clipe.ossos:
            linha = [(t, (0.0, -y * max(minimo, valor(fim, "corpo", "position", t)[1] / total), 0.0)) for t in instantes(clipe.duracao)]
            clipe.ossos[osso] = {"position": keyframes(linha, "position")}


def penas(geo, textura, rig):
    """As cores das penas que se soltam quando ele se sacode: as que mais aparecem no corpo, nas asas e na cauda."""
    from PIL import Image
    g = json.loads(Path(geo).read_text(encoding="utf-8"))["minecraft:geometry"][0]
    img = Image.open(textura).convert("RGBA")
    k = img.size[0] / g["description"]["texture_width"]
    def emplumado(o):
        while o:
            if o in rig.asas.values() or o in (rig.papel.get("cauda"), rig.papel.get("corpo"), "tronco", "volume"): return True
            if o in (rig.papel.get("cabeca"), *rig.pernas.values()): return False
            o = rig.ossos[o]["pai"]
        return False
    px = []
    for o in g["bones"]:
        if not emplumado(o["name"]) or "_brilho" in o["name"]: continue
        for c in o.get("cubes", []):
            for f in c["uv"].values() if isinstance(c["uv"], dict) else ():
                (u, v), (w, h) = f["uv"], f["uv_size"]
                x0, x1, y0, y1 = (int(a * k) for a in (min(u, u + w), max(u, u + w), min(v, v + h), max(v, v + h)))
                px += [tuple(int(a) for a in p[:3]) for p in np.asarray(img.crop((x0, y0, x1, y1))).reshape(-1, 4) if p[3] > 200]
    q = Image.new("RGB", (len(px), 1)); q.putdata(px)
    q = q.quantize(colors=10, method=Image.Quantize.MEDIANCUT)
    pal = q.getpalette()
    cores = [tuple(pal[i * 3:i * 3 + 3]) for _, i in sorted(q.getcolors(), reverse=True)]
    fica = [cores[0]]
    for c in cores[1:]:                                                 # as mais comuns que se distinguem entre si
        if len(fica) < 3 and all(sum((a - b) ** 2 for a, b in zip(c, d)) ** 0.5 > 60 for d in fica): fica.append(c)
    return ["#%02X%02X%02X" % c for c in fica]

# ---------------------------------------------------------------- tudo
def sha(dado): return hashlib.sha256(dado).hexdigest()

def sem_acento(nome): return unicodedata.normalize("NFD", nome).encode("ascii", "ignore").decode()     # nos arquivos é Cisnevao, Corveu

def modelos():
    numerados = json.loads((APROVADOS / "manifesto.json").read_text(encoding="utf-8"))["modelos"]
    return numerados + [{"numero": f"#{n:03d}", "id": id_, "nome": nome, "ficha": f"{sem_acento(nome)}_{v}.md",
                         "zip": f"Galetocraft_{sem_acento(nome)}_{v}_MC1.21.11.zip"} for n, id_, nome, v in NOVOS] + [
        {"numero": f"#{n:03d}", "id": id_, "nome": nome, "manifesto": f"{sem_acento(nome)}_{v}_manifesto.json",
         "zip": f"Galetocraft_{leva}_{v}_MC1.21.11.zip"} for n, id_, nome, v, leva in PRIMEIRAS_FORMAS + DEZ_NOVOS] + [
        {"numero": f"#{n:03d}", "id": id_, "nome": nome, "manifesto": f"{sem_acento(nome)}_{v}_manifesto.json", "efeito": efeito,
         "zip": f"Galetocraft_{sem_acento(nome)}_{v}_MC1.21.11.zip"} for n, id_, nome, v, efeito in SO_O_CORPO]

# O pacote do Cocórvolt V7.1 saiu com as peças a 12,5 unidades por metro e as dobradiças e os movimentos a 20: a asa, a cabeça e
# as plaquinhas giravam longe do corpo e se soltavam dele. No GLB aprovado está tudo a 20. Aqui só as peças crescem até lá (a
# altura no jogo continua a da caixa); textura, máscara e animações seguem idênticas às aprovadas.
ESCALA_DAS_PECAS = {"cocorvolt": 20 / 12.5}

def acertar_escala(dado, k):
    geo = json.loads(dado)
    for osso in geo["minecraft:geometry"][0]["bones"]:
        for cubo in osso.get("cubes", []):
            for campo in ("origin", "size", "pivot"):
                if campo in cubo: cubo[campo] = [round(v * k, 5) for v in cubo[campo]]
            if "inflate" in cubo: cubo["inflate"] = round(cubo["inflate"] * k, 5)
    return json.dumps(geo, ensure_ascii=False, separators=(",", ":")).encode("utf-8")

def arquivos(m):
    """(o que vai para o mod, destino, sha256) dos 4 recursos da espécie, depois de conferidos com os aprovados."""
    if m["id"] in CORPO_NOVO:
        for tipo, (nome, soma) in CORPO_NOVO[m["id"]].items():
            dado = (APROVADOS / nome).read_bytes()
            if sha(dado) != soma: raise SystemExit(f"{nome}: não é o arquivo aprovado")
            yield dado, ASSETS / (f"geckolib/models/entity/{m['id']}.geo.json" if tipo == "geometria" else f"textures/entity/{m['id']}.png"), soma
        return
    if "recursos" in m:
        for tipo, r in m["recursos"].items():
            dado = (APROVADOS / r["arquivo"]).read_bytes()
            if sha(dado) != r["sha256"]: raise SystemExit(f"{r['arquivo']}: não confere com o manifesto")
            if tipo == "geometria" and m["id"] in ESCALA_DAS_PECAS: dado = acertar_escala(dado, ESCALA_DAS_PECAS[m["id"]])
            yield dado, RAIZ / "galetocraft" / r["destino_sugerido"], sha(dado)
        return
    pacote = APROVADOS / m["zip"]
    if "manifesto" in m:
        with zipfile.ZipFile(pacote) as z:
            for r in json.loads((APROVADOS / m["manifesto"]).read_text(encoding="utf-8"))["recursos"].values():
                dado = z.read(r["arquivo"].removeprefix("recursos/"))
                if sha(dado) != r["sha256"]: raise SystemExit(f"{r['arquivo']}: não confere com {m['manifesto']}")
                yield dado, RAIZ / "galetocraft" / r["destino_sugerido"], sha(dado)
        return
    if sha(pacote.read_bytes()) not in (APROVADOS / m["ficha"]).read_text(encoding="utf-8"):
        raise SystemExit(f"{pacote.name}: não confere com a ficha {m['ficha']}")
    with zipfile.ZipFile(pacote) as z:
        for nome in (f"geckolib/models/entity/{m['id']}.geo.json", f"geckolib/animations/entity/{m['id']}.animation.json",
                     f"textures/entity/{m['id']}.png", f"textures/entity/{m['id']}_glowmask.png"):
            dado = z.read(f"assets/galetocraft/{nome}")
            yield dado, ASSETS / nome, sha(dado)

def animado(destino): return destino.name.endswith(".animation.json")      # as animações aprovadas ficam no pacote: as do jogo são geradas

def so_palpebras(nome):
    """O arquivo do mod é o aprovado, com o osso das pálpebras a mais (modelo) ou com elas pintadas num canto que era transparente (textura)?"""
    d = RAIZ / nome; dado = next(x for m in modelos() for x, dest, _ in arquivos(m) if dest == d)
    if d.suffix == ".json":
        novo, velho = json.loads(d.read_bytes()), json.loads(dado); g = novo["minecraft:geometry"][0]; g["bones"] = [b for b in g["bones"] if b["name"] != "palpebras"]; return novo == velho
    import io
    import numpy as np
    from PIL import Image
    novo, velho = (np.array(Image.open(io.BytesIO(x)).convert("RGBA")) for x in (d.read_bytes(), dado)); return novo.shape == velho.shape and not velho[(novo != velho).any(-1)][..., 3].any()

def conferir():
    do_mod = [(d, s) for m in modelos() for _, d, s in arquivos(m) if not animado(d)]; total = len(do_mod)
    erros = [str(d.relative_to(RAIZ)) for d, s in do_mod if not d.exists() or sha(d.read_bytes()) != s]
    com = [e for e in erros if Path(e).name.split(".")[0] in adicionar_palpebras.PLACAS and so_palpebras(e)]; erros = [e for e in erros if e not in com]
    print(f"{total - len(erros)} de {total} recursos do mod conferem com os aprovados" + (f" ({len(com)} só com as pálpebras a mais)" if com else ""))
    for e in erros: print("  DIFERENTE:", e)
    return not erros

def alturas():
    """Altura da caixa de colisão de cada espécie, lida do registro Java (o modelo é escalado para ela)."""
    import re
    texto = (RAIZ / "galetocraft/src/main/java/br/galetocraft/registro/ModEntidades.java").read_text(encoding="utf-8")
    return {i: float(h) for i, h in re.findall(r'galo\("(\w+)",\s*[\d.]+f?,\s*([\d.]+)f?', texto)} | {
        i: float(h) for linha in re.findall(r"DESENHO = Map\.of\((.*?)\);", texto) for i, h in re.findall(r'"(\w+)", ([\d.]+)f', linha)}      # quem é desenhado maior que a caixa

def integrar(m, altura):
    id_ = m["id"]
    pasta = Path(tempfile.mkdtemp(prefix="galeto_"))
    for dado, destino, _ in arquivos(m):
        if animado(destino): destino = pasta / destino.name
        destino.parent.mkdir(parents=True, exist_ok=True)
        destino.write_bytes(dado)
    geo = ASSETS / f"geckolib/models/entity/{id_}.geo.json"
    if id_ in CORPO_NOVO: mascara_de_brilho.gravar(id_)
    if (id_ in DIRETO or id_ in CORPO_NOVO or "efeito" in m) and id_ in adicionar_palpebras.PLACAS: adicionar_palpebras.em_placas(id_, True)      # veio sem pálpebra: ganha duas placas finas por cima do olho, que só aparecem na piscada
    rig = Rig(geo)
    if id_ in CORPO_NOVO:
        (AQUI / f"animacao/base/{id_}.json").write_text(json.dumps({"_aviso": "Ele parado na pose em que foi modelado; a pálpebra é a acrescentada.", "animations": {
            "idle": {"loop": True, "animation_length": 1.0, "bones": {}}, "piscar": piscada(id_)}}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        return fechar(m, pasta, geo, rig, "corpo novo: tudo nasce no esqueleto-mestre")
    anims = bedrock.carregar_animacoes(pasta / f"{id_}.animation.json")
    if "efeito" in m:
        cru = json.loads((pasta / f"{id_}.animation.json").read_text(encoding="utf-8"))["animations"][f"animation.{id_}.{m['efeito']}"]
        (AQUI / f"animacao/base/{id_}.json").write_text(json.dumps({"_aviso": "Ele parado na pose em que foi modelado, com o efeito aprovado; a pálpebra é a acrescentada.", "animations": {
            "idle": cru, "piscar": piscada(id_)}}, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        return fechar(m, pasta, geo, rig, "só o corpo: tudo nasce no esqueleto-mestre")
    if id_ in DIRETO: return fechar(m, pasta, geo, rig, direto(pasta, id_, anims))
    gera = Gerador(rig, perfil(id_))
    gerador = {a.nome: a for a in gera.todas()}
    olho = palpebra_fechada(rig, anims, "idle")
    saida = []
    if "corrida" not in anims: saida.append(corrida(rig, anims["walk"]))
    saida.append(sono_em_pe(anims["repouso"], olho) if "repouso" in anims else sono(rig, anims, "idle", gerador["sleep"], olho))
    pisca = Animacao("piscar", 0.1667, laco=False)
    olhos(pisca, olho, {0: 1, 0.125: 1, 0.1667: 0}, aditiva=False)
    saida.append(pisca)
    bases = [anims[n] for n in LACOS if n in anims]
    for n in ("dor", "ataque"): saida.append(aditiva(f"{n}_somado", anims[n], rig, bases))
    for de, para in DO_GERADOR.items():
        if para == "ciscar" and id_ in FLUTUA: continue
        a = gerador[de]
        if para == "ciscar": bicada(rig, a)
        if de == "faint": olhos(a, olho, {0: 0, 0.3: 1, 0.42: 0, 0.55: 1, 2.0: 1}, aditiva=True)
        if de == "faint" and "solo" in anims: queda_do_chao(rig, a, anims["solo"], a.duracao)
        if de == "levantar": olhos(a, olho, dict(gera.olhos_do_levantar()), aditiva=True)
        if de == "levantar" and "solo" in anims: queda_do_chao(rig, a, anims["solo"], 0.0, minimo=0.0)
        if de == "quirk_olhar": olhos(a, olho, {0: 0, 1.32: 1, 1.48: 0, 3.0: 0}, aditiva=True)
        a.nome = para
        saida.append(a)
    danca, espaco = dancar(rig, anims, altura)
    saida += danca
    saida.append(acordado(next(a for a in saida if a.nome == "dormir"), olho))
    for a, fechados in trabalhar(id_, rig, anims, altura) + trabalhar(id_, rig, anims, altura, ["bocejar"]):
        if fechados: olhos(a, olho, {0: 0, **{t: f for de, ate in fechados for t, f in ((de, 1), (ate, 0))}, a.duracao: 0}, aditiva=True)
        saida.append(a)
    # o voo aprovado do Alvorante sobe e pousa (não é um laço): para ficar no ar ele esvoaça como os outros
    if "voo" not in anims or not anims["voo"].loop:
        a = por_cima("esvoacar", rig, anims["idle"], gera.esvoacar(), 60)
        olhos(a, olho, {0: 0}, aditiva=False)
        saida.append(a)
    olhos(gerador["nota"], olho, {0: 0, 0.2: 1, 1.0: 0, 1.2: 0}, aditiva=True)
    olhos(gerador["desafina"], olho, {0: 0, 0.12: 1, 0.26: 0, 0.42: 1, 0.6: 0, 2.0: 0}, aditiva=True)
    saida += [gerador["nota"], gerador["desafina"]]
    estilo.salvar(pasta / f"{id_}_vida.animation.json", id_, saida)
    sys.path.insert(0, str(AQUI / "animacao/mestre"))
    import base
    (AQUI / f"animacao/base/{id_}.json").write_text(json.dumps(base.enxuta(pasta, ASSETS, id_), ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    return fechar(m, pasta, geo, rig, f"{len(anims)} clipes aprovados{'' if olho else '  SEM PISCAR'}")

def piscada(id_):
    """O clipe de piscar de quem ganhou as placas de pálpebra: elas andam para fora da cara e voltam."""
    fora = [0, 0, -adicionar_palpebras.PLACAS[id_]["abre"]]
    return {"animation_length": .1667, "bones": {"palpebras": {"position": {"0": fora, "0.125": fora, "0.167": {"pre": fora, "post": [0, 0, 0]}}}}}

def direto(pasta, id_, anims):
    """Pose de descanso, olho fechado e efeitos, tirados só dos clipes aprovados."""
    sys.path.insert(0, str(AQUI / "animacao/mestre"))
    import base
    parado = anims["idle"]; fechado = {}
    for osso in dict.fromkeys(o for a in anims.values() for o in a.ossos if re.fullmatch(r"palpebras|piscar(_[de])?|pisca_[de]", o)):
        melhor = (0, None)                                      # o instante, em qualquer clipe, em que a pálpebra está mais longe de onde descansa
        for a in anims.values():
            for canal in ("position", "scale"):
                if canal not in a.ossos.get(osso, {}): continue
                aberto = valor(parado, osso, canal, 0.0) if canal in parado.ossos.get(osso, {}) else PADRAO[canal]
                for t in instantes(a.duracao, 60):
                    v = valor(a, osso, canal, t); d = max(abs(v[k] - aberto[k]) for k in range(3))
                    if d > melhor[0] + 1e-6: melhor = (d, a, t)
        if melhor[1]: fechado[osso] = {c: [_n(round(x, 4)) for x in valor(melhor[1], osso, c, melhor[2])] for c in ("position", "scale") if c in melhor[1].ossos[osso]}
    if not fechado and id_ in adicionar_palpebras.PLACAS: fechado["palpebras"] = {"position": [0, 0, -adicionar_palpebras.PLACAS[id_]["abre"]]}
    vida = {"piscar": {"animation_length": .1667, "bones": {o: {c: {"0": v, "0.125": v, "0.1667": [_n(round(x, 4)) for x in (valor(parado, o, c, 0.0) if c in parado.ossos.get(o, {}) else PADRAO[c])]} for c, v in d.items()} for o, d in fechado.items()}}}
    if fechado: vida["dormir"] = {"loop": True, "animation_length": 1.0, "bones": {o: dict(d) for o, d in fechado.items()}}
    (pasta / f"{id_}_vida.animation.json").write_text(json.dumps({"format_version": "1.8.0", "animations": {f"animation.{id_}.{n}": a for n, a in vida.items()}}), encoding="utf-8")
    (AQUI / f"animacao/base/{id_}.json").write_text(json.dumps(base.enxuta(pasta, ASSETS, id_), ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    return f"{len(anims)} clipes aprovados{'' if fechado else '  SEM PISCAR'}"

def fechar(m, pasta, geo, rig, recado):
    """Apaga a pasta de trabalho, faz o ovo gerador e o nome de quem ainda não tinha, e devolve as cores das penas."""
    id_ = m["id"]
    for f in pasta.iterdir(): f.unlink()
    pasta.rmdir()
    if not (ASSETS / f"textures/item/{id_}_spawn_egg.png").exists():
        item_ovo(id_, ASSETS / f"textures/entity/{id_}.png")
    idiomas(id_, m["nome"])
    print(f"{m['numero']} {id_}: {recado}")
    return {"penas": penas(geo, ASSETS / f"textures/entity/{id_}.png", rig)}

if __name__ == "__main__":
    if "--conferir" in sys.argv: sys.exit(0 if conferir() else 1)
    pedidos = [a for a in sys.argv[1:] if not a.startswith("--")]
    caixa = alturas()
    arq = DADOS / "animacoes.json"
    fichas = json.loads(arq.read_text(encoding="utf-8"))["especies"] if arq.exists() else {}
    for m in modelos():
        if pedidos and m["id"] not in pedidos: continue
        fichas[m["id"]] = fichas.get(m["id"], {}) | integrar(m, caixa[m["id"]])
    ordem = [m["id"] for m in modelos()]
    arq.write_text(json.dumps({"_aviso": "Gerado por ferramentas/integrar_aprovados.py e ferramentas/animacao/mestre/gerar_galetos.py. clipes = duração em ticks; andar e "
                               "correr = velocidade de chão (blocos/s) em que o pé não patina, na altura do jogo; estrelas = o "
                               "anel de estrelas em volta da cabeça de quem caiu (blocos: esquerda, cima, frente e raio); penas = "
                               "as cores das penas que voam quando ele se sacode; danca = quanto ele alcança dançando (blocos: para a "
                               "frente, para a frente durante a voltinha e para os lados).",
                               "especies": {i: fichas[i] for i in ordem if i in fichas}}, ensure_ascii=False, indent=1) + "\n",
                   encoding="utf-8")
    subprocess.run([sys.executable, str(AQUI / "animacao/mestre/gerar_galetos.py"), *pedidos], check=True)
    sys.exit(0 if conferir() else 1)

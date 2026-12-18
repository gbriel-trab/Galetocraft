"""Adapta uma entrega do GPT Astra (modelo + clipes + textura) ao Galetocraft e grava tudo no mod.

Uso:
  python ferramentas/animacao/adaptar_entrega.py <id> <pasta>   # a pasta tem <id>.geo.json, <id>.animation.json,
                                                                 # <id>.png e, se houver, <id>_glowmask.png
  python ferramentas/animacao/adaptar_entrega.py <id> <pasta> --so-animacoes   # não copia modelo nem textura

O GPT entrega clipes com nomes dele (idle, walk, corrida, briga, dor, ataque, ataque_investida...), todos de pose
INTEIRA, como se houvesse um controlador só. O mod pede os nomes do padrão Cobblemon e toca as ações num controlador
ADITIVO, por cima do laço de movimento (ver GaloEntity e docs/animacao/ESTUDO_ANIMACAO_COBBLEMON.md). Então:

0. Modelo: planos pintados dos dois lados ganham uma espessura mínima (engrossar_planos), senão a frente e o verso
   disputam os mesmos pixels no jogo e aparece uma grade de riscos.
   Peças que atrapalham no jogo (ex.: pena na frente dos olhos do Cocórak) são acertadas em AJUSTES_PECAS.
1. Laços (controlador "movimento", pose inteira, usados como vieram):
   ground_idle <- idle, ground_walk <- walk, ground_run <- corrida (ou o walk 1,6x mais rápido), battle_idle <- briga.
2. sleep: a pose média do idle do GPT + o sono do gerador (senta, recolhe a cabeça, respira devagar) + olhos fechados.
3. Golpes do GPT viram ADITIVOS: physical <- ataque, special <- ataque_investida, recoil <- dor. Cada osso guarda só
   a DIFERENÇA para a pose de onde o golpe parte (o GPT começa e termina os golpes na pose de briga), mais a
   compensação de repouso do GeckoLib (galo.Gerador.comp). Ossos de efeito que os laços não tocam (chamas, rastros,
   arcos elétricos, nuvens de esporos) contam a partir da pose de montagem: escondidos no laço, aparecem no golpe.
4. O que o GPT não fez sai do gerador (galo.py), já aditivo: cry, status, faint, quirk_ciscar, quirk_sacudir,
   quirk_olhar e o golpe que faltar. O piscar usa o osso único 'palpebras' do jeito que o idle do GPT pisca.
5. Ovo gerador 16x16 com as cores da textura e os nomes nos dois idiomas (NOMES abaixo).

O registro Java é à parte (ModEntidades: galo("<id>", largura, altura, ...)). A escala no jogo sai sozinha: o
GaloRenderer ajusta a altura do modelo à altura da caixa de colisão.
"""
import json, math, shutil, sys
from pathlib import Path

AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI))
import bedrock, estilo
from estilo import Animacao, _n
from rig import Rig
from galo import Gerador
from gerar import ASSETS, perfil

FPS = 20                       # amostragem dos golpes convertidos (o GPT anima de 0,05 em 0,05 s)
ESPESSURA_PLANO = 0.1          # unidades: separa a frente e o verso dos planos pintados dos dois lados (ver engrossar_planos)
TOL = {"rotation": 0.05, "position": 0.005, "scale": 0.001}   # erro aceito ao tirar keyframes redundantes

# Nome no jogo: (pt_br, en_us). Só as espécies adaptadas; acentos como na RoosterTeca.
NOMES = {
    "pirococo": ("Pirococó", "Pirococó"),
    "cocorrego": ("Cocórrego", "Cocórrego"),
    "esporoco": ("Esporocó", "Esporocó"),
    "cocorak": ("Cocórak", "Cocórak"),
    "cocorion": ("Cocórion", "Cocórion"),
    "cocorvolt": ("Cocórvolt", "Cocórvolt"),
}

# Nomes que o GPT usa para cada papel (o primeiro que existir na entrega).
CLIPES = {
    "idle": ["idle", "parado"],
    "walk": ["walk", "andar"],
    "run": ["corrida", "run", "correr"],
    "battle": ["briga", "battle_idle", "guarda"],
    "physical": ["ataque", "physical"],
    "special": ["ataque_investida", "special", "especial"],
    "recoil": ["dor", "recoil", "hurt"],
}
PADRAO = {"rotation": (0.0, 0.0, 0.0), "position": (0.0, 0.0, 0.0), "scale": (1.0, 1.0, 1.0)}

# ---------------------------------------------------------------- leitura
def clipe(anims, papel):
    for nome in CLIPES[papel]:
        if nome in anims: return nome
    return None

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

# ---------------------------------------------------------------- pálpebras do GPT (osso único 'palpebras')
def palpebra_fechada(rig, anims, idle):
    """Como o idle do GPT fecha os olhos: (canal, aberto, fechado). O GPT esconde as pálpebras um pouco atrás da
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
            if d > 1e-4 and (melhor is None or d > melhor[0]): melhor = (d, canal, aberto, v)
    return melhor and melhor[1:]

def olhos(anim, olho, pontos, aditiva):
    """pontos: {tempo: 0 aberto .. 1 fechado}, em degraus (o olho fecha de uma vez, como no Cobblemon)."""
    if not olho: return
    canal, aberto, fechado = olho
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
    anim.ossos.setdefault("palpebras", {})[canal] = chaves

# ---------------------------------------------------------------- modelo
FACES_DO_EIXO = {0: ("east", "west"), 1: ("up", "down"), 2: ("north", "south")}

def engrossar_planos(geo):
    """Planos (cubos de espessura 0) pintados dos dois lados viram lâminas de ESPESSURA_PLANO.

    No Blockbench cada lado do plano só aparece de frente. No jogo o GeckoLib desenha sem descartar o verso
    (entityCutoutNoCull): a face da frente e a de trás ficam EXATAMENTE no mesmo lugar e disputam cada pixel, uma
    clara e a outra escura (a luz vem de lados opostos). Em planos grandes isso vira uma grade de riscos e manchas
    (z-fighting). Separando as duas faces por 0,1 unidade (invisível), cada lado volta a aparecer inteiro."""
    n = 0
    for osso in geo["minecraft:geometry"][0]["bones"]:
        for cubo in osso.get("cubes", []):
            uv = cubo.get("uv")
            if not isinstance(uv, dict): continue
            for eixo, tam in enumerate(cubo["size"]):
                a, b = FACES_DO_EIXO[eixo]
                if abs(tam) < 1e-6 and a in uv and b in uv:
                    cubo["origin"][eixo] = round(cubo["origin"][eixo] - ESPESSURA_PLANO / 2, 4)
                    cubo["size"][eixo] = ESPESSURA_PLANO
                    n += 1
    return n

# Ajustes de peças de uma entrega: (osso, índice do cubo, rotação que veio do GPT) -> (recuo em z, rotação nova).
# Cocórak: o "peitilho" (plano creme da gola, na frente do peito) sobe até a altura dos olhos passando só 0,1-0,3
# atrás do rosto. Na vista de frente do Blockbench isso não aparece, mas no jogo o galo tem 3,5 blocos e o jogador o
# vê de baixo, e a cabeça gira no idle: a pena passava na frente e tapava metade dos olhos. Recuado 0,5 e inclinado
# 12° (em vez de 8°), o peitilho fica atrás do rosto na altura dos olhos; embaixo continua na frente do peito.
AJUSTES_PECAS = {
    "cocorak": [("gola", 1, [-8, 0, 0], 0.5, [-12, 0, 0])],
}

def ajustar_pecas(id_, geo):
    feitos = 0
    ossos = {b["name"]: b for b in geo["minecraft:geometry"][0]["bones"]}
    for osso, i, rot_gpt, recuo, rot_nova in AJUSTES_PECAS.get(id_, []):
        cubos = ossos.get(osso, {}).get("cubes", [])
        if i >= len(cubos) or cubos[i].get("rotation") != rot_gpt:
            print(f"{id_}: AVISO: {osso}[{i}] não é a peça esperada (o modelo mudou?): ajuste não aplicado")
            continue
        cubo = cubos[i]
        cubo["origin"][2] = round(cubo["origin"][2] + recuo, 4)
        if "pivot" in cubo: cubo["pivot"][2] = round(cubo["pivot"][2] + recuo, 4)
        cubo["rotation"] = list(rot_nova)
        feitos += 1
    return feitos

# ---------------------------------------------------------------- conversões
def laco(nome, anim_json, dados, acelerar=1.0):
    """Clipe do GPT usado como veio (pose inteira); 'acelerar' encurta o tempo (walk -> run)."""
    d = json.loads(json.dumps(dados))
    if acelerar != 1.0:
        d["animation_length"] = _n(float(d.get("animation_length", 1)) / acelerar)
        for canais in d.get("bones", {}).values():
            for c, v in canais.items():
                if isinstance(v, dict) and not any(k in v for k in ("pre", "post", "vector")):
                    canais[c] = {f"{_n(float(t) / acelerar)}": x for t, x in v.items()}
    d["loop"] = True
    a = Animacao(nome, None); a.json = lambda id_, d=d: (f"animation.{id_}.{nome}", d)
    return a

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
    """Pose média do idle do GPT + o sono do gerador (os dois em offsets da pose de montagem)."""
    base = anims[idle]
    g = bedrock.Animacao("sleep", gerado.json("x")[1])
    T = g.duracao; ts = instantes(T, 10)
    a = Animacao("sleep", _n(T))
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
    olhos(a, olho, {0: 1}, aditiva=False)
    return a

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

def idiomas(id_):
    if id_ not in NOMES: return
    pt, en = NOMES[id_]
    for arq, nome, item in (("pt_br", pt, f"Ovo gerador de {pt}"), ("en_us", en, f"{en} Spawn Egg")):
        c = ASSETS / f"lang/{arq}.json"
        d = json.loads(c.read_text(encoding="utf-8") or "{}")
        d[f"entity.galetocraft.{id_}"] = nome
        d[f"item.galetocraft.{id_}_spawn_egg"] = item
        c.write_text(json.dumps(dict(sorted(d.items())), ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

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

# ---------------------------------------------------------------- tudo
def adaptar(id_, pasta, copiar=True):
    pasta = Path(pasta)
    geo, anim_arq, tex = pasta / f"{id_}.geo.json", pasta / f"{id_}.animation.json", pasta / f"{id_}.png"
    brilho = pasta / f"{id_}_glowmask.png"
    if copiar:
        for origem, destino in ((tex, "textures/entity"), (brilho, "textures/entity")):
            if origem.exists():
                (ASSETS / destino).mkdir(parents=True, exist_ok=True)
                shutil.copyfile(origem, ASSETS / destino / origem.name)
        modelo = json.loads(geo.read_text(encoding="utf-8"))
        planos = engrossar_planos(modelo)
        pecas = ajustar_pecas(id_, modelo)
        (ASSETS / "geckolib/models/entity").mkdir(parents=True, exist_ok=True)
        (ASSETS / f"geckolib/models/entity/{geo.name}").write_text(
            json.dumps(modelo, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        if planos: print(f"{id_}: {planos} planos de dois lados ganharam {ESPESSURA_PLANO} de espessura (sem z-fighting)")
        if pecas: print(f"{id_}: {pecas} peça(s) ajustada(s) (AJUSTES_PECAS)")
        item_ovo(id_, tex)
        idiomas(id_)

    rig = Rig(geo)
    bruto = json.loads(anim_arq.read_text(encoding="utf-8"))["animations"]
    dados = {n.split(".")[-1]: d for n, d in bruto.items()}
    anims = {n: bedrock.Animacao(n, d) for n, d in dados.items()}
    nomes = {p: clipe(anims, p) for p in CLIPES}
    if not nomes["idle"]: raise SystemExit(f"{id_}: a entrega não tem idle ({', '.join(anims)})")

    gerador = {a.nome: a for a in Gerador(rig, perfil(id_)).todas()}
    olho = palpebra_fechada(rig, anims, nomes["idle"])
    saida, origem = [], {}

    def por(nome, anim, de):
        saida.append(anim); origem[nome] = de

    por("ground_idle", laco("ground_idle", None, dados[nomes["idle"]]), f"GPT {nomes['idle']}")
    por("ground_walk", laco("ground_walk", None, dados[nomes["walk"] or nomes["idle"]]), f"GPT {nomes['walk'] or nomes['idle']}")
    if nomes["run"]: por("ground_run", laco("ground_run", None, dados[nomes["run"]]), f"GPT {nomes['run']}")
    else: por("ground_run", laco("ground_run", None, dados[nomes["walk"] or nomes["idle"]], acelerar=1.6),
              f"GPT {nomes['walk'] or nomes['idle']} x1,6")
    por("battle_idle", laco("battle_idle", None, dados[nomes["battle"] or nomes["idle"]]), f"GPT {nomes['battle'] or nomes['idle']}")
    por("sleep", sono(rig, anims, nomes["idle"], gerador["sleep"], olho), f"GPT {nomes['idle']} (média) + gerador")

    bases = [anims[n] for p, n in nomes.items() if p in ("idle", "walk", "run", "battle") and n]
    for papel in ("physical", "special", "recoil"):
        n = nomes[papel] or (nomes["physical"] if papel == "special" else None)
        if n: por(papel, aditiva(papel, anims[n], rig, bases), f"GPT {n} -> aditivo")
        else: por(papel, gerador[papel], "gerador")

    pisca = Animacao("blink", 0.1667, laco=False)
    olhos(pisca, olho, {0: 1, 0.125: 1, 0.1667: 0}, aditiva=False)
    por("blink", pisca, "palpebras do GPT" if olho else "vazio (sem pálpebras)")

    for nome in ("cry", "status", "faint", "quirk_ciscar", "quirk_sacudir", "quirk_olhar"):
        a = gerador[nome]
        if nome == "faint": olhos(a, olho, {0: 0, 0.3: 1, 0.42: 0, 0.55: 1, 2.0: 1}, aditiva=True)
        if nome == "quirk_olhar": olhos(a, olho, {0: 0, 1.32: 1, 1.48: 0, 3.0: 0}, aditiva=True)
        por(nome, a, "gerador")

    destino = ASSETS / "geckolib/animations/entity"
    destino.mkdir(parents=True, exist_ok=True)
    caminho = destino / f"{id_}.animation.json"
    estilo.salvar(caminho, id_, saida)
    print(f"{id_}: {len(saida)} animações -> {caminho.relative_to(AQUI.parent.parent)}")
    for nome, de in origem.items(): print(f"  {nome:14s} <- {de}")
    if not olho: print("  (sem osso 'palpebras' que pisque no idle: blink vazio)")
    return caminho

if __name__ == "__main__":
    args = [a for a in sys.argv[1:] if not a.startswith("--")]
    if len(args) != 2:
        print(__doc__); sys.exit(1)
    adaptar(args[0], args[1], copiar="--so-animacoes" not in sys.argv)

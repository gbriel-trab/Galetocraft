"""O esqueleto-mestre: um jeito só de mandar no corpo de qualquer galeto do mod.

Quem anima não mexe em osso: mexe em CONTROLES com sentido, na régua do bicho.
  corpo   x (direita), y (cima), z (frente), pit (+ nariz para baixo), yaw (+ para a direita dele), rol (+ tomba à direita)
  peito, cabeça, cauda, asas, pés, bico, crista, olhos ...
O esqueleto resolve o resto:
  - parte da POSE NEUTRA (o "idle" aprovado no instante 0), não da pose de modelagem;
  - PÉ PLANTADO: a perna dobra (IK) para o pé ficar onde mandaram, faça o corpo o que fizer;
  - CABEÇA DE AVE: ela é mandada no espaço do mundo; o corpo balança e o olhar fica;
  - MOLAS: crista, barbela, rabo, penas, panos e pingentes atrasam, passam do ponto e assentam sozinhos;
  - no fim, guarda no clipe só os quadros que fazem falta.
Espaço: o do Blockbench (ver bedrock.py): frente = -z, direita do bicho = +x.
"""
import json, math, re, sys
from pathlib import Path
import numpy as np
AQUI = Path(__file__).resolve().parent
sys.path.insert(0, str(AQUI.parent))
import bedrock  # noqa: E402

FPS = 60
G = math.pi / 180

# ------------------------------------------------------------------ rotações (vetores no tempo: forma (T, 3, 3))
def _z(a): c, s = np.cos(a * G), np.sin(a * G); o, i = np.zeros_like(c), np.ones_like(c); return np.stack([c, -s, o, s, c, o, o, o, i], -1).reshape(*c.shape, 3, 3)
def _y(a): c, s = np.cos(a * G), np.sin(a * G); o, i = np.zeros_like(c), np.ones_like(c); return np.stack([c, o, s, o, i, o, -s, o, c], -1).reshape(*c.shape, 3, 3)
def _x(a): c, s = np.cos(a * G), np.sin(a * G); o, i = np.zeros_like(c), np.ones_like(c); return np.stack([i, o, o, o, c, -s, o, s, c], -1).reshape(*c.shape, 3, 3)
def euler(e): e = np.asarray(e, float); return _z(e[..., 2]) @ _y(e[..., 1]) @ _x(e[..., 0])
def gira(pit=0.0, yaw=0.0, rol=0.0):
    """Rotação com sentido: pit + = para a frente/baixo, yaw + = para a direita do bicho, rol + = tomba para a direita."""
    pit, yaw, rol = np.broadcast_arrays(np.asarray(pit, float), np.asarray(yaw, float), np.asarray(rol, float))
    return _y(-yaw) @ _x(-pit) @ _z(-rol)
def eixo_ang(k, a):
    """Rotação de a radianos em volta do eixo unitário k; k (T,3), a (T,)."""
    K = np.zeros(k.shape[:-1] + (3, 3)); K[..., 0, 1] = -k[..., 2]; K[..., 0, 2] = k[..., 1]; K[..., 1, 0] = k[..., 2]; K[..., 1, 2] = -k[..., 0]; K[..., 2, 0] = -k[..., 1]; K[..., 2, 1] = k[..., 0]
    s, c = np.sin(a)[..., None, None], np.cos(a)[..., None, None]
    return np.eye(3) + s * K + (1 - c) * (K @ K)
def arco(a, b):
    """A menor rotação que leva a direção a na direção b (T,3)."""
    a = a / (np.linalg.norm(a, axis=-1, keepdims=True) + 1e-9); b = b / (np.linalg.norm(b, axis=-1, keepdims=True) + 1e-9)
    k = np.cross(a, b); s = np.linalg.norm(k, axis=-1); c = np.sum(a * b, -1)
    ang = np.arctan2(s, c); k = np.where(s[..., None] > 1e-7, k / (s[..., None] + 1e-12), np.array([1.0, 0, 0]))
    return eixo_ang(k, ang)
def so_rot(M):
    """Tira a escala de uma matriz (o suficiente para esticadas pequenas)."""
    u, _, v = np.linalg.svd(M); return u @ v
def para_euler(R):
    """(T,3,3) -> graus (x, y, z) contínuos no tempo, na ordem Rz·Ry·Rx."""
    y = np.arcsin(np.clip(-R[:, 2, 0], -1, 1)); x = np.arctan2(R[:, 2, 1], R[:, 2, 2]); z = np.arctan2(R[:, 1, 0], R[:, 0, 0])
    e = (np.stack([x, y, z], -1) / G).tolist(); p, q, r = 0.0, 0.0, 0.0
    for i, (u, v, w) in enumerate(e):             # escolhe, entre as duas formas iguais, a mais perto do quadro anterior (em números simples: é o laço mais usado do gerador)
        a = (u - p + 180) % 360 - 180; b = (v - q + 180) % 360 - 180; c = (w - r + 180) % 360 - 180
        f = (u - p) % 360 - 180; g = (-v - q) % 360 - 180; h = (w - r) % 360 - 180
        if abs(a) + abs(b) + abs(c) > abs(f) + abs(g) + abs(h) + 1e-6: a, b, c = f, g, h
        p += a; q += b; r += c; e[i] = (p, q, r)
    e = np.array(e)
    return e

# ------------------------------------------------------------------ o que balança sozinho: (frequência Hz, amortecimento, limite em graus, peso)
MOLAS = [
    (r"(onda|crista_areia|rastro|estilhacos|onda_[de]_brilho|esporos_brilho|nuvem\d*_brilho|nuvem|chama_brilho|.*centelha_brilho|impacto_brilho|arco_[de]_brilho|rosto_brilho|janela_brilho|gema_brilho|luz_brilho|magia_.*|particula_.*|efeito_.*|caco_.*|espuma_.*|anel|cristal_.*|fulgor|aurora|asa_luz|cauda_luz|eclipse|cintila|corvo_.*|batida_.*|rastro_.*|coroa|rubi|selo_.*|pulso_.*|circulo_.*|poleiro|tesoura_.*|brilho|lamina|espada_.*|argola_.*|guia_.*|fio_.*|pisca.*|palpebras|sobrancelhas|bico.*|mascara|diadema|elmo|galeto|gema|gorjal|ombro_[de]|eixo_[de]|estames_brilho|bastao|mao_[de]|fumaca|folha_\d+)", None),
    (r"cauda_\d+|cauda_ponta|cipo|arco|flor|penacho|haste|botao", (2.3, .26, 17, 1.0)),
    (r"cauda_[mde][01]_brilho", (2.0, .3, 15, .8)),
    (r"cauda", (3.0, .34, 15, .8)),
    (r"cauda_(alta|media|baixa|fundo|d|e)|pluma_\d|plumas|onda_(d|e|central)|topete|fragmento_\d+|folhas|fogo_brilho", (2.8, .24, 20, 1.1)),
    (r"foice_\d", (2.5, .24, 15, 1.0)), (r"remiges", (2.5, .25, 17, 1.0)),
    (r"barba_[de]", (2.1, .2, 20, 1.0)), (r"barbicha_[de]", (1.7, .17, 30, 1.3)), (r"bigode_[de]", (2.6, .2, 24, 1.1)),          # barba de tentáculo: mole, cada pedaço atrás do outro
    (r"capa", (2.0, .3, 15, 1.0)), (r"franjas|barra", (1.7, .22, 22, 1.2)),          # a barra da capa chega depois da capa
    (r"ombreira", (4.2, .34, 5, .5)),
    (r"leque", (3.2, .3, 12, .8)),
    (r"curva", (2.5, .32, 14, .9)),                                # o meio do rabo de baleia
    (r"fita_[de]_\d", (1.9, .24, 20, 1.0)),                        # os tentáculos da água-viva, um pedaço atrás do outro
    (r"fita_[de]_\d_(meio|ponta)", (1.7, .22, 24, 1.1)),
    (r"isca", (1.7, .2, 22, 1.2)), (r"lanterna", (2.1, .16, 30, 1.3)),
    (r"campanula", (2.6, .36, 7, .6)), (r"saia", (2.1, .32, 12, .9)),
    (r"dorsal", (3.6, .32, 7, .5)), (r"basalto_[de]", (3.1, .36, 8, .6)), (r"aleta_[de]", (3.2, .28, 20, 1.0)),
    (r"crista", (4.6, .24, 13, .9)),
    (r"mechas|mecha|penas_nuca|franja|cascata|crina|sensor[de]_brilho", (3.6, .24, 18, 1.0)),
    (r"barbelas?", (3.4, .18, 34, 1.5)),
    (r"juba(_[de])?|gola|leque_nada", (4.4, .3, 8, .6)),
    (r"manto_[de]|manto_costas|seda_[de]|aba_[de]|saiote_[de]|tabardo|faixa|lenco|laco|veu|fita_[de]|manga_[de]|cinto", (2.7, .24, 22, 1.1)),
    (r"borla_[de]|talisma_[de]|cordao_[de]|pendente_[de]|lampiao[de]?(_brilho)?|elo_\d|lanterna_brilho|no|correia|espeto", (2.2, .14, 34, 1.4)),
    (r"penas_[de]\d?|laminas_[de]|remiges_[de]|primarias_[de]|coberturas_[de]|leque_[de]|ponta_[de]", (3.6, .28, 20, .9)),
    (r"chapeu_brilho", (5.0, .3, 5, .5)),
]
PROPRIAS = {("trovim", "crista"): (5.6, .42, 4, .35),              # a crista dele é o chapéu: pano duro, quase não balança
            # as cinco camadas da capa do Pirococó: as de fora mais leves, as de dentro mais presas; a gola e as duas barbelas soltas
            **{("pirococo", f"penas_{k}{i}"): (3.9 - .3 * i, .3, 16, .75) for k in "de" for i in range(5)},
            **{("pirococo", f"{n}_{k}"): m for k in "de" for n, m in (("gola", (4.2, .3, 9, .7)), ("barbela", (3.5, .17, 34, 1.5)))},
            # o capitão: o leque é barbatana dura, a pinça pesa, o pano da barra é grosso de sal
            ("abissario", "leque_d"): (3.0, .32, 11, .8), ("abissario", "cotovelo_e"): (3.4, .4, 7, .5), ("abissario", "barra"): (1.6, .24, 20, 1.1), ("abissario", "cauda"): (1.7, .34, 10, .8), ("abissario", "crista"): (3.4, .22, 15, 1.0),
            ("vesperon", "asa_e"): (1.5, .34, 22, 1.2), ("vesperon", "arrasto"): (1.8, .26, 26, 1.3)}      # a asa caída: peso morto, que chega sempre depois
CAIDA = {"vesperon": "e"}                                       # a asa que não obedece: dos controles só chega nela esta parte
MORTA = .22
SO_IDLE = {"vesperon"}
SEM_PLACAS = {"nidharok"}                                     # as figuras chapadas do sopro e do redemoinho ficam guardadas: no jogo quem desenha isso são os efeitos de cubinhos
BOCA = {"abissario": "bico"}                                  # quem abre é a parte de baixo do bico
PINCA = {"abissario": ("tenaz", "e", (-11.5, 2.2, 28.0))}     # a garra que abre e fecha: o osso do dedo, de que asa, e quanto gira toda aberta
# a onda que um galeto leva nas costas é água de verdade: incha, derrama espuma e tem um redemoinho que não para de girar
MARE = {"abissario": dict(onda="onda", espuma="espuma", olho="abismo")}
ERGUIDA = {"nidharok": "e"}                                   # a asa que vive aberta para o alto: levar para a frente é tombar por cima, não subir por baixo
MULETA = {"nidharok": ("d1", "e")}                            # a asa de apoio anda junto com este pé                                          # o efeito aprovado dele é um só: todo laço usa o do parado
JOELHO = {"vesperon", "nidharok"}                                           # dobra a perna para a frente, como gente; os outros, para trás, como ave
# quem tem outro corpo: o nome que o modelo dá a um osso -> o nome que ele tem aqui dentro (os clipes saem com o nome do modelo).
# Na Glacibala e no Orcarrasco o modelo chama de "e" o lado direito: aqui direita é sempre direita.
def _trocado(*ns): return {f"{n}_{a}": f"{n}_{b}" for n in ns for a, b in ("de", "ed")}
APELIDOS = {
    "nidharok": {"tronco": "corpo", "cauda_0": "cauda", **{f"{a}_{k}": f"{b}_{k}" for k in "de" for a, b in (("tarso", "canela"), ("pata", "pe"), ("carpo", "cotovelo"))}},
    "polvoco": {"rosto": "cabeca", **{f"{a}_{k}2": f"{b}_{k}" for k in "de" for a, b in (("braco", "asa"), ("extensao", "cotovelo"), ("ponta", "mao"))},
                **{f"{a}_{k}{n}": f"{b}_{k}{n}" for k in "de" for n in "134" for a, b in (("braco", "tentaculo"), ("ponta", "pontinha"))}},
    "baiaco": {"volume": "peito", "rosto": "cabeca", "aleta_d": "asa_d", "aleta_e": "asa_e"},
    "morsgard": {"pata_d": "mao_d", "pata_e": "mao_e", "cauda_d": "leme_d", "cauda_e": "leme_e"},
    "tartugalo": {"pata_d": "leme_d", "pata_e": "leme_e"},
    "abissario": {"leque": "leque_d", "pinca": "cotovelo_e", **{f"ponta_{k}": f"barbicha_{k}" for k in "de"}},
    "glacibala": _trocado("asa", "penas", "barbela"), "orcarrasco": _trocado("asa", "basalto", "barbela"),
}
def apelido(id_, n): return APELIDOS.get(id_, {}).get(n, n)
def de_volta(id_, n): return {b: a for a, b in APELIDOS.get(id_, {}).items()}.get(n, n)
MAR = {"tartugalo", "polvoco", "baiaco", "martelion", "morsgard", "medusiria", "abissolume", "glacibala", "orcarrasco"}      # nadam: não têm pernas de galo
# o que se apoia no chão sem ser perna: {nome: (ossos, jeito, que pé manda nele)}. "ponta": um osso só, a ponta fica no lugar; "mao": o último
# osso pousa inteiro, como um pé; "dobra": dois ossos com cotovelo, e a ponta do segundo fica no lugar
PLANTAS = {
    "tartugalo": {f"{k}{i}": ((n + k,), "ponta", p) for k in "de" for i, n, p in ((1, "asa_", None), (2, "leme_", k))},
    "morsgard": {f"{k}1": ((f"asa_{k}", f"mao_{k}"), "mao", None) for k in "de"},
    "polvoco": {f"{k}{i}": ((f"asa_{k}", f"mao_{k}") if i == 2 else (f"tentaculo_{k}{i}", f"pontinha_{k}{i}"), "mao", k if i == 1 else None) for k in "de" for i in (1, 2, 3, 4)},
    "nidharok": {"d1": (("asa_d", "cotovelo_d"), "dobra", None)},
}
NO_AR = {"martelion": 2.6, "medusiria": 2.6, "abissolume": 2.6, "glacibala": 4.2, "orcarrasco": 2.2}      # nadam um palmo acima do chão (unidades do modelo)
DUROS = ("casco", "ilha", "campanula", "volume")                 # nos do mar, o que é corpo também, com outro nome
COLADA = {"baiaco"}                                             # a cara é pintada na barriga: quem vira é a bola inteira
PESCOCAO = {"nidharok": ("pescoco", "arco_cervical")}           # pescoço de dois pedaços, que dobra para levar a cabeça aonde mandam
CABECA = {"nidharok": 15.0, "baiaco": 5.5}                      # a altura da cabeça, quando os ossos dela enganam
FLUTUA = {"coroa": (1.7, .62)}                                  # solta no ar, seguindo a cabeça: frequência e freio


# a asa que é capa: fechada, desce como um manto; ao subir, torce para mostrar a cara e abre um leque de camadas, uma depois da outra.
# leque = quanto cada camada gira com o leque todo aberto; torce = quanto a asa vira para a frente; ordem = quem sai primeiro
CAPA = {"pirococo": dict(leque=(-62, 34, 12, -34, -12), torce=80, ordem=(4, 0, 1, 3, 2), mao=.9)}

def mola_de(nome, id_=None):
    if "_lod" in nome: return None
    if (id_, nome) in PROPRIAS: return PROPRIAS[id_, nome]
    for padrao, m in MOLAS:
        if re.fullmatch(padrao, nome): return m
    return None


class Esqueleto:
    def __init__(self, id_, recursos, base, neutro="idle", bloco=0.0):
        self.id = id_; self.neutro = neutro; self.bloco = bloco       # bloco = quantos blocos do jogo vale uma unidade do modelo
        cru, self.tam_tex = bedrock.carregar_geo(Path(recursos) / f"geckolib/models/entity/{id_}.geo.json")
        self.ossos = {apelido(id_, n): {**o, "pai": apelido(id_, o["pai"]) if o["pai"] else o["pai"]} for n, o in cru.items()}; self.mar = id_ in MAR
        self.base = base                                        # {clipe: bedrock.Animacao} aprovados, guardados como estavam
        self.ordem = []; visto = set()
        def poe(n):
            if n in visto: return
            p = self.ossos[n]["pai"]
            if p in self.ossos: poe(p)
            visto.add(n); self.ordem.append(n)
        for n in self.ossos: poe(n)
        p0 = base[neutro].amostrar(0)
        z3, u3 = (0, 0, 0), (1, 1, 1)
        self.n_rot = {}; self.n_pos = {}; self.n_esc = {}; self.NR = {}; self.Nb = {}; self.pivo = {}; self.P = {}
        for n in self.ordem:
            o = self.ossos[n]; r, p, s = p0.get(n, (z3, z3, u3))
            self.n_rot[n] = np.array(o["rot"], float) + np.array(r); self.n_pos[n] = np.array(p, float); self.n_esc[n] = np.array(s, float)
            if n == "raiz" and id_ in NO_AR: self.n_pos[n][1] = NO_AR[id_]
            L = euler(self.n_rot[n]); pv = np.array(o["pivo"], float); self.pivo[n] = pv
            pai = o["pai"]; PR, Pb = (self.NR[pai], self.Nb[pai]) if pai in self.NR else (np.eye(3), np.zeros(3))
            self.NR[n] = PR @ L; self.P[n] = PR @ (pv + self.n_pos[n]) + Pb       # pivô no mundo, na pose neutra
            self.Nb[n] = self.P[n] - self.NR[n] @ pv
        self.papeis()

    # -------------------------------------------------- quem é quem
    def tem(self, n): return n in self.ossos
    def pai(self, n): return self.ossos[n]["pai"]
    def primeiro(self, *ns): return next((n for n in ns if n in self.ossos), None)
    def desc(self, n):
        r = [n]; i = 0
        while i < len(r): r += [f for f in self.ordem if self.pai(f) == r[i]]; i += 1
        return r

    def cantos(self, n, filhos=False):
        """Cantos dos cubos do osso (e dos filhos) no mundo, na pose neutra."""
        q = []
        for m in (self.desc(n) if filhos else [n]):
            if "_lod" in m or min(self.n_esc[m]) < .05: continue
            for c in self.ossos[m]["cubos"]:
                a, b = np.array(c["de"], float), np.array(c["ate"], float)
                v = np.array([[(a, b)[i][0], (a, b)[j][1], (a, b)[k][2]] for i in (0, 1) for j in (0, 1) for k in (0, 1)])
                if any(abs(x) > 1e-9 for x in c["rot"]):
                    p = np.array(c["pivo"], float); v = (v - p) @ euler(c["rot"]).T + p
                q.append(v @ self.NR[m].T + self.Nb[m])
        return np.concatenate(q) if q else np.zeros((0, 3))

    def papeis(self):
        self.lados = {"d": 1, "e": -1}                         # d = direita do bicho = +x
        t = self.primeiro
        self.corpo, self.peito, self.cabeca, self.pescoco = "corpo", t("peito"), "cabeca", t("pescoco")
        self.boca = t("maxila", "mandibula") or BOCA.get(self.id); self.garra = PINCA.get(self.id); self.mare = MARE.get(self.id); self.crista = t("crista"); self.cauda = t("cauda", "cauda_1", "cauda_01", "haste")
        self.asa = {k: t(f"asa_{k}", f"ombro_{k}") for k in "de"}
        self.capa = CAPA.get(self.id); self.braco = {k: t(f"cotovelo_{k}", f"antebraco_{k}", *([f"dobra_{k}"] if self.capa else [])) for k in "de"}; self.caida = CAIDA.get(self.id)
        if self.tem("lamina"): self.braco = {"d": "lamina", "e": "arrasto"}; self.peito = self.peito or "pescoco"      # a asa que virou espada dobra na lâmina; sem peito, quem se curva é o pescoço
        self.mao = {k: t(f"mao_{k}", f"punho_{k}") for k in "de"}
        self.quatro = self.id == "salambrasa"                  # as asas dela são as patas da frente
        self.perna = {}
        for k in "de":
            if self.tem(f"coxa_{k}"): self.perna[k] = (f"coxa_{k}", t(f"canela_{k}", f"perna_{k}"), f"pe_{k}")
            elif self.tem(f"pata_{k}"): self.perna[k] = (f"perna_{k}", f"canela_{k}", f"pata_{k}")
            elif self.tem(f"perna_{k}"): self.perna[k] = (f"perna_{k}", None, f"pe_{k}")
        self.plantas = {}
        for q, (ossos, jeito, pe) in PLANTAS.get(self.id, {}).items():
            fim = ossos[-1]; c = np.concatenate([self.cantos(m) for m in self.desc(fim) if len(self.cantos(m))]); baixo = c[c[:, 1] < c[:, 1].min() + .04 * np.ptp(c[:, 1]) + .5]
            self.plantas[q] = dict(ossos=ossos, jeito=jeito, pe=pe, ponta=baixo.mean(0), asa=ossos[0] in self.asa.values(), q0=c - self.P[fim])
        self.fincados = {n for p in self.plantas.values() for n in p["ossos"]}
        # medidas
        corpo = [self.cantos(n) for n in self.ordem if n in ("corpo", "peito", "cabeca")]
        todos = np.concatenate([c for c in corpo if len(c)])
        self.chao = 0.0
        if self.perna:
            self.quadril = np.mean([self.P[self.perna[k][0]] for k in "de"], 0); self.sola = {}
            for k in "de":
                q = self.cantos(self.perna[k][2]); y = q[:, 1].min(); s = q[q[:, 1] < y + .35]
                self.sola[k] = dict(y=y, frente=s[:, 2].min(), tras=s[:, 2].max(), x=self.P[self.perna[k][2]][0])
            self.chao = min(self.sola[k]["y"] for k in "de")
            # joelho para a frente (gente) ou jarrete para trás (ave); e quanto cada pé descansa adiantado: quem foi modelado com um pé na frente precisa juntá-los para andar
            self.joelho = -1 if self.id in JOELHO else 1
            z = {k: self.P[self.perna[k][2]][2] for k in "de"}; m = (z["d"] + z["e"]) / 2; self.adiante = {k: (z[k] - m) if abs(z["d"] - z["e"]) > .15 * (self.quadril[1] - self.chao) else 0.0 for k in "de"}
        else: self.quadril = self.P["corpo"].copy()
        self.H = float(todos[:, 1].max() - self.chao)           # altura até o alto da cabeça, sem crista
        self.L = max(1.0, self.quadril[1] - self.chao) if not self.mar else .42 * self.H          # altura do quadril: a régua do andar
        self.C = self.quadril.copy()                            # o corpo gira em volta daqui
        if not self.perna or self.L < .25 * self.H: self.C[1] = self.chao + max(self.L, .22 * self.H)
        self.larg = float(np.ptp(todos[:, 0])); self.comp = float(np.ptp(todos[:, 2]))
        self.nuca = self.P["cabeca"]
        cab = self.cantos("cabeca"); self.cab_h = CABECA.get(self.id) or (float(np.ptp(cab[:, 1])) if len(cab) else .3 * self.H)
        # para que lado a crista levanta: quem a tem caída para trás ergue para a frente; quem a tem na testa, para trás
        q = self.cantos(self.crista) - self.P[self.crista] if self.crista else np.zeros((0, 3)); m = q.mean(0) if len(q) else np.array([0, 1.0, 1.0]); self.crista_sobe = -1 if m[2] < -.12 * abs(m[1]) else 1
        # olho fechado: do meio do "dormir" (ou do pico do "piscar")
        self.olho = {}
        for n in self.ordem:
            if not re.fullmatch(r"palpebras|piscar(_[de])?|pisca_[de]", n): continue
            f = None
            for cl, q in (("dormir", .5), ("piscar", .5)):
                if cl in self.base and n in self.base[cl].ossos: f = self.base[cl].amostrar(self.base[cl].duracao * q)[n]; break
            if f:
                n0 = self.base[self.neutro].amostrar(0).get(n, ((0, 0, 0), (0, 0, 0), (1, 1, 1)))
                self.olho[n] = [np.array(b, float) - np.array(a, float) for a, b in zip(n0, f)]
        self.moles = {n: m for n in self.ordem if n not in ("corpo", "peito") and n not in self.fincados and (m := mola_de(n, self.id)) and min(self.n_esc[n]) > .05}
        elos = [n for n in self.moles if re.fullmatch(r"cauda_\d+", n)]
        if len(elos) >= 3:
            for i, n in enumerate(sorted(elos)): fr, am, li, pe = self.moles[n]; self.moles[n] = (3.4 - .25 * i, .5, li * 2.0 / len(elos), pe * 1.3 / len(elos))
        # para onde aponta cada peça mole (do pivô ao meio dela), com um braço igual para todas: 0,2 da altura
        self.ponta = {}
        for n in self.moles:
            q = self.cantos(n, True)
            if not len(q): self.moles[n] = None; continue
            v = (q.min(0) + q.max(0)) / 2 - self.P[n]; l = np.linalg.norm(v)
            self.ponta[n] = v / l if l > .15 else np.array([0, -1.0, 0])
        self.moles = {n: m for n, m in self.moles.items() if m}

        estrutura = re.compile(r"galeto|raiz|(tentaculo|pontinha|leme|aleta|defesa|barbela|penas|fita|basalto)_[de].*|casco|saia|campanula|ilha|dorsal|curva|leque|isca|lanterna|arco_cervical|corpo|peito|cabeca|pescoco|maxila|mandibula|bico.*|palpebras|sobrancelhas|piscar.*|pisca_.*|quadril|(asa|dobra|gola|ombro|cotovelo|antebraco|mao|punho|eixo|coxa|canela|perna|pe|pata)_[de]|cauda|crista|gola|ombreira|lamina|peitoral|tricornio|cintura|tenaz")
        self.efeitos = [n for n in self.ordem if n != self.id and not estrutura.fullmatch(n) and n not in self.moles and n not in (self.mare or {}).values() and "_lod" not in n]
        self.escondidos = [n for n in self.ordem if min(self.n_esc[n]) < .05]
        # o que dobra e deita no chão em vez de atravessar: tudo que balança, as asas e o rabo
        r = set(self.moles) | {m for k in "de" if self.asa[k] and not self.quatro for m in self.desc(self.asa[k])} | (set(self.desc(self.cauda)) if self.cauda else set())
        r |= {n for n in self.ordem if self.mar and n.startswith("leme_")}; self.deitam = {n for n in r if n not in self.efeitos and n not in self.fincados and "_lod" not in n and n != "nuvem"}; self._deitam = {}

    def folga(self, n):
        """Quantos graus este osso pode errar sem a ponta dele sair meio por cento da altura do lugar."""
        if not hasattr(self, "_folga"): self._folga = {}
        if n not in self._folga:
            q = np.concatenate([self.cantos(m) for m in [n] + self.desc(n) if len(self.cantos(m))] or [np.zeros((0, 3))])
            r = np.linalg.norm(q - self.Nb[n], axis=1).max() if len(q) else .3 * self.H
            self._folga[n] = float(np.clip(np.degrees(.0085 * self.H / max(r, 1e-3)) * (1.8 if n in self.moles else 1), .4, 3.2))      # pena solta balançando erra mais sem ninguém ver
        return self._folga[n]

    def ponta_da_asa(self, k, quanto=.8):
        """Um ponto perto da ponta da asa, no jeito do osso dela: é onde ela segura as coisas."""
        n = self.asa[k]; q = np.concatenate([self.cantos(m) for m in self.desc(n) if len(self.cantos(m))]); v = q - self.P[n]; r = np.linalg.norm(v, axis=1); p = self.P[n] + v[r > .85 * r.max()].mean(0) * quanto
        return (p - self.Nb[n]) @ self.NR[n]

    def aponta(self, k):
        """Quantos graus de 'frente' a asa deste lado precisa para ficar reta apontando para a frente (saindo de onde ela descansa)."""
        n = self.asa.get(k)
        if not n or ERGUIDA.get(self.id) == k: return 90.0
        q = np.concatenate([self.cantos(m) for m in self.desc(n) if len(self.cantos(m))] or [self.P[n][None]]) - self.P[n]
        r = np.linalg.norm(q, axis=1); p = q[r > .85 * r.max()].mean(0)                          # a ponta (z do modelo: negativo é a frente)
        return float(np.clip(np.degrees(np.arctan2(-p[1], -p[2])) % 360, 40, 200))

    def cena(self, nome, dur, laco=False, fps=FPS): return Cena(self, nome, dur, laco, fps)


class Cena:
    """Um clipe sendo feito. Os controles são vetores do tamanho de self.t; quem anima preenche, assar() resolve."""
    def __init__(self, e, nome, dur, laco, fps):
        self.e, self.nome, self.dur, self.laco = e, nome, dur, laco
        n = max(2, int(round(dur * fps))); self.t = np.arange(n + 1) / n * dur; self.dt = dur / n; self.n = n + 1
        z = lambda: np.zeros(self.n)
        self.x, self.y, self.z, self.pit, self.yaw, self.rol = z(), z(), z(), z(), z(), z()     # corpo (x, y, z em L)
        self.ppit, self.pyaw, self.prol = z(), z(), z()                                        # peito, em relação ao corpo
        self.cpit, self.cyaw, self.crol = z(), z(), z()                                        # cabeça, no MUNDO
        self.cx, self.cy, self.cz = z(), z(), z()                                              # cabeça: anda (em alturas de cabeça)
        self.firme = np.full(self.n, .85)                                                      # quanto a cabeça ignora o giro do corpo
        self.firme_y = np.full(self.n, .6)                                                     # e quanto ignora o sobe e desce
        self.bico, self.olhos, self.cristaa, self.cristay = z(), z(), z(), z()                 # bico em graus, olhos 0..1
        self.a = {k: dict(abre=z(), frente=z(), varre=z(), torce=z(), leque=z(), dobra=z(), mao=z(), x=z(), y=z(), z=z()) for k in "de"}
        self.cauda, self.cauday, self.caudar, self.leque = z(), z(), z(), z()
        # pés: posição da frente da sola em relação à neutra (x para fora, y, z para a frente, em L), bico do pé (+ calcanhar sobe), giro
        self.p = {k: dict(x=z(), y=z(), z=z(), pit=z(), yaw=z(), rol=z()) for k in "de"}
        self.q = {k: dict(x=z(), y=z(), z=z(), pit=z(), yaw=z(), rol=z()) for k in e.plantas}   # nadadeiras, tentáculos e asa de apoio: a ponta, em relação ao lugar dela
        self.ergue = {k: z() for k in e.plantas}                                               # 1 = sai do chão e obedece à asa (sozinho, quando a asa é mandada longe)
        self.solto = {k: z() for k in "de"}                                                    # 1 = o pé vai junto com o corpo (no ar)
        self.gira_pes = z()                                                                    # 1 = os pés giram com o corpo (rolar)
        self.est = np.ones(self.n)                                                             # estica (>1) e achata (<1)
        self.centro = e.C                                                                      # em volta de onde o corpo gira
        self.tam = {}                                                                          # osso: escala no tempo (some/aparece)
        self.roda = {}                                                                         # osso: (eixo no mundo neutro, graus): gira em volta de um eixo só dele
        self.tenaz = z(); self._aberta = z(); self.bravo = z(); self.cheia = np.ones(self.n)                       # a pinça (0 fechada, 1 aberta), quanto a maré está brava e o tamanho da onda
        self.extra = {}                                                                        # osso: (rot (T,3) com sentido, pos (T,3))
        self.cru = {}                                                                          # osso: {canal: (T,3)} copiado do aprovado
        self.sopro = 0.0                                                                       # a brisa que passa pelas camadas da capa (1 = de leve; pode variar no tempo)
        self.vento = 0.0                                                                       # panos e penas deitam para trás (graus)
        self.molas = 1.0; self.solta_fim = .16; self.sem_mola = set(); self.medindo = False
        self.assenta = None                                                                    # 0..1: quanto o ponto mais baixo do corpo encosta no chão
        self.soma = False                                                                      # True = clipe que soma por cima de outro (só a diferença)
        self.ciclo = False                                                                     # um gesto que se repete emendado, sem ser laço: acaba onde começa
        self.parte_de = None                                                                   # {osso: (giro, lugar, tamanho)}: a pose em que o clipe anterior o deixou
        self.obrigados = ()                                                                    # ossos que precisam estar no clipe mesmo parados
        self.rabo_sobe = False                                                                 # False: o rabo comprido deita no chão; True: levanta inteiro
        self.so_corpo = False                                                                  # toca por cima de um laço: o efeito que o clipe não mexe segue vivo no laço
        self.desvia = True                                                                     # nada entra na terra (quem deita usa assenta)
        self.agarra = set()                                                                    # apoios (d1...) que seguram o chão mesmo com os pés no ar
        self.crava = set()                                                                     # asas (d, e) que são arma: podem entrar no chão, cravadas
        self.viva = z()                                                                        # 0..1: quanto a asa caída acorda e obedece
        self.segura = {}                                                                       # osso: coisa levada na ponta da asa (ver pega)
        self.fios = []                                                                         # linhas esticadas entre dois pontos do corpo (ver estica)

    # atalhos
    def asas(self, **v):
        for k in "de":
            for c, x in v.items(): self.a[k][c] = self.a[k][c] + x
    def pes(self, **v):
        for k in "de":
            for c, x in v.items(): self.p[k][c] = self.p[k][c] + x
    def mais(self, osso, pit=0.0, yaw=0.0, rol=0.0, x=0.0, y=0.0, z=0.0):
        """Soma num osso qualquer (se o galeto tiver): giro com sentido e andada em unidades do modelo."""
        if not self.e.tem(osso): return
        r, p = self.extra.get(osso, (np.zeros((self.n, 3)), np.zeros((self.n, 3))))
        r = r + np.stack(np.broadcast_arrays(np.zeros(self.n) + pit, yaw, rol), -1); p = p + np.stack(np.broadcast_arrays(np.zeros(self.n) + x, y, -np.asarray(z, float)), -1)
        self.extra[osso] = (r, p)
    def pega(self, osso, lado, punho, ponta, peso, pit=0.0, yaw=0.0, rol=0.0, arco_y=0.0, arco_x=0.0):
        """Leva uma coisa (lança, bastão) na ponta da asa. punho e ponta: dois pontos dela no modelo; peso 0 = guardada no lugar, 1 = na mão;
        pit/yaw/rol = para onde a ponta olha no mundo (0 = reto para a frente)."""
        e = self.e; pu, po = np.asarray(punho, float), np.asarray(ponta, float); u = po - pu; u /= np.linalg.norm(u); z = np.zeros(self.n)
        R0 = arco(u[None], np.array([[0, 0, -1.0]]))[0]; self.segura[osso] = dict(asa=e.asa[lado], mao=e.ponta_da_asa(lado), punho=pu, R=gira(z + pit, z + yaw, z + rol) @ R0, w=np.clip(z + peso, 0, 1), arco=(z + arco_x, z + arco_y))
    def estica(self, osso, de, ate, comp, cresce, desloca=0.0):
        """Um fio (cubo em pé de altura comp) do ponto 'de' ao ponto 'ate', cada um (osso, ponto no mundo neutro); cresce 0..1."""
        e = self.e; loc = lambda o, p: (o, (np.asarray(p, float) - e.Nb[o]) @ e.NR[o]); self.fios.append((osso, loc(*de), loc(*ate), comp, np.clip(np.zeros(self.n) + cresce, 0, 1), desloca))
    def _pecas(self, WR, Wb, saida):
        e = self.e; T = self.n
        def poe(n, Rw, bw, S):
            pai = e.pai(n); PR, Pb = (WR[pai], Wb[pai]) if pai in WR else (np.broadcast_to(np.eye(3), (T, 3, 3)), np.zeros((T, 3))); pv = e.pivo[n]
            Rl = np.swapaxes(so_rot(PR), 1, 2) @ Rw; pos = np.einsum("tij,tj->ti", np.linalg.inv(PR), bw - Pb) - pv + Rl @ pv; WR[n], Wb[n] = Rw * S[:, None, :], bw; saida[n] = (Rl, pos, S)
        for n, g in self.segura.items():
            R0 = so_rot(WR[n]); X0 = np.einsum("tij,j->ti", R0, g["punho"]) + Wb[n]; Xh = np.einsum("tij,j->ti", WR[g["asa"]], g["mao"]) + Wb[g["asa"]]; w = g["w"]
            d = np.swapaxes(R0, 1, 2) @ g["R"]; ang = np.arccos(np.clip((np.trace(d, axis1=1, axis2=2) - 1) / 2, -1, 1)); k = np.stack([d[:, 2, 1] - d[:, 1, 2], d[:, 0, 2] - d[:, 2, 0], d[:, 1, 0] - d[:, 0, 1]], -1); k = k / (np.linalg.norm(k, axis=-1, keepdims=True) + 1e-9)
            R = R0 @ eixo_ang(k, ang * w); m = np.sin(np.pi * w); X = X0 * (1 - w[:, None]) + Xh * w[:, None]; X[:, 0] += g["arco"][0] * m; X[:, 1] += g["arco"][1] * m
            poe(n, R, X - np.einsum("tij,j->ti", R, g["punho"]), np.ones((T, 3)))
        for n, (oa, pa), (ob, pb), comp, w, desloca in self.fios:
            A = np.einsum("tij,j->ti", WR[oa], pa) + Wb[oa]; B = np.einsum("tij,j->ti", WR[ob], pb) + Wb[ob]; A = A + np.array([0, desloca, 0]); v = B - A; l = np.linalg.norm(v, axis=-1)
            R = arco(np.broadcast_to(np.array([0, 1.0, 0]), (T, 3)), v); S = np.stack([(w > .02) * 1.0, l * w / comp, (w > .02) * 1.0], -1); poe(n, R, A - np.einsum("tij,j->ti", R, e.pivo[n]), S)

    def copiar(self, clipe, ossos, escala_tempo=None, de=0.0):
        """Traz do clipe aprovado os canais destes ossos (efeitos), no tempo dele ou esticado."""
        if self.e.id in SEM_PLACAS:
            for n in ossos:
                if n.startswith("efeito"): self.cru[n] = [np.zeros((self.n, 3)), np.zeros((self.n, 3)), np.full((self.n, 3), 1e-4)]
            return
        b = self.e.base.get(clipe) or (self.e.base.get("idle") if self.laco and self.e.id in SO_IDLE else None)
        if not b: return
        if self.laco:                                          # quantas voltas inteiras do aprovado cabem nesta
            v = max(1, round(self.dur / b.duracao)); k = v * b.duracao / self.dur; hs = [((t - de) * k) % b.duracao for t in self.t]; hs[-1] = hs[0]
        else: k = escala_tempo or 1; hs = [min(max(0, (t - de) * k), b.duracao) for t in self.t]
        am = [b.amostrar(h) for h in hs]
        for n in ossos:
            if n not in b.ossos: continue
            self.cru[n] = [np.array([q[n][c] for q in am], float) for c in range(3)]

    # -------------------------------------------------- resolver
    def _caudas(self):
        """As três caudas de chama nunca param: cada uma ondula no tempo dela e a ponta vem depois da raiz."""
        v = np.ones(self.n) if self.laco or self.ciclo else np.clip(np.minimum(self.t, self.dur - self.t) / .4, 0, 1); n = max(1, round(.62 * self.dur)) if self.laco or self.ciclo else .62 * self.dur; f = self.t / self.dur
        for i, k in enumerate("mde"):
            for o in (0, 1):
                z = .29 * i + .16 * o; self.mais(f"cauda_{k}{o}_brilho", pit=v * (3 + 2.5 * o) * np.sin(2 * np.pi * (n * f - z)), yaw=v * (4 + 4 * o) * np.sin(2 * np.pi * (n * f - z - .2)))

    def _mare(self):
        """A onda das costas: incha e cai como o mar respirando, a espuma da crista corre atrás dela e o redemoinho gira sem parar, mais depressa quando a maré está brava."""
        m = self.e.mare; t, D = self.t, self.dur; volta = self.laco or self.ciclo; v = np.ones(self.n) if volta else np.clip(np.minimum(t, D - t) / .4, 0, 1); n = max(1, round(.4 * D)) if volta else .4 * D
        g = self._lenta(np.asarray(self.bravo, float), .1); s = lambda vezes, atraso: np.sin(2 * np.pi * (vezes * n * t / D - atraso)); sobe = s(1, 0)
        self.mais(m["onda"], pit=v * (2.6 + 3 * g) * s(1, .12), yaw=v * (2.2 + 2 * g) * s(1, .3), rol=v * (1.8 + 3.5 * g) * s(1, .05), y=v * (.28 + .5 * g) * sobe)
        self.mais(m["espuma"], pit=v * (2.4 + 4 * g) * s(2, .2), rol=v * (1.6 + 3 * g) * s(1, .28), y=v * (.16 + .5 * g) * s(1, .18), z=v * (.1 + .25 * g) * s(2, .1))
        self.tam[m["onda"]] = self.tam.get(m["onda"], 1.0) * self.cheia * (1 + v * (.018 + .03 * g) * sobe)
        self.tam[m["espuma"]] = self.tam.get(m["espuma"], 1.0) * (1 + v * (.02 + .07 * g) * s(1, .2))
        eixo = self.e.NR[m["olho"]] @ euler(self.e.ossos[m["olho"]]["cubos"][0]["rot"]) @ np.array([0, 0, 1.0]); w = .22 + 1.5 * g; a = np.concatenate([[0], np.cumsum((w[1:] + w[:-1]) / 2 * np.diff(t))]); voltas = max(1, round(a[-1]))
        self.roda[m["olho"]] = (eixo, 360 * voltas * a / a[-1])

    def _barba(self):
        """A barba é de tentáculos, e eles nunca dormem: cada um enrola e desenrola no tempo dele, a ponta sempre atrás da raiz."""
        t, D = self.t, self.dur; volta = self.laco or self.ciclo; v = np.ones(self.n) if volta else np.clip(np.minimum(t, D - t) / .3, 0, 1); q = (1 + .8 * self._lenta(np.asarray(self.bravo, float), .1)) * v
        for i, k in enumerate("de"):
            n = max(1, round((.47 + .1 * i) * D)) if volta else (.47 + .1 * i) * D; s = lambda a: np.sin(2 * np.pi * (n * t / D - a - .3 * i)); l = self.e.lados[k]
            self.mais(f"barba_{k}", pit=2.6 * q * s(0), rol=4.5 * l * q * s(.12)); self.mais(f"barbicha_{k}", pit=8 * q * s(.2), rol=10 * l * q * s(.3)); self.mais(f"bigode_{k}", pit=3 * q * s(.4), rol=5 * l * q * s(.52))

    def _garra(self):
        """A pinça vive: abre enquanto o braço viaja e estala quando ele chega; de braço erguido fica aberta, à mostra."""
        a = self.a[self.e.garra[1]]; volta = self.laco or self.ciclo; anda = np.sqrt(sum(np.gradient(a[c], self.dt) ** 2 for c in ("frente", "abre", "varre"))); i = np.arange(self.n) + max(1, round(.05 / self.dt))
        v = np.clip((self._lenta(anda[i % (self.n - 1)] if volta else anda[np.minimum(i, self.n - 1)], .06) - 70) / 330, 0, 1); alto = np.clip((np.maximum(a["abre"], .7 * a["frente"]) - 30) / 45, 0, 1)
        q = np.clip(.85 * v + .45 * alto + self.tenaz, -.24, 1.15); u = 1 if volta else np.clip(np.minimum(self.t, self.dur - self.t) / .12, 0, 1); self._aberta = q * u if not volta else q

    def assar(self):
        if self.e.mar: import mar; mar.vida(self)
        if self.e.capa and not self.soma: self._caudas()
        if self.e.mare and not self.soma: self._mare()
        if self.e.garra: self._garra()
        if self.e.tem("barbicha_d") and not self.soma: self._barba()
        if self.e.id in SEM_PLACAS and not self.soma: self.copiar("", self.e.efeitos)
        if self.e.id in COLADA:                                 # o que era da cabeça vai para a bola
            self.ppit = self.ppit + .5 * self.cpit; self.pyaw = self.pyaw + .7 * self.cyaw; self.prol = self.prol + .7 * self.crol; hc = self.e.cab_h / self.e.L * .5; self.y = self.y + self.cy * hc; self.z = self.z + self.cz * hc; self.x = self.x + self.cx * hc
            self.cpit, self.cyaw, self.crol, self.cx, self.cy, self.cz = (self.cpit * 0 for _ in range(6)); self.firme = self.firme * 0; self.firme_y = self.firme_y * 0
        if self.assenta is not None and np.any(self.assenta):   # primeiro sem molas, só para medir; duas vezes chega
            m, self.molas = self.molas, 0; self.medindo = True; e = self.e
            partes = [(n, (e.cantos(n) - e.Nb[n]) @ e.NR[n]) for n in e.ordem if n not in e.escondidos and n not in e.efeitos and (n in ("corpo", "peito", "cabeca", "pescoco", e.crista) or n in e.asa.values() or e.mar and n in DUROS) and len(e.cantos(n))]
            for _ in range(2):
                self._assa(); baixo = np.min([(np.einsum("tij,pj->tpi", self.WR[n], q) + self.Wb[n][:, None, :])[..., 1].min(1) for n, q in partes], 0)
                self.y = self.y - self.assenta * (baixo - e.chao) / e.L
            self.molas = m; self.medindo = False
            if e.perna or e.mar: self._desvia(("corpo",))
        elif self.desvia and (self.e.perna or self.e.mar): self._desvia()
        return self._assa()
    def _macio(self, d, jan=.11):
        """O maior valor em volta de cada instante, alisado: nunca fica abaixo do pedido e não dá tranco."""
        n = max(1, int(round(jan / self.dt))); volta = self.laco or self.ciclo
        borda = lambda x: np.concatenate([x[-1 - n:-1], x, x[1:n + 1]]) if volta else np.concatenate([np.full(n, x[0]), x, np.full(n, x[-1])])
        w = borda(d); w = borda(np.array([w[i:i + 2 * n + 1].max() for i in range(len(d))]))
        k = np.hanning(2 * n + 3)[1:-1]; return np.convolve(w, k / k.sum(), "valid")

    def _deita(self, n, PR, Pb, R, pos, S, pv):
        """Pena, pano, corrente ou rabo que varou o chão dobra na raiz e deita em cima dele."""
        e = self.e
        if n not in e._deitam:
            c = e.cantos(n); f = [e.P[m] for m in e.desc(n) if e.pai(m) == n and m in e.deitam]                 # a raiz da peça seguinte também não pode afundar
            e._deitam[n] = ((np.concatenate([c, np.array(f).reshape(-1, 3)]) - e.Nb[n]) @ e.NR[n], min(e.chao, c[:, 1].min()) - .01 * e.H) if len(c) else None
        if e._deitam[n] is None: return R
        q, piso = e._deitam[n]; W = PR @ (R * S[:, None, :]); b = np.einsum("tij,tj->ti", PR, pv + pos - np.einsum("tij,j->ti", R * S[:, None, :], pv)) + Pb
        p = np.einsum("tij,pj->tpi", W, q) + b[:, None]
        if (piso - p[..., 1].min(1)).max() < .004 * e.H: return R
        piv = np.einsum("tij,tj->ti", PR, pv + pos) + Pb; v = p - piv[:, None]; m = v.mean(1); t = np.linalg.norm(m, axis=1, keepdims=True); h = m * [1, 0, 1]
        g0 = h.mean(0); g0 = np.array([0, 0, 1.0]) if np.linalg.norm(g0) < .12 * t.mean() else g0 / np.linalg.norm(g0); h = h + t * g0 * .35      # para que lado ela deita: sempre o mesmo no clipe inteiro
        h = h / (np.linalg.norm(h, axis=1, keepdims=True) + 1e-9); a = np.einsum("tpi,ti->tp", v, h); y = v[..., 1]; r = np.sqrt(a * a + y * y) + 1e-6; f = np.broadcast_to((piso - piv[:, 1])[:, None], y.shape)
        g = np.clip(np.where(y < f, np.arcsin(np.clip(f / r, -1, 1)) - np.arctan2(y, a), 0).max(1), 0, 1.25); u = np.linspace(0, 1, 6)[:, None] * g
        falta = (f[None] - a[None] * np.sin(u)[..., None] - y[None] * np.cos(u)[..., None]).max(2); g = np.take_along_axis(u, falta.argmin(0)[None], 0)[0]      # peça larga: levantar uma ponta afunda a outra; fica no melhor meio
        g = self._macio(g, .05)
        if not self.laco and self.solta_fim: g = g * np.clip((self.dur - self.t) / .08, 0, 1)
        d = eixo_ang(np.cross(h, np.array([0, 1.0, 0])), g); PRr = so_rot(PR); return np.swapaxes(PRr, 1, 2) @ d @ PRr @ R

    def _desvia(self, so=None):
        """Nada entra na terra: o corpo e a cabeça sobem, o rabo deita em cima do chão, a asa abre ou avança o que faltar."""
        e = self.e; m, self.molas = self.molas, 0; self.medindo = True
        if not hasattr(e, "_grupos"):
            cab = set(e.desc("cabeca")); rabo = set(e.desc(e.cauda)) if e.cauda else set(); asas = {k: set(e.desc(e.asa[k])) if e.asa[k] and not e.quatro else set() for k in "de"}; pernas = {n for k in e.perna for n in e.desc(e.perna[k][0])} | e.fincados | {n for m in e.fincados for n in e.desc(m)}
            vale = lambda n: n not in e.efeitos and n not in e.escondidos and n not in pernas and "_lod" not in n and len(e.cantos(n))
            g = {"corpo": [n for n in ("corpo", e.peito, *(DUROS if e.mar else ())) if n in e.ossos and vale(n)], "cabeca": [n for n in e.ordem if n in cab and vale(n)], "rabo": [n for n in e.ordem if n in rabo and vale(n)], **{k: [n for n in e.ordem if n in asas[k] and vale(n)] for k in "de"}}
            e._grupos = {q: [((e.cantos(n) - e.Nb[n]) @ e.NR[n], n) for n in v] for q, v in g.items() if v}
            e._piso = {q: min(e.chao, min(((p @ e.NR[n].T + e.Nb[n])[:, 1].min() for p, n in v))) for q, v in e._grupos.items()}
        def fundo(q): return np.maximum(0, e._piso[q] - .012 * e.H - np.min([(np.einsum("tij,pj->tpi", self.WR[n], p) + self.Wb[n][:, None, :])[..., 1].min(1) for p, n in e._grupos[q]], 0))
        macio = self._macio
        self._assa(); base = {q: fundo(q) for q in e._grupos}
        for volta in range(3):
            ruins = [q for q, d in base.items() if d.max() > .012 * e.H and (not so or q in so) and q not in self.crava]
            if not ruins: break
            virado = np.clip((.45 - gira(self.pit, self.yaw, self.rol)[:, 1, 1]) / .3, 0, 1) if "cabeca" in base else 0      # de ponta-cabeça quem levanta a cabeça do chão é o corpo
            corpo = np.maximum(base.get("corpo", 0), base.get("cabeca", 0) * virado) if "cabeca" in base else base.get("corpo")
            if corpo is not None and ("corpo" in ruins or corpo.max() > .012 * e.H): self.y = self.y + macio(corpo) / e.L
            if "cabeca" in ruins: self.cy = self.cy + macio(np.maximum(0, base["cabeca"] - base["corpo"] if "corpo" in ruins else base["cabeca"])) * (1 - virado) / e.cab_h
            for q in (("rabo", "d", "e") if self.rabo_sobe else ("d", "e")):
                if q not in ruins: continue
                d = base[q]; alvo = [(self.__dict__, "cauda")] if q == "rabo" else [(self.a[q], "abre"), (self.a[q], "frente")]; ganho = []
                for onde, nome in alvo:
                    velho = onde[nome]; onde[nome] = velho + 6.0; self._assa(); ganho.append(d - fundo(q)); onde[nome] = velho
                ganho = np.array(ganho); m_ = d > .012 * e.H; g_ = ganho[:, m_].mean(1) / 6.0; i = int(np.abs(g_).argmax())
                if abs(g_[i]) < 1e-4: continue
                onde, nome = alvo[i]; onde[nome] = onde[nome] + np.sign(g_[i]) * np.minimum(48, macio(d) / abs(g_[i]))
            self._assa(); base = {q: fundo(q) for q in e._grupos}
        self.molas = m; self.medindo = False
    def _assa(self):
        e = self.e; T = self.n; U = np.ones(T); um = np.broadcast_to(np.eye(3), (T, 3, 3))
        WR, Wb = {}, {}; saida = {}
        L, HC = e.L, e.cab_h
        Rcorpo = gira(self.pit, self.yaw, self.rol); move = np.stack([self.x, self.y, -self.z], -1) * L
        # corpo inteiro como movimento do mundo neutro: gira em volta do quadril e anda
        def corpo_leva(p): return np.einsum("tij,j->ti", Rcorpo, np.asarray(p, float) - self.centro) + self.centro + move
        esc = np.stack([1 / np.sqrt(self.est), self.est, 1 / np.sqrt(self.est)], -1)
        mundo = {}
        # pernas
        for k, s in (("d", 1), ("e", -1)):
            if k not in e.perna: continue
            c1, c2, pe = e.perna[k]; q = self.p[k]; so = e.sola[k]
            H0, A0 = e.P[c1], e.P[pe]; D0 = np.array([so["x"], so["y"], so["frente"] * .82 + so["tras"] * .18]); T0 = np.array([so["x"], so["y"], so["tras"] * .9 + so["frente"] * .1])
            H = corpo_leva(H0)
            # o corpo achatado desce o quadril com ele
            H[:, 1] += (self.est - 1) * (H0[1] - e.pivo["corpo"][1])
            Rp = gira(q["pit"], q["yaw"] * s, q["rol"] * s)
            alvo = np.stack([s * q["x"] * L, q["y"] * L, -q["z"] * L], -1)
            # rola na ponta do dedo quando o calcanhar sobe, e no calcanhar quando os dedos sobem
            piv = np.where((q["pit"] >= 0)[:, None], D0, T0)
            Ap = np.einsum("tij,tj->ti", Rp, A0 - piv) + piv + alvo
            q0 = e.cantos(pe) - A0; Ap[:, 1] = e.chao + q["y"] * L - np.einsum("tij,pj->tpi", Rp, q0)[..., 1].min(1)
            w = self.solto[k][:, None]
            if self.solto[k].any():                             # no ar: o pé acompanha o corpo
                alvo2 = np.einsum("tij,tj->ti", Rcorpo, Ap - self.centro) + self.centro + move
                Ap = Ap * (1 - w) + alvo2 * w
                Rs = np.where(self.solto[k][:, None, None] > .5, Rcorpo @ Rp, Rp) if set(np.unique(self.solto[k])) <= {0.0, 1.0} else so_rot(Rp * (1 - w[..., None]) + (Rcorpo @ Rp) * w[..., None])
                Rp = Rs; fundo = Ap[:, 1] + np.einsum("tij,pj->tpi", Rp, q0)[..., 1].min(1); Ap[:, 1] += np.maximum(0, e.chao - fundo)      # nem no ar o pé entra na terra
            Rpe = Rp @ e.NR[pe]
            if c2:
                K0 = e.P[c2]; l1, l2 = np.linalg.norm(K0 - H0), np.linalg.norm(A0 - K0)
                v = Ap - H; d = np.linalg.norm(v, axis=-1); lim = (l1 + l2) * 1.03; Ap = H + v * np.minimum(1, lim / (d + 1e-9))[:, None]      # a perna não estica além do que tem
                v = Ap - H; d = np.linalg.norm(v, axis=-1); est = np.maximum(1, d / ((l1 + l2) * .998)); l1e, l2e = l1 * est, l2 * est
                dd = np.clip(d, abs(l1 - l2) * 1.02 + 1e-3, None); u = v / (d[:, None] + 1e-9)
                # junta para trás (jarrete de ave), no plano do corpo
                tras = np.einsum("tij,j->ti", Rcorpo, np.array([s * .12, 0, 1.0]) * e.joelho); tras = tras - np.sum(tras * u, -1, keepdims=True) * u; tras /= np.linalg.norm(tras, axis=-1, keepdims=True) + 1e-9
                cosA = np.clip((l1e ** 2 + dd ** 2 - l2e ** 2) / (2 * l1e * dd), -1, 1); senA = np.sqrt(1 - cosA ** 2)
                Kp = H + u * (l1e * cosA)[:, None] + tras * (l1e * senA)[:, None]
                def base(dv, tr):
                    y = -dv / (np.linalg.norm(dv, axis=-1, keepdims=True) + 1e-9); z = tr - np.sum(tr * y, -1, keepdims=True) * y; z /= np.linalg.norm(z, axis=-1, keepdims=True) + 1e-9
                    return np.stack([np.cross(y, z), y, z], -1)
                t0 = np.broadcast_to(np.array([s * .12, 0, 1.0]), (T, 3)); tw = np.einsum("tij,j->ti", Rcorpo, np.array([s * .12, 0, 1.0]))
                R1 = base(Kp - H, tw) @ np.swapaxes(base(np.broadcast_to(K0 - H0, (T, 3)), t0), 1, 2)
                R2 = base(Ap - Kp, tw) @ np.swapaxes(base(np.broadcast_to(A0 - K0, (T, 3)), t0), 1, 2)
                mundo[c1] = (R1 @ e.NR[c1], H); mundo[c2] = (R2 @ e.NR[c2], Kp)
            else:
                v = Ap - H; d = np.linalg.norm(v, axis=-1); l0 = np.linalg.norm(A0 - H0)
                R1 = arco(np.broadcast_to(A0 - H0, (T, 3)), v)
                base_ = Ap - np.einsum("tij,j->ti", R1, A0 - H0)      # perna curta: escorrega para dentro do corpo em vez de dobrar
                mundo[c1] = (R1 @ e.NR[c1], base_)
            mundo[pe] = (Rpe, Ap)
        if e.quatro:                                             # patas da frente da Salambrasa: chão embaixo, ombro no corpo
            for k, s in (("d", 1), ("e", -1)):
                n = e.asa[k]; q = e.cantos(n); y = q[:, 1].min(); f = q[q[:, 1] < y + .5]; F0 = np.array([f[:, 0].mean(), y, f[:, 2].mean()])
                a = self.a[k]; F1 = F0 + np.stack([s * a["x"] * L, a["y"] * L, -a["z"] * L], -1); O = corpo_leva(e.P[n])
                R1 = arco(np.broadcast_to(F0 - e.P[n], (T, 3)), F1 - O); mundo[n] = (R1 @ e.NR[n], F1 - np.einsum("tij,j->ti", R1, F0 - e.P[n]))
        dcab = None; plantado = {}; meta = None
        capa = self._capa() if e.capa else None
        for n in e.ordem:
            pai = e.pai(n); PR, Pb = (WR[pai], Wb[pai]) if pai in WR else (um, np.zeros((T, 3)))
            NP = e.NR[pai] if pai in e.NR else np.eye(3)
            if e.id in PESCOCAO and n == PESCOCAO[e.id][0]:      # dobra os dois pedaços para a cabeça chegar aonde mandaram
                a1, a2 = PESCOCAO[e.id]; A0, B0, C0 = e.P[a1], e.P[a2], e.P["cabeca"]; Rpe = so_rot(PR) @ NP.T; piv = np.einsum("tij,j->ti", PR, e.pivo[n] + e.n_pos[n]) + Pb
                off = np.stack([self.cx, self.cy, -self.cz], -1) * HC; fi = self.firme[:, None]; meta = piv + np.einsum("tij,j->ti", Rpe, C0 - A0) + off * fi + np.einsum("tij,tj->ti", Rcorpo, off) * (1 - fi)
                lim = .5 * HC; meta[:, 1] -= lim * np.tanh((self.y - self._lenta(self.y)) * L * self.firme_y / lim)
                v = meta - piv; l1, l2 = np.linalg.norm(B0 - A0), np.linalg.norm(C0 - B0); dn = np.linalg.norm(v, axis=-1); d = np.clip(dn, .45 * (l1 + l2), (l1 + l2) * .995); u = v / (dn[:, None] + 1e-9)
                u0 = (C0 - A0) / np.linalg.norm(C0 - A0); po = (B0 - A0) - np.dot(B0 - A0, u0) * u0; po /= np.linalg.norm(po); pw = np.einsum("tij,j->ti", Rpe, po); tr = pw - np.sum(pw * u, -1, keepdims=True) * u; tr /= np.linalg.norm(tr, axis=-1, keepdims=True) + 1e-9
                ca = np.clip((l1 ** 2 + d ** 2 - l2 ** 2) / (2 * l1 * d), -1, 1); Bp = piv + u * (l1 * ca)[:, None] + tr * (l1 * np.sqrt(1 - ca ** 2))[:, None]; meta = piv + u * d[:, None]
                R1 = arco(np.einsum("tij,j->ti", Rpe, B0 - A0), Bp - piv) @ Rpe; R2 = arco(np.einsum("tij,j->ti", R1, C0 - B0), meta - Bp) @ R1; mundo[a1] = (R1 @ e.NR[a1], piv); mundo[a2] = (R2 @ e.NR[a2], Bp)
            pv = e.pivo[n]; R = np.broadcast_to(euler(e.n_rot[n]), (T, 3, 3)); pos = np.broadcast_to(e.n_pos[n], (T, 3)); S = np.broadcast_to(e.n_esc[n], (T, 3))
            if n in self.tam and n in mundo: S = S * np.broadcast_to(np.asarray(self.tam[n], float), (T,))[:, None]
            if n in self.cru:
                r, p, s_ = self.cru[n]; R = euler(np.array(e.ossos[n]["rot"], float) + r); pos, S = p, s_
            elif n in mundo:
                Rw, Xw = mundo[n]; R = np.swapaxes(so_rot(PR), 1, 2) @ Rw; pos = np.einsum("tij,tj->ti", np.linalg.inv(PR), Xw - Pb) - pv
            else:
                d = None; m = None
                if n == "corpo":
                    d = Rcorpo; m = corpo_leva(e.P[n]) - e.P[n]; S = S * esc
                elif n == e.peito: d = gira(self.ppit, self.pyaw, self.prol)
                elif n in (e.asa["d"], e.asa["e"]) and not e.quatro:
                    k = "d" if n == e.asa["d"] else "e"; s = e.lados[k]; a = self.a[k]
                    w = MORTA + (1 - MORTA) * self.viva if k == e.caida else 1.0
                    if capa: a = {**a, "torce": a["torce"] + capa[k][1], "abre": a["abre"] + capa[k][2]}
                    d = _y(s * a["varre"] * w) @ _z(s * a["abre"] * w) @ _x(a["frente"] * (-w if ERGUIDA.get(e.id) == k else w)) @ _y(s * a["torce"] * w); m = np.stack([s * a["x"], a["y"], -a["z"]], -1) * L
                elif n in (e.braco["d"], e.braco["e"]): k = "d" if n == e.braco["d"] else "e"; s = e.lados[k]; w = MORTA + (1 - MORTA) * self.viva if k == e.caida else 1.0; d = _x(self.a[k]["dobra"] * w) @ _z(s * self.a[k]["leque"] * .5 * w)
                elif n in (e.mao["d"], e.mao["e"]):
                    k = "d" if n == e.mao["d"] else "e"; d = _x(self.a[k]["mao"])
                    if capa: d = _y(-e.lados[k] * capa[k][1] * e.capa["mao"]) @ d                    # a palma continua olhando para a frente
                elif capa and re.fullmatch(r"penas_[de]\d", n): d = _x(capa[n[6]][0][int(n[7])])
                elif capa and n == "quadril": d = gira(-.35 * self.ppit, -.4 * self.pyaw, -.4 * self.prol)      # o quadril faz o contrário do peito
                elif capa and n[:5] == "gola_": d = _z(e.lados[n[5]] * .45 * self.cristaa)
                elif re.fullmatch(r"(leque|remiges|ponta|penas|primarias)_[de]\d?", n) and not e.quatro:
                    k = n.split("_")[1][0]; s = e.lados[k]; a = self.a[k]; f = .5 if n.startswith("penas") else 1.0; d = _z(s * a["leque"] * f)
                elif n == e.boca: d = _x(-self.bico)
                elif n == e.crista: d = gira(self.cristaa * e.crista_sobe, self.cristay, 0)
                elif n == e.cauda: d = gira(self.cauda, self.cauday, self.caudar)       # + = levanta: o rabo aponta para trás, subir é baixar o nariz
                elif re.fullmatch(r"cauda_(alta|media|baixa|fundo)|pluma_\d|leque|topete", n) and self.leque.any():
                    f = {"cauda_alta": 1, "topete": 1, "leque": .5, "cauda_media": .15, "cauda_fundo": -.2, "cauda_baixa": -.8, "pluma_0": 1, "pluma_1": .1, "pluma_2": -.8}[n]
                    d = gira((-1 if n[:5] == "pluma" else 1) * self.leque * f, 0, 0)     # + = abre
                elif n in e.olho:
                    f = self.olhos[:, None]; r, p, s_ = e.olho[n]; R = euler(e.n_rot[n] + r * f); pos = pos + p * f; S = S + s_ * f
                if n in self.tam: S = S * np.broadcast_to(np.asarray(self.tam[n], float), (T,))[:, None]
                if e.garra and n == e.garra[0]: R = euler(e.n_rot[n] + self._aberta[:, None] * np.array(e.garra[2]))
                if n in self.roda: d = eixo_ang(np.broadcast_to(self.roda[n][0], (T, 3)), self.roda[n][1] * G)
                if n in self.extra:
                    r, p = self.extra[n]; dx = gira(r[:, 0], r[:, 1], r[:, 2]); d = dx if d is None else d @ dx; m = p if m is None else m + p
                if d is not None: R = NP.T @ d @ NP @ R
                if m is not None: pos = pos + m @ NP
                if n == "cabeca":
                    # a cabeça no mundo: tira do giro do corpo a parte "firme" e põe o que foi mandado
                    atual = so_rot(PR) @ R; neutro = e.NR[n]
                    delta = atual @ neutro.T; f = self.firme[:, None, None]; delta = so_rot(delta * (1 - f) + np.eye(3) * f)
                    Rw = gira(self.cpit, self.cyaw, self.crol) @ delta @ neutro
                    R = np.swapaxes(so_rot(PR), 1, 2) @ Rw
                    Xw = np.einsum("tij,tj->ti", PR, pv + pos) + Pb
                    off = np.stack([self.cx, self.cy, -self.cz], -1) * HC; fi = self.firme[:, None]; Xw = Xw + off * fi + np.einsum("tij,tj->ti", Rcorpo, off) * (1 - fi)
                    lim = .22 * HC; Xw[:, 1] -= lim * np.tanh((self.y - self._lenta(self.y)) * L * self.firme_y / lim)      # só o sobe e desce ligeiro; a postura leva a cabeça junto
                    if meta is not None: Xw = meta
                    pos = np.einsum("tij,tj->ti", np.linalg.inv(PR), Xw - Pb) - pv
            if n in e.fincados:
                if n not in plantado: self._planta(n, PR, Pb, pv, Rcorpo, corpo_leva, plantado)
                Rq, Xq, w = plantado[n]; PRr = so_rot(PR); Rl = PRr @ R; Xl = np.einsum("tij,tj->ti", PR, pv + pos) + Pb
                d = Rq @ np.swapaxes(Rl, 1, 2); ang = np.arccos(np.clip((np.trace(d, axis1=1, axis2=2) - 1) / 2, -1, 1)); k = np.stack([d[:, 2, 1] - d[:, 1, 2], d[:, 0, 2] - d[:, 2, 0], d[:, 1, 0] - d[:, 0, 1]], -1); k = k / (np.linalg.norm(k, axis=-1, keepdims=True) + 1e-9)
                R = np.swapaxes(PRr, 1, 2) @ np.where((w > .999)[:, None, None], Rq, eixo_ang(k, ang * w) @ Rl); pos = np.einsum("tij,tj->ti", np.linalg.inv(PR), Xl + (Xq - Xl) * w[:, None] - Pb) - pv
                if self.desvia and not any(n in e.desc(e.asa[k]) for k in self.crava if e.asa[k]): R = self._deita(n, PR, Pb, R, pos, S, pv)      # solta do chão, ela bate nele e deita: não atravessa
            if n in e.moles and n not in self.cru and n not in self.sem_mola and self.molas > 0:
                R = self._mola(n, PR, Pb, R, pos, pv)
            if self.molas > 0 and self.desvia and n in e.deitam and n not in self.cru and n not in self.segura: R = self._deita(n, PR, Pb, R, pos, S, pv)
            if n in FLUTUA and "cabeca" in WR: R, pos = self._flutua(PR, R, pos, WR["cabeca"], Wb["cabeca"], *FLUTUA[n])
            WR[n] = PR @ (R * S[:, None, :]); Wb[n] = np.einsum("tij,tj->ti", PR, pv + pos - np.einsum("tij,j->ti", R * S[:, None, :], pv)) + Pb
            saida[n] = (R, pos, S)
        self._pecas(WR, Wb, saida); self.WR, self.Wb = WR, Wb
        return None if self.medindo else self._canais(saida)

    def _capa(self):
        """A capa de penas: {lado: (giro de cada camada, quanto a asa vira a cara para a frente, quanto ela se junta ao corpo)}, tirados do quanto
        a asa está aberta e de para onde ela aponta. Subindo, o leque fecha e corta o ar; descendo, abre e empurra (é o que a asa de verdade faz);
        cada camada sai um pouco depois da outra; e trazida para a frente sem abrir, ela cobre o corpo como um manto."""
        e = self.e; q = e.capa; r = {}; macio = lambda x: (x := np.clip(x, 0, 1)) * x * (3 - 2 * x)
        for k in "de":
            ab, lq, fr = self.a[k]["abre"], self.a[k]["leque"], self.a[k]["frente"]; u = np.clip((ab - 6) / 88, 0, 1.15); u = u * u * (3 - 2 * np.minimum(u, 1)); v = np.gradient(ab, self.dt)
            perto = 1 - macio((ab - 8) / 34); manto = macio((fr - 8) / 22) * (1 - macio((fr - 52) / 30)) * perto; lamina = macio((fr - 50) / 30) * perto
            f = np.clip(u - .3 * np.tanh(self._lenta(v, .05) / 420) * np.clip((ab - 25) / 30, 0, 1), 0, 1.25) + lq / 42 + .45 * manto + .3 * lamina
            n = max(1, round(1.15 * self.dur)); camadas = []
            for i, g in enumerate(q["leque"]):
                at = q["ordem"].index(i) * .028; h = self.t - at
                brisa = self.sopro * (2.2 + .9 * i) * np.sin(2 * np.pi * (n * self.t / self.dur - .17 * i - (.31 if k == "e" else 0)))
                camadas.append(g * (np.interp(h % self.dur, self.t, f) if self.laco else np.interp(h, self.t, f)) + brisa)
            r[k] = (camadas, q["torce"] * np.clip(ab / 95, 0, 1) ** 1.25 + 66 * manto, -14 * manto)
        return r

    def _planta(self, n, PR, Pb, pv, Rcorpo, corpo_leva, saida):
        """Onde ficam os ossos de uma nadadeira (ou tentáculo, ou asa de apoio) com a ponta no chão: {osso: (giro, lugar, quanto vale)}."""
        e = self.e; L = e.L; nome = next(q for q, p in e.plantas.items() if n in p["ossos"]); pl = e.plantas[nome]; c1 = pl["ossos"][0]; fim = pl["ossos"][-1]; s = e.lados[nome[0]]; o = self.q[nome]
        px, py, pz, pit, yaw, rol = (o[a] for a in ("x", "y", "z", "pit", "yaw", "rol"))
        if pl["pe"]: p = self.p[pl["pe"]]; px, py, pz, pit, yaw, rol = px + p["x"], py + p["y"], pz + p["z"], pit + p["pit"], yaw + p["yaw"], rol + p["rol"]
        ar = np.maximum(self.solto["d"], self.solto["e"]) * (nome not in self.agarra); w = np.ones(self.n) - self.ergue[nome]
        if pl["asa"]:
            a = self.a[nome[0]]; m = np.maximum.reduce([np.abs(a["abre"]), np.abs(a["frente"]), np.abs(a["varre"]), np.abs(a["torce"]), 2 * np.abs(a["dobra"])]); u = np.clip((m - 15) / 22, 0, 1); w = w * (1 - u * u * (3 - 2 * u))
        r_ = self.yaw - 360 * np.round(self.yaw / 360); sobra = self.yaw - np.sign(r_) * np.minimum(np.abs(r_), 40 * (180 - np.abs(r_)) / 140); Rs = gira(0 * self.t, sobra, 0 * self.t); off = np.stack([s * px * L, py * L, -pz * L], -1); H0 = e.P[c1]; O = np.einsum("tij,j->ti", PR, pv + e.n_pos[c1]) + Pb
        def no_chao(p0): p = np.einsum("tij,tj->ti", Rs, p0 + off - self.centro) + self.centro; return p
        def no_corpo(p0): return np.einsum("tij,tj->ti", Rcorpo, p0 + off - self.centro) + corpo_leva(self.centro)
        ar_ = ar[:, None]
        if pl["jeito"] == "mao":
            A0 = e.P[fim]; Rp = gira(pit, yaw * s, rol * s); chao = Rs @ Rp; carrega = Rcorpo @ Rp; Ap = no_chao(A0); Ap[:, 1] = e.chao + py * L - np.einsum("tij,pj->tpi", chao, pl["q0"])[..., 1].min(1)
            Ap = Ap * (1 - ar_) + no_corpo(A0) * ar_; Rf = so_rot(chao * (1 - ar_[..., None]) + carrega * ar_[..., None]) if ar.any() else chao
            v = Ap - O; d = np.linalg.norm(v, axis=-1); l0 = np.linalg.norm(A0 - H0); Ap = O + v * np.minimum(1, 1.35 * l0 / (d + 1e-9))[:, None]; v = Ap - O
            R1 = arco(np.broadcast_to(A0 - H0, (self.n, 3)), v); saida[c1] = (R1 @ e.NR[c1], Ap - np.einsum("tij,j->ti", R1, A0 - H0), w); saida[fim] = (Rf @ e.NR[fim], Ap, w); return
        F0 = pl["ponta"]; F = no_chao(F0); F[:, 1] = e.chao + .01 * e.H + py * L; F = F * (1 - ar_) + no_corpo(F0) * ar_; v = F - O
        if pl["jeito"] == "ponta":
            l0 = np.linalg.norm(F0 - H0); R1 = arco(np.broadcast_to(F0 - H0, (self.n, 3)), v); X = F - np.einsum("tij,j->ti", R1, F0 - H0) - O; d = np.linalg.norm(X, axis=-1); X = O + X * np.minimum(1, .2 * l0 / (d + 1e-9))[:, None]
            saida[c1] = (R1 @ gira(pit, yaw * s, rol * s) @ e.NR[c1], X, w); return
        K0 = e.P[fim]; l1, l2 = np.linalg.norm(K0 - H0), np.linalg.norm(F0 - K0); d = np.clip(np.linalg.norm(v, axis=-1), abs(l1 - l2) * 1.03 + 1e-3, (l1 + l2) * .998); u = v / (np.linalg.norm(v, axis=-1, keepdims=True) + 1e-9)
        u0 = (F0 - H0) / np.linalg.norm(F0 - H0); polo0 = (K0 - H0) - np.dot(K0 - H0, u0) * u0; polo0 /= np.linalg.norm(polo0); pw = np.einsum("tij,j->ti", Rcorpo, polo0); tr = pw - np.sum(pw * u, -1, keepdims=True) * u; tr /= np.linalg.norm(tr, axis=-1, keepdims=True) + 1e-9
        ca = np.clip((l1 ** 2 + d ** 2 - l2 ** 2) / (2 * l1 * d), -1, 1); Kp = O + u * (l1 * ca)[:, None] + tr * (l1 * np.sqrt(1 - ca ** 2))[:, None]; Fp = O + u * d[:, None]
        def base(dv, p): y = dv / (np.linalg.norm(dv, axis=-1, keepdims=True) + 1e-9); z = p - np.sum(p * y, -1, keepdims=True) * y; z /= np.linalg.norm(z, axis=-1, keepdims=True) + 1e-9; return np.stack([np.cross(y, z), y, z], -1)
        t0 = np.broadcast_to(polo0, (self.n, 3)); R1 = base(Kp - O, pw) @ np.swapaxes(base(np.broadcast_to(K0 - H0, (self.n, 3)), t0), 1, 2); R2 = base(Fp - Kp, pw) @ np.swapaxes(base(np.broadcast_to(F0 - K0, (self.n, 3)), t0), 1, 2)
        saida[c1] = (R1 @ e.NR[c1], O, w); saida[fim] = (R2 @ e.NR[fim], Kp, w)

    def _lenta(self, v, jan=.26):
        """A parte lenta de um controle (média em volta de cada instante)."""
        n = max(1, int(round(jan / self.dt)))
        if self.laco:
            if 2 * n + 1 >= self.n - 1: return np.full(self.n, v[:-1].mean())
            w = np.concatenate([v[-1 - n:-1], v, v[1:n + 1]])
        else: w = np.concatenate([np.full(n, v[0]), v, np.full(n, v[-1])])
        k = np.hanning(2 * n + 3)[1:-1]; return np.convolve(w, k / k.sum(), "valid")

    def _flutua(self, PR, R, pos, HR, Hb, f, zeta):
        """Coisa solta no ar em cima da cabeça (a coroa do Alectarion): vai atrás dela com atraso e tomba um pouco para onde puxam."""
        e = self.e; alvo = np.einsum("tij,j->ti", HR, (e.P["cabeca"] - e.Nb["cabeca"]) @ e.NR["cabeca"]) + Hb - e.P["cabeca"]; alvo[:, 1] = np.where(alvo[:, 1] < 0, alvo[:, 1] * .8, alvo[:, 1])      # desce menos que ela, para não encostar
        w = 2 * math.pi * f; T = self.n; sub = 4; h = self.dt / sub; voltas = 3 if self.laco else 1
        p = alvo[0].copy(); v = np.zeros(3); res = np.zeros((T, 3)); vel = np.zeros((T, 3))
        for _ in range(voltas):
            for i in range(T):
                a, b = alvo[max(0, i - 1)], alvo[i]
                for s_ in range(sub if i else 0): v = v + (w * w * (a + (b - a) * (s_ + 1) / sub - p) - 2 * zeta * w * v) * h; p = p + v * h
                res[i] = p; vel[i] = v
        if not self.laco and self.solta_fim:                       # acaba junto com a cabeça, sem tranco
            u = np.clip((self.dur - self.t) / .3, 0, 1); u = (u * u * (3 - 2 * u))[:, None]; res = alvo + (res - alvo) * u; vel = vel * u
        k = 14 * np.tanh(vel / (1.6 * e.H)); tomba = gira(-k[:, 2], 0 * self.t, -k[:, 0])
        inv = np.linalg.inv(PR); return np.swapaxes(so_rot(PR), 1, 2) @ tomba @ so_rot(PR) @ R, pos + np.einsum("tij,tj->ti", inv, res)

    def _mola(self, n, PR, Pb, R, pos, pv):
        """Simula a ponta da peça presa por mola na posição dela e devolve o giro que olha para essa ponta."""
        e = self.e; f, zeta, lim, peso = e.moles[n]; w = 2 * math.pi * f; braco = .2 * e.H
        Rw = so_rot(PR) @ R; rigido = np.einsum("tij,j->ti", Rw @ e.NR[n].T, e.ponta[n])            # direção se fosse dura
        piv = np.einsum("tij,tj->ti", PR, pv + pos) + Pb
        alvo = piv + rigido * braco
        if self.vento: alvo = alvo + np.array([0, .15, 1.0]) * braco * math.tan(self.vento * G) * peso * .6
        A = alvo.tolist(); T = self.n; voltas = 3 if self.laco else 1; sub = 4; h = self.dt / sub; c1 = 2 * zeta * w; w2 = w * w
        # molas mais duras em clipes curtos demais dariam tranco: o passo é pequeno e estável
        px, py, pz = A[0]; vx = vy = vz = 0.0; res = []
        seq = (list(range(T - 1)) * voltas + [T - 1]) if self.laco else list(range(T))
        ini = len(seq) - T
        ant = A[seq[0]]
        for j, i in enumerate(seq):
            at = A[i]; tx, ty, tz = at; ux = (tx - ant[0]) / self.dt; uy = (ty - ant[1]) / self.dt; uz = (tz - ant[2]) / self.dt
            if j and seq[j - 1] > i: ux = uy = uz = 0.0
            for s_ in range(sub):
                g = (s_ + 1) / sub; qx = ant[0] + (tx - ant[0]) * g; qy = ant[1] + (ty - ant[1]) * g; qz = ant[2] + (tz - ant[2]) * g
                vx += (w2 * (qx - px) + c1 * (ux * .55 - vx)) * h; vy += (w2 * (qy - py) + c1 * (uy * .55 - vy)) * h; vz += (w2 * (qz - pz) + c1 * (uz * .55 - vz)) * h
                px += vx * h; py += vy * h; pz += vz * h
            ant = at
            if j >= ini: res.append((px, py, pz))
        X = np.array(res); v = X - piv; d = arco(rigido, v)
        ang = np.arccos(np.clip((np.trace(d, axis1=1, axis2=2) - 1) / 2, -1, 1)); k = np.stack([d[:, 2, 1] - d[:, 1, 2], d[:, 0, 2] - d[:, 2, 0], d[:, 1, 0] - d[:, 0, 1]], -1)
        k = k / (np.linalg.norm(k, axis=-1, keepdims=True) + 1e-9)
        lm = lim * G * self.molas; ang = lm * np.tanh(ang * peso * self.molas / lm)               # chega ao limite sem bater nele
        if not self.laco and self.solta_fim:
            u = np.clip((self.dur - self.t) / self.solta_fim, 0, 1); ang = ang * u * u * (3 - 2 * u)
        d = eixo_ang(k, ang); PRr = so_rot(PR)
        return np.swapaxes(PRr, 1, 2) @ d @ PRr @ R

    # -------------------------------------------------- guardar
    def _emenda(self, saida):
        """O que se repete acaba exatamente onde começa, e quem se levanta parte da pose em que caiu: a sobra some aos poucos."""
        def leva(R, pos, S, R1, p1, S1, u):                         # aproxima a pose da pedida, no quanto u manda (0 a 1) em cada instante
            E = R1 @ np.swapaxes(R[self._em], 0, 1); a = math.acos(max(-1.0, min(1.0, (np.trace(E) - 1) / 2)))
            if a > .002:
                k = np.array([E[2, 1] - E[1, 2], E[0, 2] - E[2, 0], E[1, 0] - E[0, 1]]); n = np.linalg.norm(k)
                if n < 1e-6: q = (E + np.eye(3)) / 2; k = q[:, np.argmax(np.diag(q))]; n = np.linalg.norm(k)      # meia-volta exata
                if n > 1e-6: R = eixo_ang(np.broadcast_to(k / n, (self.n, 3)), a * u) @ R
            return R, pos + (p1 - pos[self._em]) * u[:, None], S + (S1 - S[self._em]) * u[:, None]
        if self.laco or self.ciclo or self.soma:
            w = min(.3, .25 * self.dur); u = np.clip((self.t - self.dur + w) / w, 0, 1); u = u * u * (3 - 2 * u); self._em = -1
            for n, (R, pos, S) in saida.items(): R, pos, S = (np.array(np.broadcast_to(x, (self.n,) + x.shape[1:])) for x in (R, pos, S)); saida[n] = leva(R, pos, S, R[0], pos[0], S[0], u)
        elif self.parte_de:
            w = .5; u = 1 - np.clip(self.t / w, 0, 1); u = u * u * (3 - 2 * u); self._em = 0
            for n, (R, pos, S) in saida.items():
                if n in self.parte_de: saida[n] = leva(np.array(R), np.array(pos), np.array(S), *self.parte_de[n], u)
        self.ultima = {n: (np.array(R[-1]), np.array(pos[-1]), np.array(S[-1])) for n, (R, pos, S) in saida.items()}

    def _canais(self, saida):
        self._emenda(saida)
        e = self.e; ossos = {}; tp = .0032 * e.H                          # erro que ninguém vê: menos de um por cento da altura do bicho na ponta de cada osso
        vivos = {n for n in e.efeitos if n not in self.cru and n not in self.extra and n not in self.tam and n not in self.segura and n not in {f[0] for f in self.fios} and n not in ("nuvem", "bastao")} if self.so_corpo else ()
        for n in e.ordem:
            if n in vivos and n not in FLUTUA: continue
            R, pos, S = saida[n]; rep = np.array(e.ossos[n]["rot"], float); r = para_euler(R); c = {}; tr = e.folga(n)
            if self.soma:
                r = r - r[0]; p = pos - pos[0];              # a diferença é para o começo dele: de pé, a perna já vem dobrada
                q = np.where(e.n_esc[n] > .02, S / np.maximum(e.n_esc[n], .02), 1.0)
                if np.abs(r).max() < .12 and np.abs(p).max() < .012 and np.abs(q - 1).max() < .003: continue
                if np.abs(r).max() >= .12 or np.abs(rep).max() > 1e-6: c["rotation"] = enxuga(self.t, (r + rep) * [-1, -1, 1], tr, self.laco)      # o GeckoLib tira o repouso do que é somado
                if np.abs(p).max() >= .012: c["position"] = enxuga(self.t, p * [-1, 1, 1], tp, self.laco)
                if np.abs(q - 1).max() >= .003: c["scale"] = enxuga(self.t, q, .007, self.laco)
            else:
                r = r - rep; r = r - 360 * np.round(r[0] / 360)
                if np.abs(r).max() > .04: c["rotation"] = enxuga(self.t, r * [-1, -1, 1], tr, self.laco)
                if np.abs(pos).max() > .004: c["position"] = enxuga(self.t, pos * [-1, 1, 1], tp, self.laco)
                if np.abs(S - 1).max() > .002: c["scale"] = enxuga(self.t, S, .007, self.laco)
                if not c and n in self.obrigados: c["rotation"] = [0, 0, 0]
            if c: ossos[n] = c
        d = {"animation_length": round(self.dur, 4), "bones": ossos}
        if self.laco: d = {"loop": True, **d}
        return d

    # -------------------------------------------------- medidas para conferir
    def sola(self, k):
        """Altura e posição (frente) do ponto mais baixo do pé, quadro a quadro, no mundo (unidades)."""
        e = self.e; pe = e.perna[k][2]; q = e.cantos(pe); loc = (q - e.Nb[pe]) @ e.NR[pe]
        w = np.einsum("tij,pj->tpi", self.WR[pe], loc) + self.Wb[pe][:, None, :]
        return w


def _sen(u): return 1 - np.cos(u * np.pi / 2)
def _dois(f): return lambda u: np.where(u < .5, f(u * 2) / 2, 1 - f((1 - u) * 2) / 2)
PASSAGENS = {"linear": lambda u: u, "easeinoutsine": _dois(_sen), "easeinsine": _sen, "easeoutsine": lambda u: 1 - _sen(1 - u), "easeinoutcubic": _dois(lambda u: u ** 3), "easeincubic": lambda u: u ** 3, "easeoutcubic": lambda u: 1 - (1 - u) ** 3,
             "easeinoutquad": _dois(lambda u: u * u), "easeinquart": lambda u: u ** 4, "easeoutquart": lambda u: 1 - (1 - u) ** 4}      # as mesmas contas do GeckoLib
_PESO = {}
def _pesos(m):
    if m not in _PESO: u = np.arange(1, m) / m; _PESO[m] = np.stack([f(u) for f in PASSAGENS.values()])            # (passagem, instante)
    return _PESO[m]
_NOMES = list(PASSAGENS)

def enxuga(t, v, tol, laco):
    """Guarda o mínimo de quadros: de cada um, vai o mais longe que alguma das curvas prontas do GeckoLib alcança sem errar mais que tol."""
    v = np.round(np.asarray(v, float), 2); n = len(t)
    if np.abs(v - v[0]).max() < tol * .5: return [_n(x) for x in v[0]]
    def cabe(a, b):
        if b - a < 2: return "linear"
        w = _pesos(b - a)[:, :, None]; d = np.abs(v[a] + (v[b] - v[a]) * w - v[a + 1:b]).reshape(len(_NOMES), -1).max(1); i = 0 if d[0] <= tol else int(d.argmin())
        return _NOMES[i] if d[i] <= tol else None
    r = {_k(t[0]): [_n(x) for x in v[0]]}; a = 0
    while a < n - 1:
        b, j, p = a + 1, "linear", 1
        while a + 2 * p <= n - 1 and (q := cabe(a, a + 2 * p)): p *= 2; b, j = a + p, q
        while p > 1:                                               # acerta o comprimento, metade por metade
            p //= 2
            if b + p <= n - 1 and (q := cabe(a, b + p)): b, j = b + p, q
        if b == a + 1 and a + 2 <= n - 1 and (q := cabe(a, a + 2)): b, j = a + 2, q
        x = [_n(k) for k in v[b]]; r[_k(t[b])] = x if j == "linear" else {"vector": x, "easing": j}; a = b
    return r
def _n(x): x = round(float(x), 2); return 0 if x == 0 else (int(x) if x == int(x) else x)
def _k(x): s = f"{x:.4f}".rstrip("0").rstrip("."); return s or "0"

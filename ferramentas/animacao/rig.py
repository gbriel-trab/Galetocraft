"""Lê o .geo.json de uma espécie e descobre o papel de cada osso (o 'rig'), para o gerador de animações.

Aceita os nomes do contrato (docs/animacao/CONTRATO_RIG.md) e alguns sinônimos (inglês do Cobblemon). O lado de cada
osso vem da POSIÇÃO do pivô (x > 0 no arquivo = esquerda real), não do sufixo: um modelo com '_e' e '_d' trocados
ainda anima certo (o contrato pede o sufixo certo, mas o detector não depende dele).
"""
import re
from pathlib import Path
import bedrock

SINONIMOS = {
    "corpo": ["corpo", "body", "torso"],
    "peito": ["peito", "torso2", "chest"],
    "pescoco": ["pescoco", "neck", "gola"],
    "cabeca": ["cabeca", "head"],
    "cabeca_anim": ["cabeca_anim", "head_angle"],
    "crista": ["crista", "comb", "crest"],
    "barbela": ["barbela", "wattle"],
    "bico_inf": ["bico_inf", "bico_inferior", "mandibula", "maxila", "jaw"],
    "bico_sup": ["bico_sup", "bico_superior", "beak"],
    "cauda": ["cauda", "tail"],
}

PADROES_ANIMAVEIS = [r"(perna|coxa)_[de]", r"perna_[ft][de]", r"(tarso|canela)_[de]", r"(pe|pata)_[de]", r"asa_[de][23]?", r"palpebra_[de]",
                     r"olho_[de]", r"orelha_[de]", r"talisma_[de]", r"manto_[de]", r"guelra_[de]_\d+", r"asa_inseto.*",
                     r"raiz", r"cabeca_ia", r"dedos_[de]", r"ponto_.+", r"palpebras"]

def animavel(nome):
    """O gerador pode animar este osso? (um otimizador de modelo não pode fundi-lo com o pai)."""
    if "_lod" in nome or "_brilho" in nome: return False
    if any(nome in s for s in SINONIMOS.values()): return True
    return any(re.fullmatch(p, nome) for p in PADROES_ANIMAVEIS)

class Rig:
    def __init__(self, geo):
        self.caminho = Path(geo)
        self.ossos, _ = bedrock.carregar_geo(geo)
        self.filhos = {}
        for n, o in self.ossos.items(): self.filhos.setdefault(o["pai"], []).append(n)
        nomes = list(self.ossos)          # ordem do arquivo: a saída do gerador fica sempre igual
        self.papel = {}
        for papel, sins in SINONIMOS.items():
            for s in sins:
                if s in nomes: self.papel[papel] = s; break
        # pares por lado (esquerda real = +1)
        def pares(padrao):
            achados = [n for n in nomes if re.fullmatch(padrao, n)]
            return {self.lado(n): n for n in achados if self.lado(n) != 0}
        self.pernas = pares(r"(perna|coxa)_[de]")       # coxa/canela: nomes das entregas do GPT (coxa = perna, canela = tarso)
        self.pernas_q = {k: pares(rf"perna_{k}[de]") for k in ("f", "t")}  # quadrúpede: f = frente, t = trás
        self.quadrupede = bool(self.pernas_q["f"]) and bool(self.pernas_q["t"])
        self.tarsos = pares(r"(tarso|canela)_[de]")
        self.pes = pares(r"(pe|pata)_[de]")
        self.asas = pares(r"asa_[de]")
        self.asas2 = pares(r"asa_[de]2")
        self.asas3 = pares(r"asa_[de]3")
        self.palpebras = pares(r"palpebra_[de]")
        # um osso só para as duas (entregas do GPT); nas primeiras formas ele se chama "piscar"
        self.palpebra_unica = next((n for n in ("palpebras", "piscar") if n in self.ossos), None)
        self.olhos = pares(r"olho_[de]")
        self.orelhas = pares(r"orelha_[de]")
        self.talismas = pares(r"talisma_[de]")
        self.mantos = pares(r"manto_[de]")
        self.guelras = {}
        for n in nomes:
            m = re.fullmatch(r"guelra_([de])_(\d+)", n)
            if m: self.guelras.setdefault(self.lado(n), []).append(n)
        for v in self.guelras.values(): v.sort()
        self.asas_inseto = sorted(n for n in nomes if n.startswith("asa_inseto"))
        self.cadeias = self._cadeias()
        # medidas (unidades do modelo; 16 = 1 bloco)
        ys = [y for o in self.ossos.values() for c in o["cubos"] for y in (c["de"][1], c["ate"][1])]
        self.altura = max(ys) - min(0.0, min(ys)) if ys else 16.0
        pernas = list(self.pernas.values()) or [n for d in self.pernas_q.values() for n in d.values()]
        self.quadril = max(self.ossos[n]["pivo"][1] for n in pernas) if pernas else self.altura * 0.35

    def lado(self, nome):
        return bedrock.lado(self.ossos, nome)

    def tem(self, nome): return nome in self.ossos

    def repouso(self, nome):
        """Rotação de repouso NO ARQUIVO (rx, ry, rz)."""
        rx, ry, rz = self.ossos[nome]["rot"]
        return (-rx, -ry, rz)

    def _cadeias(self):
        """Cadeias encadeadas pai->filho com nomes <prefixo>_<n> ou <prefixo><n>_<m> (penas, rabos, cipós)."""
        cad = {}
        for n in self.ossos:
            m = re.fullmatch(r"(.+?)_?(\d+)", n)
            if not m or n.startswith(("perna", "asa_", "guelra", "palpebra", "olho")): continue
            if "_lod" in n or "_brilho" in n: continue
            cad.setdefault(m.group(1), []).append((int(m.group(2)), n))
        saida = {}
        for pref, lista in cad.items():
            lista.sort()
            nomes = [n for _, n in lista]
            if len(nomes) < 2: continue
            # tem de ser uma cadeia (cada um filho do anterior) para ondular como chicote
            encadeado = all(self.ossos[nomes[i]]["pai"] == nomes[i - 1] for i in range(1, len(nomes)))
            saida[pref] = {"ossos": nomes, "encadeado": encadeado}
        return saida

    def resumo(self):
        linhas = [f"rig {self.caminho.name}: altura {self.altura:.1f} un ({self.altura / 16:.2f} blocos), quadril {self.quadril:.1f} un",
                  "  papéis: " + ", ".join(f"{k}={v}" for k, v in self.papel.items()),
                  f"  pernas {self.pernas or self.pernas_q}  tarsos {self.tarsos}  pés {self.pes}",
                  f"  asas {self.asas} seg2 {self.asas2} seg3 {self.asas3}",
                  f"  pálpebras {self.palpebras or (self.palpebra_unica and 'palpebras (osso único)') or 'NÃO (sem piscar)'}  bico_inf {self.papel.get('bico_inf', 'NÃO (bico não abre)')}",
                  "  cadeias: " + ", ".join(f"{p}[{len(c['ossos'])}{'' if c['encadeado'] else ' soltas'}]" for p, c in self.cadeias.items())]
        extras = {"orelhas": self.orelhas, "guelras": self.guelras, "talismãs": self.talismas, "manto": self.mantos,
                  "asas de inseto": self.asas_inseto}
        linhas.append("  extras: " + ", ".join(f"{k}={v}" for k, v in extras.items() if v))
        return "\n".join(linhas)

"""A voz de cada galeto, feita do zero: uma garganta de conta e uma receita por espécie (receitas.py). Nenhum som gravado de ninguém.

    python3 ferramentas/sons/voz.py [--saida PASTA] [--ver PASTA] [id…]

Grava seis arquivos por espécie em assets/galetocraft/sounds/voz/<id>: chamado_1 e chamado_2 (à toa, baixinho), canto (o cocoricó dela),
dor, queda e alegria, e os declara em sounds.json. Com --saida grava só os arquivos, em outro lugar; com --ver, desenha o espectro de cada
um. A semente é fixa: rodar de novo dá os mesmos arquivos. No jogo, quem decide se a voz vale é galetocraft_dados/vozes.json.
"""
import json
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ave import TAXA, curva, espectro, gravar, pontas, tempo
from materia import amaciar, chiado, cortar_grave, somar

DESTINO = Path(__file__).resolve().parents[2] / "galetocraft/src/main/resources/assets/galetocraft/sounds/voz"
SONS = ("chamado_1", "chamado_2", "canto", "dor", "queda", "alegria")
# a força com que cada som se ouve (dB com peso A, na média dos trechos mais fortes): a galinha do Minecraft canta à toa entre -27 e -21
FORCA = {"chamado_1": -24, "chamado_2": -24, "canto": -18.5, "dor": -19, "queda": -19.5, "alegria": -20}

# onde a garganta ressoa em cada vogal, em Hz, para um bicho do tamanho de uma galinha (a do Minecraft ressoa em volta de 700)
VOGAIS = {"u": (520, 960, 2900), "o": (690, 1180, 3000), "ó": (840, 1400, 3100), "a": (980, 1700, 3200), "é": (800, 2050, 3200), "e": (680, 2200, 3200), "i": (560, 2400, 3300)}


class Voz:
    """O jeito de cantar de uma espécie.

    base: a altura do tom 0, em Hz; tamanho: garganta grande < 1 < garganta pequena; brilho: quanto os harmônicos caem (1 = cheia, 2,4 = flauta);
    sopro: quanto ar passa junto; veludo: quanto a nota é feita de ar (como na flauta); rouco: quanto a voz treme à toa; ronco: quanto ela ronca
    embaixo; oco: som de cano ou de caixa vazia (só os harmônicos ímpares); treme: (semitons, vezes por segundo); cede: quanto a sílaba perde força até o fim (0,25 = cantada, 2,5 = cacarejo)."""

    def __init__(self, tom, tamanho=None, brilho=0.7, sopro=0.05, veludo=0.10, rouco=0.004, ronco=0.0, treme=(0.35, 5.6), entra=0.014, sai=0.07, sobe=-2.0, cai=-1.5, nasal=0.0, oco=0.0, cede=0.25, pele=None):
        self.base, self.tamanho = 470 * tom, tamanho or tom ** 0.42
        self.brilho, self.sopro, self.veludo, self.rouco, self.ronco, self.treme = brilho, sopro, veludo, rouco, ronco, treme
        self.entra, self.sai, self.sobe, self.cai, self.nasal, self.oco, self.cede, self.pele = entra, sai, sobe, cai, nasal, oco, cede, pele

    def outra(self, **muda):
        """A mesma voz com alguma coisa diferente."""
        v = object.__new__(Voz); v.__dict__.update(self.__dict__); v.__dict__.update(muda); return v

    def nota(self, silaba, dura, tons, forca=1.0, sorte=None, **muda):
        """Uma sílaba. silaba: consoante (k t b r h, ou nada) e uma ou duas vogais; tons: um número, (de, até) ou {fração do tempo: tom}."""
        v = self.outra(**muda) if muda else self
        t = tempo(dura); u = t / dura
        som_de = silaba[0] if silaba[0] in "ktbrh" else ""; vogais = silaba[len(som_de):]
        if not isinstance(tons, dict): tons = {0: tons, 1: tons} if np.isscalar(tons) else {0: tons[0], 1: tons[1]}
        # chega na nota por baixo, treme quando ela é comprida, e solta caindo
        chega = min(0.35, 0.045 / dura); solta = min(0.3, 0.07 / dura)
        tom = curva(tons, u) + v.sobe * np.exp(-u / (chega / 1.6)) + v.cai * np.clip((u - 1 + solta) / solta, 0, 1) ** 2
        fundo, vezes = v.treme; tom = tom + fundo * np.clip((t - 0.16) / 0.25, 0, 1) * np.sin(2 * np.pi * vezes * t)
        toa = lambda vezes: np.interp(t, np.linspace(0, dura, max(4, int(dura * vezes))), sorte.standard_normal(max(4, int(dura * vezes))))
        tom = tom + 12 * v.rouco * toa(75) + 0.09 * toa(6)
        altura = v.base * 2 ** (tom / 12)
        # a garganta: vai de uma vogal à outra, e o primeiro ressoo nunca fica abaixo da nota (como faz quem canta)
        a, b = (np.array(VOGAIS[x]) * v.tamanho for x in (vogais[0], vogais[-1]))
        vai = curva({0: 0, 0.25: 0.15, 0.7: 1, 1: 1}, u); abre = np.clip(t / 0.05, 0, 1) if som_de == "b" else 1
        f1, f2, f3 = (x + (y - x) * vai for x, y in zip(a, b)); f1 = np.maximum(f1 * (0.6 + 0.4 * abre), altura * 1.04); f2 = np.maximum(f2, f1 * 1.35)
        fase = 2 * np.pi * np.cumsum(altura) / TAXA; som = np.zeros_like(t)
        for n in range(1, 34):
            f = altura * n
            if f.min() > 9500: break
            peso = 0.07 + np.exp(-0.5 * ((f - f1) / (0.24 * f1 + 40)) ** 2) + 0.75 * np.exp(-0.5 * ((f - f2) / (0.17 * f2)) ** 2) + 0.22 * np.exp(-0.5 * ((f - f3) / (0.15 * f3)) ** 2)
            if v.nasal: peso = peso * (1 - 0.8 * v.nasal * np.exp(-0.5 * ((f - 1.45 * f1) / (0.2 * f1)) ** 2)) + 0.6 * v.nasal * np.exp(-0.5 * ((f - 1900 * v.tamanho) / 260) ** 2)
            if n % 2 == 0: peso = peso * (1 - v.oco)
            ar = 1 + v.veludo * (1 + 0.4 * n) * toa(110) if v.veludo else 1
            som += np.where(f < 9500, n ** -v.brilho * peso, 0) * ar * np.sin(n * fase + 0.7 * n * n)
        if v.ronco: som *= 1 - v.ronco * (0.5 + 0.5 * np.sin(fase / 2 + 0.6))
        som /= np.sqrt(np.mean(som ** 2)) + 1e-9
        if v.sopro:
            ar = chiado(len(t), [(float(np.mean(f1)), 0.35, 1), (float(np.mean(f2)), 0.3, 0.6), (float(np.mean(f3)), 0.35, 0.3)], sorte); som += v.sopro * ar
        if v.pele: som = v.pele(som, t, altura, sorte)
        # a força: entra macia, cede um pouco e solta
        entra, sai = min(v.entra, dura * 0.3), min(v.sai, dura * 0.45)
        molde = np.sin(np.clip(t / entra, 0, 1) * np.pi / 2) ** 2 * np.cos(np.clip((t - dura + sai) / sai, 0, 1) * np.pi / 2) ** 2 * np.exp(-v.cede * u)
        if som_de == "r": molde = molde * (1 - 0.7 * np.exp(-t / 0.06) * (0.5 - 0.5 * np.cos(2 * np.pi * 27 * t)))
        som = som * molde
        if som_de in "kt" and som_de:
            n = int(0.011 * TAXA); bate = chiado(n, [((1500 if som_de == "k" else 2300) * v.tamanho, 0.45, 1)], sorte) * np.exp(-np.arange(n) / (0.0035 * TAXA))
            bate[:20] *= np.linspace(0, 1, 20); som[:n] += 0.42 * bate
        elif som_de == "h":
            n = min(len(t), int(0.09 * TAXA)); som[:n] += 0.35 * chiado(n, [(float(np.mean(f1)) * 1.6, 0.7, 1)], sorte) * np.sin(np.linspace(0, np.pi, n)) ** 2
        return forca * som


class Frase:
    """Uma frase: as sílabas uma depois da outra. marcas guarda onde cada uma caiu, para a matéria saber onde entrar."""

    def __init__(self, voz, notas, semente, folga=0.0):
        self.voz, self.notas, self.sorte, self.marcas, partes, agora = voz, notas, np.random.default_rng(semente), [], [], folga
        for n in notas:
            silaba, dura, tons, pausa, forca, muda = (*n, *(None, None, None, 0.0, 1.0, {})[len(n):])
            if silaba:
                partes.append((agora, voz.nota(silaba, dura, tons, forca, self.sorte, **muda))); self.marcas.append((agora, dura, tons, forca))
            agora += dura + pausa
        self.dura = agora; self.som = np.zeros(int(agora * TAXA) + 1)
        for onde, som in partes: somar(self.som, som, onde)

    def tom(self, i, fim=False):
        """O tom da sílaba i, no começo ou no fim."""
        x = self.marcas[i][2]
        return x if np.isscalar(x) else (x[max(x)] if fim else x[min(x)]) if isinstance(x, dict) else x[-1 if fim else 0]

    def hz(self, i, fim=False):
        return self.voz.base * 2 ** (self.tom(i, fim) / 12)

    def cresce(self, segundos):
        """Mais lugar no fim, para o que fica soando."""
        self.som = np.concatenate([self.som, np.zeros(int(segundos * TAXA))]); return self

    def soma(self, pedaco, onde, forca=1.0):
        somar(self.som, forca * pedaco, onde); return self


def peso_do_ouvido(som):
    """O som como o ouvido da gente o pesa (curva A): menos os graves e os muito agudos."""
    f = np.maximum(np.fft.rfftfreq(len(som), 1 / TAXA), 1) ** 2
    a = 12194 ** 2 * f * f / ((f + 20.6 ** 2) * np.sqrt((f + 107.7 ** 2) * (f + 737.9 ** 2)) * (f + 12194 ** 2)) * 10 ** 0.1
    return np.fft.irfft(np.fft.rfft(som) * a, len(som))


def ouvida(som):
    """Com que força se ouve, em dB: a média do terço mais forte, em janelas de 50 ms."""
    y = peso_do_ouvido(np.concatenate([som, np.zeros(2205)])); q = int(0.05 * TAXA)
    p = [np.sqrt(np.mean(y[i:i + q] ** 2)) for i in range(0, max(1, len(y) - q), q // 2)]
    return 20 * np.log10(np.mean(sorted(p)[-max(1, len(p) // 3):]) + 1e-9)


def acabar(som, forca, grave=90, sai=0.03):
    """Tira o que cansa, põe na força certa e arredonda o que passaria do teto."""
    som = amaciar(cortar_grave(som, grave)); fim = np.nonzero(np.abs(som) > 10 ** (-52 / 20) * np.abs(som).max())[0][-1]
    som = pontas(som[:min(len(som), fim + int(sai * TAXA))], entra=0.004, sai=sai)
    for _ in range(3):
        som = som * 10 ** ((forca - ouvida(som)) / 20); som = np.tanh(som / 0.86) * 0.86
    return som


def fazer(id_, som):
    """O som pronto desta espécie."""
    from receitas import RECEITAS
    r = RECEITAS[id_]; numero = list(RECEITAS).index(id_)
    return acabar(r[som](1000 * (numero + 1) + SONS.index(som)), FORCA[som] + r.get("ajuste", {}).get(som, 0), r.get("grave", 90))


LEGENDA = {"dor": "voz.dor", "queda": "voz.queda"}


def declarar(ids):
    """As vozes em sounds.json, logo depois dos sons do concurso de canto."""
    arq = DESTINO.parents[1] / "sounds.json"; antes = {k: v for k, v in json.loads(arq.read_text()).items() if not (k.startswith("voz.") and k.split(".")[1] in ids)}
    novas = {f"voz.{i}.{som}": {"subtitle": "subtitles.galetocraft." + LEGENDA.get(som, "voz.canto"), "sounds": [f"galetocraft:voz/{i}/{n}" for n in SONS if n.split("_")[0] == som]}
             for i in ids for som in ("chamado", "canto", "dor", "queda", "alegria")}
    tudo = {}
    for k, v in antes.items():
        tudo[k] = v
        if k == "voz.desafina.fina": tudo.update(novas)
    arq.write_text(json.dumps(tudo, ensure_ascii=False, indent=2) + "\n")


def main(args):
    from receitas import RECEITAS
    saida, ver = DESTINO, None
    while args and args[0].startswith("--"):
        if args[0] == "--ver": ver = Path(args[1])
        else: saida = Path(args[1])
        args = args[2:]
    total = 0
    for id_ in args or RECEITAS:
        linha = []
        for nome in SONS:
            som = fazer(id_, nome); peso = gravar(som, saida / id_ / f"{nome}.ogg"); total += peso
            linha.append(f"{nome} {len(som) / TAXA:.2f}s {peso / 1024:.0f}K {np.abs(som).max():.2f}")
            if ver: ver.mkdir(parents=True, exist_ok=True); espectro(som, ver / f"{id_}_{nome}.png")
        print(f"{id_}: " + " · ".join(linha))
    if saida == DESTINO: declarar(list(RECEITAS))
    print(f"total: {total / 1024:.0f} KB")


if __name__ == "__main__":
    main(sys.argv[1:])

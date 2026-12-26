"""Os sons do concurso de canto: a nota comprida, a nota que quebra no meio e as palmas do largo.

    python3 ferramentas/sons/concurso.py [--ver PASTA]     grava em assets/galetocraft/sounds/concurso; com --ver, desenha o espectro de cada um

A nota e a desafinada existem em quatro alturas, sempre com a mesma duração: o jogo toca a mais perto da que quer e acerta o resto pelo tom
(entidade/Vozes). A voz de cada espécie tem a sua altura, e ela sobe um degrau a cada fôlego.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ave import TAXA, curva, espectro, gravar, igualar, pontas, tempo, voz

DESTINO = Path(__file__).resolve().parents[2] / "galetocraft/src/main/resources/assets/galetocraft/sounds/concurso"

# a altura de cada uma, em relação à média (as mesmas de entidade/Vozes)
ALTURAS = {"grave": 0.64, "media": 1.0, "aguda": 1.5, "fina": 2.25}


def nota(k=1.0):
    """Um "ó" comprido e firme, que sobe até o lugar, abre e treme no fim."""
    t = tempo(1.2)
    treme = 1 + curva({0: 0, 0.35: 0.002, 0.7: 0.012, 1.2: 0.016}, t) * np.sin(2 * np.pi * 5.6 * t)
    altura = curva({0: 395, 0.07: 505, 0.13: 524, 0.95: 523, 1.2: 505}, t) * treme * k
    abre = curva({0: 700, 0.16: 1050, 0.9: 1000, 1.2: 760}, t) * k ** 0.6
    garganta = [(abre, 330, 1.0), (abre * 1.95, 420, 0.55), (3000 * k ** 0.4, 520, 0.16)]
    forca = curva({0: 0, 0.05: 0.85, 0.16: 1, 0.85: 0.92, 1.08: 0.5, 1.2: 0}, t) * (1 + 0.06 * np.sin(2 * np.pi * 5.6 * t + 0.8))
    return pontas(voz(t, altura, garganta, forca, brilho=0.55, sopro=0.05, rouco=0.003), sai=0.08)


def desafina(k=1.0):
    """Começa igual à nota, racha para cima, despenca, e acaba em duas tossidas."""
    t = tempo(1.25)
    altura = curva({0: 395, 0.07: 520, 0.2: 524, 0.26: 860, 0.33: 640, 0.40: 930, 0.52: 300, 0.66: 215, 0.72: 330, 0.82: 240, 0.92: 300, 1.05: 205, 1.25: 190}, t) * k
    abre = curva({0: 700, 0.16: 1050, 0.3: 1500, 0.5: 900, 0.68: 620, 0.75: 900, 0.95: 820, 1.25: 600}, t) * k ** 0.6
    garganta = [(abre, 360, 1.0), (abre * 2.1, 520, 0.6), (3100 * k ** 0.4, 600, 0.22)]
    forca = curva({0: 0, 0.05: 0.85, 0.2: 1, 0.27: 0.7, 0.36: 1, 0.5: 0.8, 0.64: 0.05, 0.69: 0.0, 0.73: 0.9, 0.82: 0.25, 0.88: 0.0, 0.92: 0.75, 1.02: 0.2, 1.12: 0, 1.25: 0}, t)
    raspa = curva({0: 0, 0.2: 0, 0.3: 1, 1.25: 1}, t) * 0.35 * np.sign(np.sin(2 * np.pi * 62 * t))
    return pontas(voz(t, altura, garganta, forca * (1 + raspa), brilho=0.45, sopro=0.16, rouco=0.02, semente=4), sai=0.05)


def palmas(k=1.0):
    """Umas doze pessoas batendo palma, cada uma no seu passo, sem ritmo combinado."""
    t = tempo(2.0); som = np.zeros_like(t); sorte = np.random.default_rng(12)
    for pessoa in range(12):
        passo, cor, quando = sorte.uniform(0.19, 0.27), sorte.uniform(850, 1900), sorte.uniform(0, 0.22)
        longe = sorte.uniform(0.45, 1)
        while quando < 1.8:
            n = int(0.045 * TAXA); i = int(quando * TAXA); u = np.arange(n) / TAXA
            chia = np.fft.rfft(sorte.standard_normal(n)); f = np.fft.rfftfreq(n, 1 / TAXA)
            bate = np.fft.irfft(chia * (np.exp(-0.5 * ((f - cor) / 420) ** 2) + 0.25 * np.exp(-0.5 * ((f - 2.4 * cor) / 700) ** 2)), n) * np.exp(-u / 0.0085)
            fim = min(len(som), i + n); som[i:fim] += (bate * longe * sorte.uniform(0.7, 1))[:fim - i]
            quando += passo * sorte.uniform(0.92, 1.08)
    return pontas(som * curva({0: 0.7, 0.3: 1, 1.1: 0.9, 2.0: 0}, t), sai=0.2)


SONS = {f"{nome}_{onde}": (faz, 0.17, k) for nome, faz in (("nota", nota), ("desafina", desafina)) for onde, k in ALTURAS.items()} | {"palmas": (palmas, 0.10, 1.0)}

if __name__ == "__main__":
    ver = Path(sys.argv[2]) if len(sys.argv) > 2 and sys.argv[1] == "--ver" else None
    for nome, (faz, volume, k) in SONS.items():
        som = igualar(faz(k), volume)
        print(f"{nome}: {gravar(som, DESTINO / (nome + '.ogg')) / 1024:.1f} KB, {len(som) / TAXA:.2f} s, pico {abs(som).max():.2f}, força {np.sqrt(np.mean(som ** 2)):.3f}")
        if ver:
            ver.mkdir(parents=True, exist_ok=True); espectro(som, ver / f"{nome}.png")

"""Voz de ave feita de conta: harmônicos que passam por uma garganta (formantes), sopro, tremor e uma curva de altura desenhada à mão.

Nenhum som gravado de ninguém. Quem usa: concurso.py (a nota comprida, a desafinada e as palmas do concurso de canto).
"""
import subprocess
from pathlib import Path

import numpy as np

TAXA = 44100


def tempo(segundos):
    return np.arange(int(segundos * TAXA)) / TAXA


def curva(pontos, t):
    """Uma linha macia que passa por estes pontos {instante: valor}."""
    xs = np.array(sorted(pontos)); ys = np.array([pontos[x] for x in xs], float)
    i = np.clip(np.searchsorted(xs, t, "right") - 1, 0, len(xs) - 2)
    u = np.clip((t - xs[i]) / (xs[i + 1] - xs[i]), 0, 1); u = u * u * (3 - 2 * u)
    return ys[i] + (ys[i + 1] - ys[i]) * u


def voz(t, altura, garganta, forca, brilho=1.0, sopro=0.05, rouco=0.0, semente=1):
    """altura: Hz por instante; garganta: lista de (centro, largura, peso), cada um número ou curva; forca: 0 a 1 por instante.

    brilho: quanto os harmônicos altos caem devagar (1 = voz cheia, 2 = flauta); rouco: quanto a altura treme à toa, de um ciclo a outro."""
    sorte = np.random.default_rng(semente)
    if rouco:
        solto = np.interp(t, np.linspace(0, t[-1], max(4, int(t[-1] * 90))), sorte.standard_normal(max(4, int(t[-1] * 90))))
        altura = altura * (1 + rouco * solto)
    fase = 2 * np.pi * np.cumsum(altura) / TAXA
    som = np.zeros_like(t)
    for n in range(1, 40):
        f = altura * n
        if f.min() > 11000: break
        peso = n ** -brilho * sum(p * np.exp(-0.5 * ((f - c) / l) ** 2) for c, l, p in garganta)
        som += np.where(f < 14000, peso, 0) * np.sin(n * fase + 0.7 * n * n)
    if sopro:
        chia = sorte.standard_normal(len(t)); espectro = np.fft.rfft(chia); fs = np.fft.rfftfreq(len(t), 1 / TAXA)
        molde = sum(np.mean(p) * np.exp(-0.5 * ((fs - np.mean(c)) / (2.2 * np.mean(l))) ** 2) for c, l, p in garganta)
        som += sopro * np.fft.irfft(espectro * molde, len(t)) * 1.6
    return som * forca


def pontas(som, entra=0.006, sai=0.03):
    """Sem estalo no começo nem no fim."""
    a, b = int(entra * TAXA), int(sai * TAXA); som = som.copy()
    som[:a] *= np.sin(np.linspace(0, np.pi / 2, a)) ** 2; som[-b:] *= np.cos(np.linspace(0, np.pi / 2, b)) ** 2
    return som


def igualar(som, volume=0.16, teto=0.84):
    """Todo som com a mesma força (média dos trechos mais fortes), sem passar do teto."""
    quadro = int(0.05 * TAXA); partes = [np.sqrt(np.mean(som[i:i + quadro] ** 2)) for i in range(0, max(1, len(som) - quadro), quadro // 2)]
    forte = np.mean(sorted(partes)[-max(1, len(partes) // 3):])
    som = som * volume / max(forte, 1e-9)
    return np.tanh(som / teto) * teto


def gravar(som, destino, qualidade=3):
    destino = Path(destino); destino.parent.mkdir(parents=True, exist_ok=True)
    pcm = (np.clip(som, -1, 1) * 32767).astype("<i2").tobytes()
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "s16le", "-ar", str(TAXA), "-ac", "1", "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    "-c:a", "libvorbis", "-q:a", str(qualidade), str(destino)], input=pcm, check=True)
    return destino.stat().st_size


def espectro(som, saida, ate=6000, largura=520, altura=200):
    """O desenho do som, para conferir sem ouvir: tempo na horizontal, altura do som na vertical."""
    from PIL import Image
    n = 2048; passo = max(1, (len(som) - n) // largura); janela = np.hanning(n); linhas = int(ate * n / TAXA)
    m = np.array([np.abs(np.fft.rfft(som[i:i + n] * janela))[:linhas] for i in range(0, max(1, len(som) - n), passo)][:largura]).T
    m = np.clip((20 * np.log10(m + 1e-6) + 10) / 60, 0, 1)[::-1]
    Image.fromarray((m * 255).astype("uint8")).resize((largura, altura)).save(saida)

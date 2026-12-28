"""O pio de dentro do ovo, feito de conta: um assobio curtinho que cai, abafado pela casca. Nenhum som gravado de ninguém.

    python3 ferramentas/sons/pio.py [--saida PASTA] [--ver PASTA]

Três jeitos de piar, cada um com três pios um pouco diferentes: "casca" (abafado e redondo), "assobio" (claro e fininho) e "bicada" (pio com
as batidinhas de quem quer sair). O dono do mod ouviu os três e escolheu "casca" (28/12/2026): é o que está no jogo.
"""
import sys
from pathlib import Path

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))
from ave import TAXA, curva, espectro, gravar, pontas, tempo
from materia import batida, chiado, cortar_grave, eco, somar
from voz import ouvida

DESTINO = Path(__file__).resolve().parents[2] / "galetocraft/src/main/resources/assets/galetocraft/sounds/ninho"
FORCA = -25


def pio(sorte, de, ate, dura, harmonicos=(1, 0.22, 0.05), treme=0.0, sopro=0.03):
    """Um pio: sobe num instante e desce até o fim, como faz um pintinho."""
    t = tempo(dura); u = t / dura
    altura = curva({0: de * 0.86, 0.12: de, 0.55: de + (ate - de) * 0.42, 1: ate}, u) * (1 + 0.004 * np.interp(t, np.linspace(0, dura, 14), sorte.standard_normal(14)))
    if treme: altura = altura * (1 + treme * np.sin(2 * np.pi * 38 * t))
    fase = 2 * np.pi * np.cumsum(altura) / TAXA
    som = sum(p * np.sin((n + 1) * fase + n) for n, p in enumerate(harmonicos))
    som = som + sopro * chiado(len(t), [((de + ate) / 2, 0.25, 1)], sorte)
    return pontas(som * np.sin(np.pi * np.clip(u, 0, 1) ** 0.7) ** 0.8, entra=0.006, sai=min(0.03, dura * 0.4))


def abafar(som, de):
    """A casca em volta: some o que é agudo demais e soa um oco pequeno."""
    f = np.fft.rfftfreq(len(som), 1 / TAXA); molde = 1 / (1 + (f / de) ** 4) + 0.25 * np.exp(-0.5 * ((f - 900) / 260) ** 2)
    return np.fft.irfft(np.fft.rfft(som) * molde, len(som))


def pronto(som, forca=FORCA):
    som = pontas(cortar_grave(som, 180), entra=0.003, sai=0.03)
    for _ in range(3):
        som = som * 10 ** ((forca - ouvida(som)) / 20); som = np.tanh(som / 0.86) * 0.86
    return som


def lugar(segundos):
    return np.zeros(int(segundos * TAXA))


def casca(sorte, qual):
    som = lugar(0.62); de = (2950, 3150, 2800)[qual]
    somar(som, pio(sorte, de, de * 0.66, 0.15), 0.01)
    if qual: somar(som, 0.7 * pio(sorte, de * 0.94, de * 0.7, 0.10), 0.21 if qual == 1 else 0.26)
    return abafar(eco(som, 0.021, 0.3, 2), 2900)


def assobio(sorte, qual):
    som = lugar(0.6); de = (3900, 4150, 3700)[qual]
    somar(som, pio(sorte, de, de * 0.72, 0.13, harmonicos=(1, 0.10), sopro=0.015), 0.01)
    if qual: somar(som, 0.8 * pio(sorte, de * 1.04, de * 0.78, 0.11, harmonicos=(1, 0.10), sopro=0.015), 0.19)
    return abafar(som, 4600)


def bicada(sorte, qual):
    som = lugar(0.95); de = (3100, 3300, 2950)[qual]
    for i in range((2, 3, 2)[qual]):
        somar(som, 0.8 * batida(((1750, 1), (2900, 0.5), (820, 0.6)), 0.012, sorte, estalo=0.4), 0.01 + i * 0.11 + 0.012 * sorte.standard_normal())
    somar(som, pio(sorte, de, de * 0.64, 0.17, treme=0.012), 0.42)
    return abafar(som, 3300)


JEITOS = {"casca": casca, "assobio": assobio, "bicada": bicada}


def main(args):
    saida, ver = DESTINO, None
    while args and args[0].startswith("--"):
        if args[0] == "--ver": ver = Path(args[1])
        else: saida = Path(args[1])
        args = args[2:]
    for j, (nome, faz) in enumerate(JEITOS.items()):
        if args and nome not in args: continue
        for q in range(3):
            som = pronto(faz(np.random.default_rng(700 + 10 * j + q), q)); peso = gravar(som, saida / f"pio_{nome}_{q + 1}.ogg")
            print(f"pio_{nome}_{q + 1}: {len(som) / TAXA:.2f} s, {peso / 1024:.0f} KB, pico {np.abs(som).max():.2f}, força {ouvida(som):.1f} dB")
            if ver: ver.mkdir(parents=True, exist_ok=True); espectro(np.concatenate([som, np.zeros(TAXA // 2)]), ver / f"pio_{nome}_{q + 1}.png")


if __name__ == "__main__":
    main(sys.argv[1:])

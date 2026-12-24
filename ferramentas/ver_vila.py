"""Olha uma peça das vilas sem abrir o Minecraft: maquete, rua e corte por dentro.

Uso: python3 ferramentas/ver_vila.py <estilo> <planta> [cor] [saida.png] [dia|tarde|noite]
"""
import importlib
import sys

from vilas import desenho as D
from vilas.kit import CHAO


def olhar(p, saida, hora="dia", larg=560, alto=420, colunas=3):
    p.fechar()
    b = {k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}
    cena = D.Cena(b, chao=CHAO, folga=4)
    X, Y, Z = p.tam
    meio = (X / 2, CHAO + 3, Z / 2)
    k = min(larg / (X + Z) / .78, alto / ((X + Z) * .4 + Y * .8))
    fotos = [cena.pintar(D.aerea(meio, g, 30, k, larg, alto), larg, alto, hora) for g in (35, -35, 215, 145)]
    fotos.append(cena.pintar(D.olho((X * .75, CHAO + 2.7, -8), (X / 2, CHAO + 3.4, Z / 3), larg, alto), larg, alto, hora))
    dentro = D.Cena({q: v for q, v in b.items() if q[1] <= CHAO + 4}, chao=CHAO, folga=2)
    fotos.append(dentro.pintar(D.aerea((X / 2, CHAO + 1, Z / 2), 20, 58, k * 1.1, larg, alto), larg, alto, "dia"))
    D.folha(fotos, colunas).save(saida)


if __name__ == "__main__":
    estilo = importlib.import_module("vilas.estilos." + sys.argv[1])
    cor = estilo.E.cores[int(sys.argv[3]) if len(sys.argv) > 3 else 0]
    olhar(getattr(estilo, sys.argv[2])(cor), sys.argv[4] if len(sys.argv) > 4 else "vila.png", sys.argv[5] if len(sys.argv) > 5 else "dia")

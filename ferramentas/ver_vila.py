"""Olha as vilas sem abrir o Minecraft: uma peça sozinha (maquete, rua e corte por dentro) ou a vila inteira montada.

Uso: python3 ferramentas/ver_vila.py <estilo> <planta> [cor] [saida.png] [dia|tarde|noite]
     python3 ferramentas/ver_vila.py <estilo> sitio|vila|cidade [semente] [saida.png] [dia|tarde|noite] [plano|ladeira|morro|rio]
"""
import importlib
import math
import sys

from vilas import desenho as D, montagem
from vilas.kit import CHAO


def acesa(blocos, hora):
    """De tarde e de noite as luzes marcadas acendem, como no jogo."""
    if hora == "dia":
        return blocos
    return {k: (v[0], dict(v[1], lit="true")) if "copper_bulb" in v[0] else v[:2] for k, v in blocos.items()}


def olhar(p, saida, hora="dia", solo="grass_block", larg=560, alto=420, colunas=3):
    p.fechar()
    b = acesa({k: v[:2] for k, v in p.b.items() if v[0] != "minecraft:air"}, hora)
    cena = D.Cena(b, chao=CHAO, folga=4, solo=solo)
    X, Y, Z = p.tam
    meio = (X / 2, CHAO + 3, Z / 2)
    k = min(larg / (X + Z) / .78, alto / ((X + Z) * .4 + Y * .8))
    fotos = [cena.pintar(D.aerea(meio, g, 30, k, larg, alto), larg, alto, hora) for g in (35, -35, 215, 145)]
    fotos.append(cena.pintar(D.olho((X * .75, CHAO + 2.7, -8), (X / 2, CHAO + 3.4, Z / 3), larg, alto), larg, alto, hora))
    dentro = D.Cena({q: v for q, v in b.items() if q[1] <= CHAO + 4}, chao=CHAO, folga=2, solo=solo)
    fotos.append(dentro.pintar(D.aerea((X / 2, CHAO + 1, Z / 2), 20, 58, k * 1.1, larg, alto), larg, alto, "dia"))
    # de dentro: de quem acabou de passar por cada porta e de quem está no fundo da sala
    for tipo, x, y, z, _ in p.marcas:
        if tipo == "capacho":
            for de, para in (((x + .5, y + 1.6, z + 2.2), (x - 1.5, y + .9, z + 7)), ((x + .5, y + 1.6, z + 2.2), (x + 5, y + .9, z + 5)), ((x + .5, y + 1.6, z + 5.4), (x - 3, y + .9, z + 1))):
                fotos.append(cena.pintar(D.olho(de, para, larg, alto), larg, alto, "dia"))
    D.folha(fotos, colunas).save(saida)


def _beira_do_rio(x, z):
    """O chão de um morro com um rio que passa de lado a lado."""
    return round(4 - 14 * math.exp(-((z + 34 + 6 * math.sin(x / 15)) / 7) ** 2) + x * .05)


# o primeiro bloco livre do terreno e, onde há água, o do fundo dela
TERRENO = dict(plano=(lambda x, z: 0, None), ladeira=(lambda x, z: round(x * .16 + 3 * math.sin(z / 17)), None), morro=(lambda x, z: round(x * .3 + 6 * math.sin(z / 11) + 4 * math.cos(x / 9)), None),
               rio=(lambda x, z: max(0, _beira_do_rio(x, z)), _beira_do_rio))


def olhar_vila(obra, tamanho, semente, saida, hora="dia", terreno="plano", larg=1200, alto=800):
    altura, fundo = TERRENO[terreno]
    postas, _ = montagem.montar(obra, tamanho, semente, altura, giro=0, mar=0 if fundo else montagem.estrada.SEM_MAR)
    cena = D.Cena(acesa({k: v for k, v in montagem.blocos(postas, altura, "minecraft:" + obra.e.chao, fundo=fundo).items() if v[0] != "minecraft:air"}, hora), folga=1)
    c = postas[0].caixa
    mx, mz, y = (c[0] + c[3]) / 2, (c[2] + c[5]) / 2, c[1] + 1
    lado = max(max(p.caixa[3] for p in postas) - min(p.caixa[0] for p in postas), max(p.caixa[5] for p in postas) - min(p.caixa[2] for p in postas))
    fotos = [cena.pintar(D.aerea((mx, y + 4, mz), g, 35, larg / lado * .78, larg, alto), larg, alto, hora) for g in (40, 220)]
    for de, para in (((c[0] + 6, y + 1.7, c[2] - 12), (mx, y + 3, mz)), ((mx, y + 1.7, c[5] - 8), (mx + 4, y + 4, c[2])), ((c[0] + 6, y + 1.7, c[5] - 2), (c[3], y + 5, mz)), ((mx, y + 22, c[5] + 26), (mx, y, mz))):
        fotos.append(cena.pintar(D.olho(de, para, larg, alto), larg, alto, hora))
    D.folha(fotos, 2).save(saida)


if __name__ == "__main__":
    estilo, planta, n, saida, hora, terreno = (sys.argv[1:] + ["", "", "0", "vila.png", "dia", "plano"][len(sys.argv) - 1:])[:6]
    if planta in ("sitio", "vila", "cidade"):
        from gerar_vilas import obra
        olhar_vila(obra(estilo), planta, int(n), saida, hora, terreno)
    else:
        m = importlib.import_module("vilas.estilos." + estilo)
        olhar(getattr(m, planta)(m.E.cores[int(n)]), saida, hora, m.E.chao)

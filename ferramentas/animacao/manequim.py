"""Manequim de teste: um galo de blocos simples com o rig COMPLETO do contrato (docs/animacao/CONTRATO_RIG.md).

Não é modelo de espécie nenhuma. Serve para:
- conferir as animações que dependem de ossos que só o contrato novo tem (piscar, bico abrindo, asa dobrando,
  joelho e pé no passo) antes de chegarem os modelos do GPT Astra;
- ser o exemplo concreto do contrato: nomes, hierarquia, pivôs e lados, num .geo.json pequeno de ler.

Gera manequim/manequim.geo.json e manequim/manequim.png (paleta 16x16; cada face usa 1 texel da cor do osso).

Coordenadas no ARQUIVO (.geo.json): x > 0 = lado ESQUERDO real do galo, frente = -z, y para cima, 16 = 1 bloco.
"""
import json
from pathlib import Path
from PIL import Image

AQUI = Path(__file__).resolve().parent
SAIDA = AQUI / "manequim"

CORES = {   # índice na paleta -> cor
    "corpo": (176, 84, 44), "pescoco": (214, 120, 52), "cabeca": (196, 52, 40), "crista": (230, 30, 40),
    "barbela": (210, 30, 50), "bico": (236, 190, 60), "olho": (20, 20, 24), "palpebra": (170, 40, 34),
    "asa": (120, 56, 30), "asa2": (98, 44, 26), "asa3": (60, 36, 30), "cauda": (30, 70, 60), "pena": (22, 50, 46),
    "perna": (230, 180, 50), "tarso": (220, 165, 40), "pe": (200, 150, 36),
}
PALETA = list(CORES)

def cubo(origem, tamanho, cor):
    i = PALETA.index(cor); u, v = i % 16, i // 16
    faces = {f: {"uv": [u, v], "uv_size": [1, 1]} for f in ("north", "south", "east", "west", "up", "down")}
    return {"origin": list(origem), "size": list(tamanho), "uv": faces}

def osso(nome, pai, pivo, cubos=()):
    b = {"name": nome, "pivot": list(pivo)}
    if pai: b["parent"] = pai
    if cubos: b["cubes"] = list(cubos)
    return b

def espelho(x0, largura):
    """Origem x do cubo espelhado (lado direito, x < 0) de um cubo do lado esquerdo que começa em x0."""
    return -(x0 + largura)

def montar():
    B = [
        osso("raiz", None, (0, 0, 0)),
        osso("corpo", "raiz", (0, 10, 0), [cubo((-4, 9, -5), (8, 8, 11), "corpo")]),
        osso("pescoco", "corpo", (0, 15, -4), [cubo((-2, 15, -6), (4, 6, 4), "pescoco")]),
        osso("cabeca", "pescoco", (0, 20, -4), [cubo((-2.5, 20, -8), (5, 5, 6), "cabeca")]),
        osso("crista", "cabeca", (0, 25, -5), [cubo((-0.5, 25, -7.5), (1, 3, 5), "crista")]),
        osso("barbela", "cabeca", (0, 20.5, -7.5), [cubo((-0.5, 18.5, -8.5), (1, 2, 1.5), "barbela")]),
        # bico em duas partes, as duas com o pivô na DOBRA do bico (base): o inferior gira em X para abrir
        osso("bico_sup", "cabeca", (0, 22, -8), [cubo((-1, 22, -10.5), (2, 1, 2.5), "bico")]),
        osso("bico_inf", "cabeca", (0, 22, -8), [cubo((-1, 21.2, -10), (2, 0.8, 2), "bico")]),
        osso("cauda", "corpo", (0, 15, 6), [cubo((-0.5, 15, 5), (1, 7, 4), "cauda")]),
        # cadeia: cada pena é filha da anterior, pivô na junta (onde a anterior termina)
        osso("cauda_1", "cauda", (0, 21, 8), [cubo((-0.5, 21, 7), (1, 4, 3), "pena")]),
        osso("cauda_2", "cauda_1", (0, 25, 9), [cubo((-0.5, 25, 8.5), (1, 3, 3), "pena")]),
        osso("cauda_3", "cauda_2", (0, 27.5, 10.5), [cubo((-0.5, 26, 11), (1, 2, 3), "pena")]),
        # pontos de efeito: ossos vazios com o pivô no lugar exato, filhos da peça que os carrega (acompanham a animação)
        osso("ponto_boca", "cabeca", (0, 22, -8.5)),           # dentro do bico, na dobra: sopro, raio, canto
        osso("ponto_bico", "bico_sup", (0, 22.2, -10.5)),      # ponta do bico: impacto da bicada
        osso("ponto_alvo", "corpo", (0, 13, -5.5)),            # à frente do peito, meia altura: onde o inimigo acerta
        osso("ponto_centro", "corpo", (0, 13, 0.5)),           # centro do corpo: estados, aura
        osso("ponto_topo", "cabeca", (0, 28.5, -5)),           # acima da crista: sono, confusão
        osso("ponto_crista", "crista", (0, 28, -5)),           # topo da crista
        osso("ponto_cauda", "cauda_3", (0, 27, 14)),           # ponta da cauda
    ]
    for lado, s in (("e", 1), ("d", -1)):
        X = lambda x0, w: x0 if s > 0 else espelho(x0, w)     # origem x de um cubo
        P = lambda x: x * s                                     # pivô x
        B += [
            # olho na lateral da cabeça (x = 2,5 é a face da cabeça); a pálpebra fica 0,09 ATRÁS da face do olho,
            # escondida dentro dele; piscar = andar 0,1 para fora (fica 0,01 na frente e cobre o olho)
            osso(f"olho_{lado}", "cabeca", (P(2.5), 23, -6), [cubo((X(2.5, 0.1), 22.5, -7), (0.1, 1, 1), "olho")]),
            osso(f"palpebra_{lado}", "cabeca", (P(2.5), 23, -6), [cubo((X(2.41, 0.1), 22.4, -7.1), (0.1, 1.2, 1.2), "palpebra")]),
            # asa em 3 segmentos (ombro -> antebraço -> pontas), dobrada ao lado do corpo, apontando para trás
            osso(f"asa_{lado}", "corpo", (P(4), 15, -3), [cubo((X(4, 1), 11, -4), (1, 5, 5), "asa")]),
            osso(f"asa_{lado}2", f"asa_{lado}", (P(4.5), 13, 1), [cubo((X(4, 1), 10.5, 1), (1, 4, 4), "asa2")]),
            osso(f"asa_{lado}3", f"asa_{lado}2", (P(4.5), 12, 5), [cubo((X(4, 1), 9.5, 5), (1, 3, 4), "asa3")]),
            # perna: coxa (pivô no quadril, filha da raiz, NÃO do corpo) -> tarso (pivô no 'joelho') -> pé (tornozelo)
            osso(f"perna_{lado}", "raiz", (P(2), 10, 0), [cubo((X(1.5, 1), 4, -0.5), (1, 6, 1), "perna")]),
            osso(f"tarso_{lado}", f"perna_{lado}", (P(2), 4, 0), [cubo((X(1.6, 0.8), 1, -0.4), (0.8, 3, 0.8), "tarso")]),
            osso(f"pe_{lado}", f"tarso_{lado}", (P(2), 1, 0), [cubo((X(0.5, 3), 0, -3), (3, 1, 4), "pe")]),
            osso(f"ponto_asa_{lado}", f"asa_{lado}3", (P(4.5), 10.5, 9)),   # ponta da asa
            osso(f"ponto_pe_{lado}", f"pe_{lado}", (P(2), 0, -1)),          # embaixo da sola, no centro
        ]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.manequim", "texture_width": 16, "texture_height": 16,
                        "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1, 0]},
        "bones": B}]}

def main():
    SAIDA.mkdir(exist_ok=True)
    (SAIDA / "manequim.geo.json").write_text(json.dumps(montar(), indent=1, ensure_ascii=False), encoding="utf-8")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for i, nome in enumerate(PALETA):
        img.putpixel((i % 16, i // 16), CORES[nome] + (255,))
    img.save(SAIDA / "manequim.png")
    print("ok ->", SAIDA)

if __name__ == "__main__":
    main()

"""Ícones de 12×12 do botão de levar um galeto: no braço, de montaria e de volta para o Bando.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/colo/{braco,montar,voltar}.png
Uso: python3 ferramentas/gerar_sprites_colo.py
"""
from pathlib import Path

from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/colo"
CORES = {
    "k": (34, 18, 8), "r": (206, 52, 38), "R": (150, 30, 26), "w": (250, 240, 214), "W": (222, 200, 158), "o": (244, 176, 44), "O": (206, 128, 26),
    "g": (98, 148, 60), "G": (62, 104, 40), "p": (226, 172, 124), "P": (188, 130, 86), "m": (160, 92, 44), "M": (112, 60, 28), "l": (204, 134, 72),
}
DESENHOS = {
    # a cabeça dele sai de cima do braço dobrado que o segura
    "braco": ["....kkk.....", "...krrrk....", "...krRrrk...", "..kwwwwwk...", "..kwwkwwok..", ".kwwwwwwoOk.", ".kwwwwwwrk..", "kggwwwwwWkk.",
              "kgggwwwggppk", "kGggggggGpPk", ".kGGGGGGGkk.", "..kkkkkkk..."],
    # a sela de couro com a cilha e o estribo
    "montar": [".........kkk", "kkk.....kllk", "kllkkkkkklMk", "klmlllllllmk", ".kmmmmmmmmMk", "..kkmmmmMkk.", "...kmmmmMk..", "...kmmmMMk..",
               "....kkOkk...", "....kOkOk...", "...kOkkkOk..", "...kooooOk.."],
    # a seta que volta para o poleiro do Bando
    "voltar": ["....kk......", "...kok......", "..kook......", ".koookkkk...", "kooooooook..", ".kOooOOOook.", "..kOok.kOok.", "...kOk..kok.", "....kk..kok.",
               "kkkkkkkkkkkk", "kllmmllmmllk", "kkkkkkkkkkkk"],
}


def main():
    SAIDA.mkdir(parents=True, exist_ok=True)
    for nome, linhas in DESENHOS.items():
        assert len(linhas) == 12 and all(len(l) == 12 for l in linhas), nome
        im = Image.new("RGBA", (12, 12), (0, 0, 0, 0))
        for y, linha in enumerate(linhas):
            for x, letra in enumerate(linha):
                if letra != ".":
                    im.putpixel((x, y), CORES[letra] + (255,))
        im.save(SAIDA / f"{nome}.png")


if __name__ == "__main__":
    main()

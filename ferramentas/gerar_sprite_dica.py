"""Dica do mouse com cara de terreiro (07/12, pedido do dono: visual mais original e bonito em tudo).

A dica padrão do Minecraft é roxa; a nossa é uma plaquinha de madeira escura com filete dourado e pregos nos cantos.
As letras das dicas já são claras (creme, dourado, cores dos elementos), então nada precisa mudar de cor.

Saída: galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/tooltip/
  terreiro_background.png  fundo (mesmo molde da dica do jogo: 100×100, caixa de 8 a 91, cantos cortados)
  terreiro_frame.png       moldura (filete dourado na beira, filete escuro por dentro, pregos)
Uso nas telas: GuiGraphics.setTooltipForNextFrame(..., Terreiro.DICA)
Uso: python -I -X utf8 ferramentas/gerar_sprite_dica.py
"""
import json
from pathlib import Path
from PIL import Image

SAIDA = Path(__file__).resolve().parent.parent / "galetocraft/src/main/resources/assets/galetocraft/textures/gui/sprites/tooltip"
SAIDA.mkdir(parents=True, exist_ok=True)
L = 100
MADEIRA = (43, 27, 19)
VEIO = (52, 34, 23)
OURO = (255, 194, 61)
OURO_ESCURO = (154, 106, 20)
FILETE = (106, 74, 42)


def salvar(nome, im, borda, esticar):
    im.save(SAIDA / f"{nome}.png")
    escala = {"type": "nine_slice", "width": L, "height": L, "border": borda}
    if esticar:
        escala["stretch_inner"] = True
    (SAIDA / f"{nome}.png.mcmeta").write_text(json.dumps({"gui": {"scaling": escala}}, indent=2) + "\n", encoding="utf-8")


def fundo():
    im = Image.new("RGBA", (L, L))
    for y in range(8, 92):
        for x in range(8, 92):
            canto = (x in (8, 91)) and (y in (8, 91))
            if canto:
                continue
            # veio da madeira: listras horizontais leves a cada 5 px
            cor = VEIO if (y % 5 == 2 and (x + y) % 7 != 0) else MADEIRA
            im.putpixel((x, y), cor + (242,))
    return im


def moldura():
    im = Image.new("RGBA", (L, L))
    for i in range(10, 90):
        for (x, y) in ((i, 9), (i, 90), (9, i), (90, i)):
            im.putpixel((x, y), OURO + (255,))
        for (x, y) in ((i, 10), (i, 89), (10, i), (89, i)):
            if 11 <= i <= 88:
                im.putpixel((x, y), FILETE + (255,))
    # pregos dourados nos quatro cantos, em cima do filete: as letras começam no ponto 12, e nada do desenho pode encostar nelas
    for (x, y, dentro_x, dentro_y) in ((10, 10, 1, 1), (89, 10, -1, 1), (10, 89, 1, -1), (89, 89, -1, -1)):
        im.putpixel((x, y), OURO + (255,))
        im.putpixel((x + dentro_x, y + dentro_y), OURO_ESCURO + (255,))
    return im


salvar("terreiro_background", fundo(), 9, False)
salvar("terreiro_frame", moldura(), 14, True)
print("ok:", SAIDA)

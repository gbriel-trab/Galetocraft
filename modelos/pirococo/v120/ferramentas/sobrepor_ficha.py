"""Sobrepõe uma foto do modelo ao quadro EM RINHA da ficha, alinhando pelo OLHO e pelo CHÃO (crítico an11: alinhar pela
crista engana — a crista do modelo é mais alta que a da ficha).

uso: python -I sobrepor_ficha.py foto.png olho_x olho_y chao_y saida.png [alfa]
  olho_x, olho_y, chao_y: na foto (px), medidos pela projeção do olho do modelo (LEQUE_OLHO_MUNDO) e do chão abaixo dele
Desenha o contorno da asa erguida da ficha (poli do leque_ficha.js) em azul e as linhas do olho, da ponta do bico e do
topo da asa da ficha.
"""
import sys
from PIL import Image, ImageDraw

FICHA = 'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/referencias/001_pirococo_ficha_galetario_v3.png'
OFS = (560, 500)
OLHO_F, CHAO_F, BICO_F = (209, 87), 425, 112
POLI = [[262, 135], [290, 118], [320, 103], [345, 92], [370, 86], [400, 72], [430, 62], [470, 58], [520, 62], [560, 70],
        [600, 82], [615, 95], [600, 106], [560, 118], [545, 135], [525, 150], [510, 175], [505, 210], [512, 245], [475, 232],
        [458, 275], [442, 312], [422, 292], [402, 330], [378, 342], [352, 322], [332, 348], [302, 382], [284, 335], [268, 300],
        [255, 250], [255, 180]]


def main():
    foto, ox, oy, cy, saida = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]), float(sys.argv[4]), sys.argv[5]
    alfa = float(sys.argv[6]) if len(sys.argv) > 6 else 0.5
    E = 2   # ampliação final
    fic = Image.open(FICHA).convert('RGB').crop((OFS[0], OFS[1], OFS[0] + 720, OFS[1] + 460))
    k = (CHAO_F - OLHO_F[1]) / (cy - oy)
    m = Image.open(foto).convert('RGBA')
    m = m.resize((round(m.width * k), round(m.height * k)), Image.NEAREST)
    dx, dy = round(OLHO_F[0] - ox * k), round(OLHO_F[1] - oy * k)
    base = fic.convert('RGBA')
    camada = Image.new('RGBA', base.size, (0, 0, 0, 0))
    camada.paste(m, (dx, dy))
    px = camada.load()
    for y in range(camada.height):          # fundo branco da foto fica transparente
        for x in range(camada.width):
            r, g, b, a = px[x, y]
            if a and r > 245 and g > 245 and b > 245:
                px[x, y] = (0, 0, 0, 0)
            elif a:
                px[x, y] = (r, g, b, round(255 * alfa))
    out = Image.alpha_composite(base, camada).convert('RGB').resize((base.width * E, base.height * E), Image.NEAREST)
    d = ImageDraw.Draw(out)
    d.line([(x * E, y * E) for x, y in POLI + POLI[:1]], fill=(30, 90, 255), width=2)
    for y, cor, txt in ((OLHO_F[1], (240, 180, 0), 'olho'), (BICO_F, (255, 110, 0), 'ponta do bico'), (58, (0, 150, 0), 'topo da asa (ficha)')):
        d.line([(0, y * E), (out.width, y * E)], fill=cor, width=1)
        d.text((out.width - 150, y * E - 12), txt, fill=cor)
    out.save(saida)
    print('k', round(k, 3), 'desloca', dx, dy)


if __name__ == '__main__':
    main()

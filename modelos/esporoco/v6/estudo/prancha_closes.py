"""Esporocó: prancha de closes par a par (recorte da ficha | render do modelo).
Uso: python prancha_closes.py <saida.png> <rotulo>=<x0,y0,x1,y1>=<id do render>[=<id do render 2>] ...
As caixas são em pixels da ficha (1254 × 1254)."""
import sys
from PIL import Image, ImageDraw, ImageFont

T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
FUNDO = (238, 238, 238)
fic = Image.open(R + 'referencias/003_esporoco_ficha_galetario.png').convert('RGB')
saida = sys.argv[1]
linhas = []
for a in sys.argv[2:]:
    p = a.split('=')
    linhas.append((p[0], tuple(int(v) for v in p[1].split(',')), p[2:]))
S = 400
ncol = 1 + max(len(l[2]) for l in linhas)
f = ImageFont.truetype('arialbd.ttf', 22)
im = Image.new('RGB', (S * ncol + 10 * (ncol + 1), (S + 40) * len(linhas)), FUNDO); d = ImageDraw.Draw(im)


def cola(img, x, y, modo):
    img = img.convert('RGB'); sc = min(S / img.width, S / img.height)
    img = img.resize((max(1, int(img.width * sc)), max(1, int(img.height * sc))), modo)
    im.paste(img, (x + (S - img.width) // 2, y + (S - img.height) // 2))


for k, (rot, box, ids) in enumerate(linhas):
    y = k * (S + 40)
    d.text((10, y + 8), rot + ":   ficha   |   modelo", fill='black', font=f)
    cola(fic.crop(box), 10, y + 38, Image.LANCZOS)
    for c, i in enumerate(ids):
        cola(Image.open(T + i + '.png'), 10 + (c + 1) * (S + 10), y + 38, Image.NEAREST)
im.save(R + 'esporoco/v6/revisao/' + saida); print(saida, im.size)

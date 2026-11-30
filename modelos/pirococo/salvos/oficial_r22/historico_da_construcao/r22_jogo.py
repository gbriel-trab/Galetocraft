"""Prancha do teste no jogo da r20b (mesmo formato da c18_no_jogo)."""
from PIL import Image, ImageDraw, ImageFont

D = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v10/revisao/'
J = D + 'no_jogo_r22/'
dia = Image.open(J + '0003_galeria_pirococo_dia.png').convert('RGB')
noite = Image.open(J + '0004_galeria_pirococo_noite.png').convert('RGB')
todos = Image.open(J + '0007_galeria_todos.png').convert('RGB')
f = ImageFont.truetype('arialbd.ttf', 26); f2 = ImageFont.truetype('arialbd.ttf', 20)

L1 = [("frente", dia.crop((860, 345, 1060, 735))), ("rosto", dia.crop((885, 350, 1035, 520))),
      ("lado", dia.crop((1355, 360, 1585, 690))), ("costas", dia.crop((475, 360, 665, 690)))]
L2 = [("noite: frente", noite.crop((860, 345, 1060, 735))), ("noite: gotas brilhando", noite.crop((475, 360, 665, 690))),
      ("ao lado do Cocórrego", todos.crop((840, 370, 1120, 570)))]
H = 520
def esc(c, h=H):
    s = h / c.height
    return c.resize((round(c.width * s), h), Image.NEAREST)
l1 = [(t, esc(c)) for t, c in L1]
l2 = [(t, esc(c)) for t, c in L2]
W = max(sum(c.width + 16 for _, c in l1), sum(c.width + 16 for _, c in l2)) + 20
im = Image.new('RGB', (W, 60 + 2 * (H + 46) + 10), (238, 238, 238)); d = ImageDraw.Draw(im)
d.text((12, 12), "Pirococó r22 DENTRO DO MINECRAFT (teste de 20/11, 2 blocos de altura)", fill=(120, 20, 20), font=f)
y = 56
for linha in (l1, l2):
    x = 14
    for t, c in linha:
        d.text((x, y), t, fill=(0, 0, 0), font=f2)
        im.paste(c, (x, y + 30)); x += c.width + 16
    y += H + 46
im.save(D + 'r22_no_jogo.png'); print(im.size)

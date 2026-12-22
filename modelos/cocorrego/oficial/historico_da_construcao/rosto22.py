from PIL import Image, ImageDraw, ImageFont
T = r'C:/Users/rafae/.claude/projects/C--Users-rafae-Desktop-GALETOCRAFT/f66f09a7-240b-4237-b64f-7d28c86830bc/tool-results/mcp-blockbench-blob-'
R = r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/'
fic = Image.open(R + 'referencias/002_cocorrego_ficha_galetario.png').convert('RGB')
m = lambda i: Image.open(T + i + '.png')
linhas = [
    ("rosto de frente", fic.crop((632, 186, 712, 262)), m('1795141924652-2s6b87'), m('1795142827699-v20m0t')),
    ("rosto 3/4", fic.crop((830, 920, 1254, 1180)), m('1795141867052-jzeynn'), m('1795142827717-4gruq8')),
]
S = 420; f = ImageFont.truetype('arialbd.ttf', 24)
im = Image.new('RGB', (S * 3 + 40, (S + 44) * 2), (238, 238, 238)); d = ImageDraw.Draw(im)


def cola(img, x, y, modo):
    img = img.convert('RGBA'); sc = min(S / img.width, S / img.height)
    img = img.resize((int(img.width * sc), int(img.height * sc)), modo)
    bg = Image.new('RGBA', img.size, (238, 238, 238, 255)); bg.alpha_composite(img)
    im.paste(bg.convert('RGB'), (x + (S - img.width) // 2, y + (S - img.height) // 2))


for k, (t, a, b, c) in enumerate(linhas):
    y = k * (S + 44)
    d.text((8, y + 8), t + ":   ficha   |   v20 (cara de bobão)   |   v22 (rosto bravo)", fill='black', font=f)
    cola(a, 10, y + 40, Image.LANCZOS); cola(b, 10 + S + 10, y + 40, Image.NEAREST); cola(c, 10 + 2 * (S + 10), y + 40, Image.NEAREST)
im.save(R + 'cocorrego/v6/revisao/v22_rosto.png'); print(im.size)

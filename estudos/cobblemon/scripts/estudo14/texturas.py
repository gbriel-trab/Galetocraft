"""Folha com as texturas (atlas) ampliadas, todas na mesma ampliação por texel."""
import sys
from PIL import Image
from comum import NOSSOS, SAIDA, cob, grade, nosso

lista = sys.argv[1].split(",")
zoom = int(sys.argv[3]) if len(sys.argv) > 3 else 5
cel = []
for n in lista:
    m = nosso(n) if n in NOSSOS else cob(n)
    im = Image.open(m["png"]).convert("RGBA")
    bb = im.getbbox()
    im = im.crop(bb)
    fundo = Image.new("RGBA", im.size, (200, 200, 205, 255))
    fundo.alpha_composite(im)
    im = fundo.convert("RGB").resize((im.width * zoom, im.height * zoom), Image.NEAREST)
    cel.append((im, ("NOSSO " if m["nosso"] else "cobblemon ") + n + " %dx%d" % (bb[2] - bb[0], bb[3] - bb[1])))
grade(cel, int(sys.argv[4]) if len(sys.argv) > 4 else 2, SAIDA + "\\" + sys.argv[2])
print("ok")

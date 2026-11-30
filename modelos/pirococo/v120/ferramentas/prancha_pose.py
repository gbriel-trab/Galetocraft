import sys
from PIL import Image, ImageDraw
labels=sys.argv[1].split('|'); vistas=sys.argv[2].split(','); saida=sys.argv[3]
ficha=Image.open('C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/v120/revisao/critico/v120an1_briga_x_rinha.png').convert('RGB').crop((0,30,700,456))
ficha=ficha.resize((int(ficha.width*400/ficha.height),400))
W=400; im=Image.new('RGB',(ficha.width+W*len(labels),(W+16)*len(vistas)),'white'); d=ImageDraw.Draw(im)
im.paste(ficha,(0,16)); d.text((4,2),'ficha EM RINHA',fill='blue')
for i,l in enumerate(labels):
    for j,v in enumerate(vistas):
        t=Image.open(f'pose_t{i}_{v}.png').convert('RGB').resize((W,W)); im.paste(t,(ficha.width+i*W, j*(W+16)+16)); d.text((ficha.width+i*W+4, j*(W+16)+2), l+' '+v, fill='blue')
im.save(saida); print(im.size)

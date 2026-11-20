"""Esporocó #003: mede os comparáveis do Cobblemon (aves esguias, fêmeas de flor e de capa) para fixar a escala."""
import zipfile, re, json, os, sys
from PIL import Image

J = r'C:/Users/rafae/AppData/Roaming/.minecraft/versions/Cobblemon Official Modpack [Fabric] Cobblemon Official [Fabric] 1.6.1.4/mods/Cobblemon-fabric-1.6.1+1.21.1.jar'
DEST = r'C:/Users/rafae/Desktop/Galetocraft_Acervo/estudo_blockbench/cobblemon_modelos'
ALVO = ['decidueye', 'sirfetchd', 'farfetchd', 'combusken', 'honchkrow', 'braviary', 'lilligant', 'roserade', 'tsareena',
        'unfezant', 'delphox', 'meowscarada', 'serperior', 'florges', 'bellossom', 'gardevoir', 'lurantis', 'pidgeot', 'noctowl',
        'primarina', 'dartrix', 'staraptor', 'talonflame', 'quaquaval', 'vileplume', 'victreebel', 'roselia']
z = zipfile.ZipFile(J)
nomes = z.namelist()


def extrai(a):
    g = [n for n in nomes if re.search(r'models/\d+_' + a + r'/' + a + r'\.geo\.json$', n)]
    t = [n for n in nomes if re.search(r'textures/pokemon/\d+_' + a + r'/' + a + r'\.png$', n)]
    an = [n for n in nomes if re.search(r'animations/\d+_' + a + r'/' + a + r'\.animation\.json$', n)]
    sp = [n for n in nomes if re.search(r'species/[^/]+/' + a + r'\.json$', n)]
    if not g or not t:
        return None
    pasta = os.path.join(DEST, os.path.basename(os.path.dirname(g[0])))
    os.makedirs(pasta, exist_ok=True)
    out = {}
    for k, lst, ext in (('geo', g, '.geo.json'), ('tex', t, '.png'), ('anim', an, '.animation.json'), ('sp', sp, '.species.json')):
        if lst:
            p = os.path.join(pasta, a + ext)
            open(p, 'wb').write(z.read(lst[0]))
            out[k] = p
    return out


def medir(geo_path, tex_path=None):
    d = json.load(open(geo_path, encoding='utf8'))
    g = d['minecraft:geometry'][0]
    cubos = []
    for b in g['bones']:
        for c in b.get('cubes', []):
            cubos.append((b['name'], c))
    n = len(cubos)
    planos = sum(1 for _, c in cubos if min(c['size']) == 0)
    girados = sum(1 for _, c in cubos if c.get('rotation') and any(abs(v) > 0.01 for v in c['rotation']))
    ys = [c['origin'][1] for _, c in cubos] + [c['origin'][1] + c['size'][1] for _, c in cubos]
    xs = [c['origin'][0] for _, c in cubos] + [c['origin'][0] + c['size'][0] for _, c in cubos]
    H = max(ys) - min(ys)
    W = max(xs) - min(xs)
    # maior face (texels) e os 3 maiores cubos sólidos
    faces = []
    for nome, c in cubos:
        s = sorted(c['size'], reverse=True)
        faces.append((s[0] * s[1], nome, c['size']))
    faces.sort(reverse=True)
    solidos = [(nome, c['size']) for nome, c in cubos if min(c['size']) > 0]
    vol = sorted(solidos, key=lambda t: -t[1][0] * t[1][1] * t[1][2])[:3]
    # cabeça: maior cubo sólido de um osso com "head" / "cabeca" no nome
    cab = [(nome, c['size']) for nome, c in cubos if re.search(r'head|cabeca', nome) and min(c['size']) > 0]
    cab = sorted(cab, key=lambda t: -t[1][0] * t[1][1] * t[1][2])[:1]
    tex = None
    if tex_path and os.path.exists(tex_path):
        im = Image.open(tex_path).convert('RGBA')
        px = [p for p in im.getdata() if p[3] > 20]
        cores = len(set(p[:3] for p in px))
        tex = (im.size, cores)
    return dict(n=n, planos=planos, girados=girados, H=H, W=W, maior_face=faces[0], vol=vol, cab=cab, tex=tex,
                desc=g['description'])


linhas = []
for a in ALVO:
    e = extrai(a)
    if not e:
        print('sem', a); continue
    m = medir(e['geo'], e['tex'])
    bs = alt = None
    if 'sp' in e:
        s = json.load(open(e['sp'], encoding='utf8'))
        bs, alt = s.get('baseScale'), s.get('height')
    m.update(nome=a, baseScale=bs, alt_dm=alt)
    linhas.append(m)

mine = [
    ('PIROCOCO r57', r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/oficial/pirococo.geo.json',
     r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/pirococo/oficial/pirococo.png', 32 / 56.3),
    ('COCORREGO v25', r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/oficial/cocorrego.geo.json',
     r'C:/Users/rafae/Desktop/GALETOCRAFT/modelos/cocorrego/oficial/cocorrego.png', 44 / 64),
    ('BLAZIKEN f', DEST + '/0257_blaziken/blaziken_female.geo.json', DEST + '/0257_blaziken/blaziken.png', 1.0),
]
for nome, gp, tp, esc in mine:
    m = medir(gp, tp)
    m.update(nome=nome, baseScale=esc, alt_dm=None)
    linhas.append(m)

print('%-14s %5s %5s %4s %4s %4s  %5s %6s %7s  %-26s %-22s %s' % (
    'modelo', 'H(u)', 'W(u)', 'cub', 'pla', 'gir', 'escal', 'blocos', 'tx/pxMC', 'maior face (texels, %H2)', 'cabeca', 'textura/cores'))
for m in linhas:
    bs = m['baseScale'] or 1
    f = m['maior_face']
    cab = ('x'.join(str(int(v)) for v in m['cab'][0][1]) + ' (%.2f H)' % (max(m['cab'][0][1][0], m['cab'][0][1][1]) / m['H'])) if m['cab'] else '-'
    print('%-14s %5.1f %5.1f %4d %4d %4d  %5.2f %6.2f %7.2f  %-26s %-22s %s' % (
        m['nome'], m['H'], m['W'], m['n'], m['planos'], m['girados'], bs, m['H'] * bs / 16, 1 / bs,
        '%dx%dx%d = %d (%.0f%%)' % (f[2][0], f[2][1], f[2][2], f[0], 100 * f[0] / (m['H'] ** 2)), cab, m['tex']))

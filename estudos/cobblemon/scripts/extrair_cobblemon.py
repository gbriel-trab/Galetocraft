"""Extrai do jar do Cobblemon os modelos (M), animações (A), posers (P), texturas (T), resolvedores (R) e espécies (S).

Uso: python -I extrair_cobblemon.py <Cobblemon-fabric-*.jar> <pasta de saída>
O jar instalado fica em %APPDATA%/.minecraft/versions/Cobblemon Official Modpack [Fabric] .../mods/.
Os assets têm licença CC não comercial: só referência de técnica, nunca vão para o repositório.
"""
import zipfile, sys, os
jar, out = sys.argv[1], sys.argv[2]
pref = {'assets/cobblemon/bedrock/pokemon/models/':'M','assets/cobblemon/bedrock/pokemon/animations/':'A',
        'assets/cobblemon/bedrock/pokemon/posers/':'P','assets/cobblemon/textures/pokemon/':'T',
        'data/cobblemon/species/':'S','assets/cobblemon/bedrock/pokemon/resolvers/':'R'}
n={}
with zipfile.ZipFile(jar) as z:
    for i in z.infolist():
        for p,d in pref.items():
            if i.filename.startswith(p) and not i.is_dir():
                rel=i.filename[len(p):]
                dst=os.path.join(out,d,rel)
                os.makedirs(os.path.dirname(dst),exist_ok=True)
                with open(dst,'wb') as f: f.write(z.read(i))
                n[d]=n.get(d,0)+1
print(n)

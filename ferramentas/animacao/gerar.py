"""Gera o .animation.json completo (estilo Cobblemon) de uma espécie a partir do .geo.json dela.

Uso:
  python ferramentas/animacao/gerar.py <id>                 # lê assets/.../models/entity/<id>.geo.json e grava as animações no mod
  python ferramentas/animacao/gerar.py --todas              # todas as espécies que têm .geo.json no mod
  python ferramentas/animacao/gerar.py <id> --geo caminho.geo.json --saida pasta   # modelo de fora / gravar em outro lugar
  python ferramentas/animacao/gerar.py <id> --rig           # só mostra o que o detector achou no modelo

Perfil de cada espécie (peso, energia, voa?, golpe físico, jeito de andar) em PERFIS abaixo. A velocidade vem do
registro Java (ModEntidades.java, galo("id", ..., velocidade, dano)), para o passo casar com o chão no jogo.
O que o modelo precisa ter para cada animação está em docs/animacao/CONTRATO_RIG.md; ossos que faltam só deixam a
animação mais pobre (o gerador avisa), nunca quebram.
"""
import re, sys
from pathlib import Path

AQUI = Path(__file__).resolve().parent
RAIZ = AQUI.parent.parent
sys.path.insert(0, str(AQUI))
ASSETS = RAIZ / "galetocraft/src/main/resources/assets/galetocraft"
REGISTRO = RAIZ / "galetocraft/src/main/java/br/galetocraft/registro/ModEntidades.java"

from rig import Rig
from galo import Gerador, Perfil
import estilo

# Perfil por espécie. Campos (todos opcionais; ver Perfil em galo.py):
#   peso 0..1 (leve e nervoso .. colossal), energia 0..1 (calmo .. agitado), voador (gera air_idle/air_fly/air_glide),
#   fisico "bicada" | "esporao", andar "passo" | "pulo", amp_cadeia (ondulação de penas compridas, cipós, rabos),
#   levanta "impulso" | "balanco" | "salto" | "voo" (como sai do desmaio).
# Exemplo: "galo_de_fogo": dict(peso=0.6, energia=0.6, voador=True, fisico="esporao"),
PERFIS = {
    "manequim": dict(peso=0.5, energia=0.5, voador=True),
    # entregas do GPT Astra (integrar_aprovados.py usa o gerador para o sono, o canto, o desmaio e as manias)
    "pirococo": dict(peso=0.45, energia=0.7, fisico="esporao"),      # fênix de fogo, ágil e briguenta
    "cocorrego": dict(peso=0.7, energia=0.35, amp_cadeia=0.8, levanta="balanco"),   # monge da maré, grande e calmo
    "esporoco": dict(peso=0.35, energia=0.45, amp_cadeia=1.2),        # cogumelo-flor, pequeno, cipó comprido
    "cocorak": dict(peso=0.9, energia=0.3, fisico="esporao", levanta="balanco"),    # rocha, colossal e pesado
    "cocorion": dict(peso=0.45, energia=0.8, fisico="esporao"),       # lutador de lâminas, rápido
    "cocorvolt": dict(peso=0.4, energia=0.85),                        # elétrico, nervoso
    # os demais usam o perfil padrão; aqui só o jeito de levantar de quem não levanta como galinha
    "libeloco": dict(levanta="voo"),                                  # libélula: não tem pernas
    "frankoco": dict(levanta="balanco"),                              # remendado e duro
    "cabacoco": dict(levanta="balanco"),                              # carrega uma casa nas costas
    "wukoco": dict(levanta="salto"),                                  # lutador
    "garnaparte": dict(peso=0.3, energia=0.8, levanta="salto"),       # garnisé imperador: miúdo e cheio de si
    "karakanto": dict(peso=0.6, energia=0.4, amp_cadeia=0.6, levanta="balanco"),    # boneco de laca: madeira, articulado
    "alvorante": dict(peso=0.45, energia=0.6, levanta="impulso"),     # esgrimista, elegante
    "esporacus": dict(peso=0.5, energia=0.8, fisico="esporao", levanta="salto"),    # gladiador
    "kintsugema": dict(peso=0.75, energia=0.3, levanta="balanco"),    # vaso de porcelana: pesado e cuidadoso
    "cisnevao": dict(peso=0.65, energia=0.4, levanta="impulso"),      # guardião de armadura: calmo e imponente
    "corveu": dict(peso=0.5, energia=0.65, fisico="esporao", levanta="salto"),      # senhor dos corvos: manto pesado, bote rápido
    "alectarion": dict(peso=0.85, energia=0.3, fisico="esporao", levanta="balanco"),  # general de olhos cobertos: pesado e sem pressa
    "vesperon": dict(peso=0.72, energia=0.45, fisico="esporao", levanta="impulso"),    # cavaleiro ferido: arrasta a espada e explode no golpe
    "abissario": dict(peso=0.78, energia=0.4, levanta="impulso"),      # capitão afogado: pesado de água, firme no convés
    # a turma do mar e o devorador (01/01/2027): os clipes que valem são os do esqueleto-mestre (animacao/mestre); isto é só o peso de cada um
    "tartugalo": dict(peso=0.75, energia=0.3, levanta="balanco"),      # navegante de casco: devagar e sempre
    "polvoco": dict(peso=0.3, energia=0.7, levanta="salto"),           # oito braços moles: escorrega mais do que anda
    "baiaco": dict(peso=0.35, energia=0.6, levanta="salto"),           # balão zangado
    "martelion": dict(peso=0.65, energia=0.6, levanta="impulso"),      # gladiador: a cabeça pesa mais que o resto
    "morsgard": dict(peso=0.9, energia=0.25, levanta="balanco"),       # morsa de guarda: barriga no chão
    "medusiria": dict(peso=0.2, energia=0.5, levanta="impulso"),       # bailarina: flutua, não pisa
    "abissolume": dict(peso=0.5, energia=0.45, levanta="impulso"),     # bocão do fundo: espera parado e morde
    "glacibala": dict(peso=0.95, energia=0.2, levanta="balanco"),      # ilha que nada
    "orcarrasco": dict(peso=0.85, energia=0.5, fisico="esporao", levanta="impulso"),  # carrasco: pesado e sem errar
    "nidharok": dict(peso=1.0, energia=0.35, fisico="esporao", levanta="impulso"),    # o devorador: o chão treme
    # as primeiras formas dos iniciais: o jeito da forma adulta, mais leves e mais agitadas
    "cinerim": dict(peso=0.25, energia=0.85, levanta="salto"),
    "marulino": dict(peso=0.35, energia=0.6, levanta="salto"),
    "oleana": dict(peso=0.25, energia=0.65, amp_cadeia=0.8, levanta="salto"),
    "dunico": dict(peso=0.45, energia=0.5, fisico="esporao", levanta="balanco"),
    "ventisco": dict(peso=0.25, energia=0.9, fisico="esporao", levanta="salto"),
    "trovim": dict(peso=0.3, energia=0.9, levanta="salto"),
    "cisneve": dict(peso=0.35, energia=0.55, levanta="impulso"),
    "corvino": dict(peso=0.3, energia=0.75, fisico="esporao", levanta="salto"),
}

def velocidade(id_, padrao=0.26):
    """Atributo MOVEMENT_SPEED da espécie, lido do registro Java (o mesmo número que a GaloEntity usa)."""
    if REGISTRO.exists():
        m = re.search(rf'galo\("{id_}",\s*[\d.]+f?,\s*[\d.]+f?,\s*\w+,\s*[\d.]+,\s*([\d.]+)', REGISTRO.read_text(encoding="utf-8"))
        if m: return float(m.group(1))
    return padrao

def perfil(id_):
    return Perfil(velocidade=velocidade(id_), **PERFIS.get(id_, {}))

def gerar(id_, geo=None, saida=None, mostrar=True):
    geo = Path(geo) if geo else ASSETS / f"geckolib/models/entity/{id_}.geo.json"
    rig = Rig(geo)
    p = perfil(id_)
    anims = Gerador(rig, p).todas()
    destino = Path(saida) if saida else ASSETS / "geckolib/animations/entity"
    destino.mkdir(parents=True, exist_ok=True)
    caminho = destino / f"{id_}.animation.json"
    estilo.salvar(caminho, id_, anims)
    if mostrar:
        d = {a.nome: a.duracao for a in anims}
        print(f"{id_}: {len(anims)} animações -> {caminho}")
        print(f"  velocidade {p.velocidade}: andar {d['ground_walk']} s, correr {d['ground_run']} s, idle {d['ground_idle']} s"
              f"{'  (voa)' if p.voador else ''}")
        faltam = []
        if not rig.palpebras: faltam.append("palpebra_e/d (sem piscar)")
        if "bico_inf" not in rig.papel: faltam.append("bico_inf (bico não abre)")
        if rig.asas and not rig.asas2: faltam.append("asa_e2/d2 (asa sem dobra)")
        if not rig.tarsos and not rig.quadrupede: faltam.append("tarso_e/d (perna sem joelho)")
        if not rig.pes and not rig.quadrupede: faltam.append("pe_e/d (pé não fica plano no chão)")
        if faltam: print("  rig sem: " + ", ".join(faltam) + "  -> ver docs/animacao/CONTRATO_RIG.md")
    return caminho, anims

def todas_ids():
    return sorted(p.name.split(".")[0] for p in (ASSETS / "geckolib/models/entity").glob("*.geo.json"))

if __name__ == "__main__":
    args = sys.argv[1:]
    opc = {}
    for chave in ("--saida", "--geo"):
        if chave in args:
            i = args.index(chave); opc[chave] = args[i + 1]; del args[i:i + 2]
    ids = todas_ids() if "--todas" in args else [a for a in args if not a.startswith("--")]
    if not ids:
        print(__doc__); sys.exit(1)
    for id_ in ids:
        geo = opc.get("--geo") or ASSETS / f"geckolib/models/entity/{id_}.geo.json"
        if "--rig" in args: print(Rig(geo).resumo())
        else: gerar(id_, geo=geo, saida=opc.get("--saida"))

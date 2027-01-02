"""O jeito de cada galeto: os números (e a pose de briga) que fazem o mesmo movimento parecer de gente diferente."""
from dataclasses import dataclass, field, replace

@dataclass
class Jeito:
    peso: float = .5          # 0 pena, 1 rocha
    # andar
    t_andar: float = .86      # segundos de duas passadas
    passo: float = .92        # tamanho da passada (em alturas de perna)
    alto: float = .34         # quanto o pé sobe
    junta: float = 0.0        # junta os pés na linha do meio (modelo) ao andar
    quica: float = 1.0        # sobe e desce
    ginga: float = 1.0        # tomba para o lado do pé de apoio
    reb: float = 1.0          # rebola (gira o quadril)
    tronco: float = 2.0       # inclinação para a frente ao andar
    queixo: float = 0.0       # + olha para baixo
    cabeceio: float = 1.0     # a cabeça que vai e fica
    braco: float = .5         # asas balançam como braços
    asa_tras: float = 0.0     # asas para trás ao andar
    apoio: float = .62        # parte do ciclo com o pé no chão
    anda: str = "ave"         # ave, quatro, paira, desliza, duro
    pose: dict = field(default_factory=dict)      # postura do dia a dia, somada em tudo que é de pé (poses.py)
    # correr
    corre: str = "ave"        # ave, ninja, quatro, bola, pulinho, duro, desliza, paira, casa
    t_corre: float = .46
    # parado
    nervo: float = .5         # 0 estátua, 1 não para quieto
    nobre: float = .2         # 0 cabeça aos trancos (galinha), 1 virada macia
    respira: float = 1.0
    t_resp: float = 2.0
    troca: float = 1.0        # troca o peso de uma perna para a outra
    t_parado: float = 0.0     # segundos da volta do parado (0 = a do clipe aprovado)
    # briga
    guarda: dict = field(default_factory=dict)    # o que esta guarda tem de diferente
    pulo: float = 1.0         # quica na guarda como boxeador
    t_pulo: float = .6
    raiva: float = .35        # pálpebra meio fechada

J = Jeito
FILHOTE = J(peso=.2, t_andar=.62, passo=1.25, alto=.62, quica=1.5, ginga=2.2, reb=1.4, cabeceio=.7, braco=.9, corre="pulinho", t_corre=.42, nervo=.8, t_resp=1.5, pulo=1.6, t_pulo=.5)

JEITOS = {
    # ---- os iniciais, formas finais
    "pirococo": J(peso=.55, t_andar=1.12, passo=.94, alto=.3, quica=.7, ginga=.75, reb=1.2, tronco=-4, cabeceio=.3, braco=.25, nervo=.2, nobre=.85, t_resp=2.67, t_parado=8.0, corre="capa", t_corre=.52, pulo=.45, t_pulo=1.1,
                  guarda=dict(yaw=-18, pyaw=-6, cyaw=0, pit=3, y=-.06, d_pz=-.3, e_pz=.3, px=.05, d_frente=-38, d_abre=26, d_lequea=8, d_mao=-20, e_frente=30, e_abre=-8, e_lequea=4)),
    "cocorrego": J(peso=.55, t_andar=1.15, passo=.7, alto=.14, quica=.28, ginga=.35, reb=.6, tronco=0, cabeceio=.15, braco=.15, anda="desliza", nervo=.12, nobre=.9, t_resp=2.67, corre="desliza", t_corre=.56, pulo=.3, t_pulo=1.2,
                   guarda=dict(yaw=-22, pyaw=0, e_frente=52, d_frente=18, e_dobra=18, d_dobra=30, d_abre=12)),
    "esporoco": J(peso=.3, t_andar=.84, passo=1.05, quica=1.2, reb=1.3, tronco=-2, cabeceio=1.2, nervo=.6, t_corre=.44, pulo=1.2),
    "cocorak": J(peso=.9, t_andar=1.12, passo=.78, alto=.26, quica=.8, ginga=1.3, reb=.8, tronco=1, cabeceio=.4, braco=.3, nervo=.12, nobre=.7, t_resp=2.67, corre="duro", t_corre=.6, pulo=.2, t_pulo=1.4,
                 guarda=dict(pit=3, y=-.05, abre=4)),
    "cocorion": J(peso=.25, t_andar=.88, passo=.98, alto=.3, quica=.7, ginga=.5, reb=1.2, tronco=5, cabeceio=.35, braco=.9, asa_tras=.6, nervo=.35, nobre=.4, corre="ninja", t_corre=.44, pulo=.8, t_pulo=.56,
                  guarda=dict(y=-.2, pit=20, ppit=6, yaw=-20, d_frente=-30, e_frente=38, d_abre=22, e_abre=8, e_dobra=34, d_pz=-.34, e_pz=.34)),
    "cocorvolt": J(peso=.5, t_andar=1.12, passo=.8, alto=.2, quica=.4, ginga=.4, reb=.7, tronco=2, queixo=3, cabeceio=.25, braco=.2, nervo=.1, nobre=.95, t_resp=2.4, corre="desliza", t_corre=.54, pulo=.25, t_pulo=1.2,
                   guarda=dict(pit=4, cpit=6, abre=20, frente=12)),
    "renacoco": J(peso=.3, t_andar=1.0, passo=.95, alto=.42, quica=.7, ginga=.5, reb=.8, tronco=-3, cabeceio=.8, braco=.2, nervo=.3, nobre=.8, t_corre=.5, pulo=.5, t_pulo=.9,
                  guarda=dict(pit=2, ppit=-6, abre=30, cpit=2)),
    "sirenoco": J(peso=.35, t_andar=1.02, passo=.9, alto=.3, quica=.8, ginga=1.2, reb=1.9, tronco=-3, cabeceio=.6, nervo=.3, nobre=.9, t_corre=.52, pulo=.5, t_pulo=1.0, guarda=dict(pit=2, abre=26, yaw=-12)),
    "quetzalcoco": J(peso=.7, t_andar=1.2, passo=.9, alto=.32, quica=.6, ginga=.7, reb=1.4, tronco=-3, cabeceio=.6, braco=.2, nervo=.2, nobre=1, t_resp=2.67, t_corre=.6, pulo=.35, t_pulo=1.2,
                     guarda=dict(pit=6, ppit=-8, abre=34, cauda=12, cpit=4)),
    "wukoco": J(peso=.25, t_andar=.8, passo=1.05, alto=.45, quica=1.3, ginga=1.3, reb=1.4, tronco=3, cabeceio=.4, braco=1.2, nervo=.9, nobre=.1, corre="ave", t_corre=.42, pulo=1.4, t_pulo=.5,
                guarda=dict(y=-.24, pit=14, d_pz=-.3, e_pz=.36, px=.14, yaw=-24)),
    "alvorante": J(peso=.3, t_andar=1.05, passo=1.0, alto=.4, quica=.6, ginga=.35, reb=.6, tronco=-4, cabeceio=.5, braco=.2, nervo=.25, nobre=.9, t_corre=.5, pulo=.8, t_pulo=.7,
                   guarda=dict(yaw=-34, cyaw=0, pit=-2, d_pz=-.35, e_pz=.42, e_abre=36, e_frente=40, d_abre=18)),
    "cisnevao": J(peso=.4, t_andar=1.12, passo=.88, alto=.3, quica=.5, ginga=.5, reb=.9, tronco=-3, cabeceio=.5, braco=.15, nervo=.15, nobre=1, t_resp=2.67, corre="desliza", t_corre=.56, pulo=.35, t_pulo=1.2, guarda=dict(pit=0, ppit=-6, abre=30, cpit=4)),
    "corveu": J(peso=.45, t_andar=1.1, passo=1.0, alto=.3, quica=.6, ginga=.6, reb=1.1, tronco=6, queixo=5, cabeceio=.8, braco=.15, nervo=.2, nobre=.5, corre="ninja", t_corre=.5, pulo=.3, t_pulo=1.2,
                guarda=dict(y=-.2, pit=20, ppit=6, cpit=6, abre=26, frente=8)),
    "alectarion": J(peso=.6, t_andar=1.3, passo=.86, alto=.26, quica=.35, ginga=.4, reb=.7, tronco=-4, cabeceio=.3, braco=.1, nervo=.08, nobre=1, t_resp=2.67, corre="desliza", t_corre=.62, pulo=.2, t_pulo=1.4, guarda=dict(pit=-2, ppit=-4, abre=24, y=-.04)),
    "vesperon": J(peso=.72, t_andar=1.24, passo=.9, alto=.2, quica=.5, ginga=1.5, reb=.5, tronco=7, queixo=5, cabeceio=.12, braco=.12, nervo=.1, nobre=.9, t_resp=2.67, t_parado=12.0, troca=.5, corre="arrasta", t_corre=.56, pulo=.2, t_pulo=1.4,
                  pose=dict(pit=3, cpit=4), guarda=dict(yaw=-16, y=-.1, pit=8, ppit=2, cpit=5, d_frente=-14, d_abre=6, d_pz=.12, e_pz=-.1, px=.02)),
    # o capitão dos naufrágios: pernas de mar. Anda como quem está num convés que balança; tudo pesa, tudo escorre
    "abissario": J(peso=.78, t_andar=1.28, passo=.86, alto=.26, quica=.5, ginga=1.9, reb=.8, tronco=-3, queixo=2, cabeceio=.2, braco=.3, nervo=.14, nobre=.75, t_resp=3.0, t_parado=12.0, troca=.6, anda="conves", corre="carga", t_corre=.58, pulo=.2, t_pulo=1.5,
                   guarda=dict(yaw=22, y=-.1, pit=7, ppit=2, cpit=4, e_frente=46, e_abre=10, d_frente=-16, d_abre=30, d_pz=-.26, e_pz=.24, px=.06)),
    # ---- comuns, raros e épicos
    "taturico": J(peso=.85, t_andar=.66, passo=.62, alto=.24, quica=.9, ginga=1.4, reb=1.2, tronco=3, cabeceio=.5, nervo=.5, corre="bola", t_corre=.5, pulo=.5, t_pulo=.8, guarda=dict(y=-.18, pit=12, cpit=8)),
    "axococo": J(peso=.4, t_andar=.78, passo=.9, alto=.4, quica=1.3, ginga=2.0, reb=1.4, tronco=0, cabeceio=.6, braco=.8, nervo=.6, nobre=.4, t_corre=.46, pulo=1.3),
    "vagalo": J(peso=.2, t_andar=.72, passo=1.0, alto=.4, quica=1.2, cabeceio=1.3, nervo=1.0, nobre=0, t_resp=1.6, t_corre=.4, pulo=1.4, t_pulo=.5),
    "morcegalo": J(peso=.25, t_andar=.8, passo=.95, alto=.4, quica=1.3, ginga=1.4, tronco=7, queixo=4, cabeceio=.7, asa_tras=.4, nervo=.7, nobre=.1, corre="ninja", t_corre=.42, pulo=1.1, guarda=dict(y=-.16, pit=16, abre=30)),
    "espinhoco": J(peso=.45, t_andar=.62, passo=.85, alto=.34, quica=1.2, ginga=1.2, tronco=3, cabeceio=1.0, nervo=.95, nobre=0, t_resp=1.33, t_corre=.38, pulo=1.2, t_pulo=.44, guarda=dict(pit=14, cauda=16, cpit=4)),
    "salambrasa": J(peso=.7, t_andar=.92, passo=.95, alto=.36, quica=.7, ginga=.8, reb=1.8, tronco=0, cabeceio=.4, anda="quatro", corre="quatro", t_corre=.46, nervo=.4, pulo=.5, t_pulo=.8, guarda=dict(y=-.14, pit=4, cpit=2)),
    "quartzalo": J(peso=.8, t_andar=1.02, passo=.88, alto=.3, quica=1.0, ginga=1.4, reb=.9, tronco=6, cabeceio=.7, braco=.5, nervo=.25, nobre=.5, corre="duro", t_corre=.56, pulo=.4, t_pulo=.9),
    "carangoco": J(peso=.6, t_andar=.74, passo=.85, alto=.34, quica=1.0, ginga=1.7, reb=.6, tronco=2, cabeceio=.5, nervo=.55, t_corre=.42, pulo=1.0, t_pulo=.56, guarda=dict(y=-.16, px=.16, d_frente=24, e_frente=24, abre=18)),
    "faiscoco": J(peso=.35, t_andar=.74, passo=.95, alto=.5, quica=1.6, ginga=1.6, reb=1.4, tronco=0, cabeceio=.8, braco=.6, nervo=.7, t_corre=.42, pulo=1.4, t_pulo=.5),
    "libeloco": J(peso=.1, t_andar=.8, tronco=10, anda="paira", corre="paira", t_corre=.6, nervo=.9, nobre=0, pulo=1.0, t_pulo=.6, troca=0, guarda=dict(pit=10, y=.0)),
    "castoroco": J(peso=.8, t_andar=.84, passo=.72, alto=.26, quica=1.0, ginga=2.0, reb=1.2, tronco=2, cabeceio=.5, nervo=.4, corre="duro", t_corre=.5, pulo=.5, t_pulo=.8),
    "mariposoco": J(peso=.15, t_andar=.88, passo=.85, alto=.36, quica=1.0, ginga=.9, tronco=-1, cabeceio=.8, nervo=.5, nobre=.6, t_corre=.48, pulo=.9, t_pulo=.7, guarda=dict(abre=30)),
    "frankoco": J(peso=.95, t_andar=1.24, passo=.8, alto=.3, quica=.9, ginga=2.2, reb=.4, tronco=2, cabeceio=.05, braco=.1, anda="duro", corre="duro", t_corre=.66, nervo=.15, nobre=.3, t_resp=2.67, pulo=.15, t_pulo=1.4, guarda=dict(frente=62, abre=6, pit=6)),
    "cabacoco": J(peso=1.0, t_andar=1.2, passo=.92, alto=.46, quica=1.1, ginga=2.0, reb=1.0, tronco=1, cabeceio=.4, braco=.1, corre="ave", t_corre=.6, nervo=.25, nobre=.5, t_resp=2.67, pulo=.3, t_pulo=1.2),
    "garnaparte": J(peso=.35, t_andar=.7, passo=1.15, alto=.7, quica=1.0, ginga=.9, reb=.8, tronco=-5, queixo=-4, cabeceio=.4, braco=.6, nervo=.35, nobre=.4, corre="pulinho", t_corre=.42, pulo=.9, guarda=dict(pit=-2, cpit=-3, abre=12)),
    "karakanto": J(peso=.5, t_andar=.9, passo=.95, alto=.42, quica=.9, ginga=1.0, reb=1.2, tronco=0, cabeceio=1.0, nervo=.55, nobre=0, t_corre=.46, pulo=.9, guarda=dict(y=-.16, pit=12, cauda=-6)),
    "esporacus": J(peso=.7, t_andar=.94, passo=.9, alto=.32, quica=1.0, ginga=1.2, reb=1.1, tronco=3, cabeceio=.6, braco=.9, nervo=.35, nobre=.3, t_corre=.48, pulo=.8, t_pulo=.7, guarda=dict(y=-.16, pit=12, d_pz=-.34, e_pz=.36, yaw=-18)),
    "kintsugema": J(peso=.6, t_andar=1.02, passo=.95, alto=.4, quica=.5, ginga=.7, reb=.5, tronco=-2, cabeceio=.35, braco=.1, nervo=.2, nobre=.8, t_corre=.54, pulo=.4, t_pulo=1.0, guarda=dict(pit=2, abre=18)),
    # ---- a turma do mar (ver mar.py) e a Lenda do abismo
    "tartugalo": J(peso=.7, t_andar=1.3, t_corre=.72, ginga=1.0, anda="tartaruga", corre="ave", nervo=.15, nobre=.7, t_resp=2.6, troca=0, pulo=.3, t_pulo=1.2, guarda=dict(y=-.04, pit=4, cpit=3, d_pz=-.1, e_pz=.1, abre=3)),
    "polvoco": J(peso=.25, t_andar=1.0, t_corre=.56, anda="polvo", nervo=.75, nobre=.3, t_resp=2.0, troca=0, pulo=1.0, t_pulo=.7, guarda=dict(y=-.08, pit=6, cpit=3, d_abre=16, e_abre=16, d_frente=18, e_frente=18, d_pz=.2, e_pz=.05)),
    "baiaco": J(peso=.35, t_andar=.74, t_corre=.5, anda="baiacu", nervo=.6, nobre=.1, t_resp=1.8, troca=0, pulo=1.2, t_pulo=.6, guarda=dict(y=0, pit=4, abre=16)),
    "martelion": J(peso=.55, t_andar=1.16, t_corre=.62, anda="nada", nervo=.35, nobre=.5, t_resp=2.2, troca=0, pulo=.7, t_pulo=.8, guarda=dict(y=-.04, pit=8, cpit=6, abre=14)),
    "morsgard": J(peso=.9, t_andar=1.5, t_corre=.8, anda="foca", nervo=.1, nobre=.9, t_resp=2.8, troca=0, pulo=.2, t_pulo=1.5, guarda=dict(y=0, pit=-5, ppit=0, cpit=3, abre=5, d_px=.06, e_px=.06)),
    "medusiria": J(peso=.15, t_andar=1.5, t_corre=.8, anda="medusa", nervo=.2, nobre=1.0, t_resp=2.4, troca=0, pulo=.6, t_pulo=1.1, guarda=dict(y=.04, pit=2, ppit=-3, abre=22, cpit=2)),
    "abissolume": J(peso=.5, t_andar=1.3, t_corre=.66, anda="espreita", nervo=.3, nobre=.5, t_resp=2.4, troca=0, pulo=.5, t_pulo=1.0, guarda=dict(y=-.05, pit=7, cpit=4, bico=10, abre=14)),
    "glacibala": J(peso=1.0, t_andar=2.0, t_corre=1.0, anda="baleia", nervo=.05, nobre=1.0, t_resp=3.4, troca=0, pulo=.15, t_pulo=1.7, guarda=dict(y=-.02, pit=3, cpit=2, abre=8)),
    "orcarrasco": J(peso=.75, t_andar=1.3, t_corre=.68, anda="orca", nervo=.2, nobre=.6, t_resp=2.4, troca=0, pulo=.6, t_pulo=.9, guarda=dict(y=-.06, pit=9, ppit=4, cpit=3, yaw=-16, d_frente=12, e_frente=34, abre=16)),
    "nidharok": J(peso=.9, t_andar=1.5, passo=.74, alto=.22, quica=.6, ginga=.8, reb=.7, tronco=2, cabeceio=.3, braco=0, nervo=.12, nobre=1.0, t_resp=3.0, troca=.5, t_corre=1.0, corre="muleta", pulo=.15, t_pulo=1.7, guarda=dict(y=-.08, pit=5, ppit=3, cpit=3, abre=0, frente=0, d_pz=0, e_pz=0, px=0)),
    # ---- as primeiras formas: o mesmo gênio do adulto, em miniatura
    "cinerim": replace(FILHOTE, tronco=-3, queixo=-3, nervo=.6),
    "marulino": replace(FILHOTE, t_andar=.7, quica=1.0, ginga=1.7, nervo=.4, nobre=.5, pulo=1.0),
    "oleana": replace(FILHOTE, nervo=.9, reb=1.8),
    "dunico": replace(FILHOTE, peso=.45, t_andar=.72, ginga=2.6, nervo=.3, nobre=.4, pulo=.9, t_pulo=.6),
    "ventisco": replace(FILHOTE, tronco=5, t_andar=.56, nervo=.7, guarda=dict(yaw=-18, d_frente=20, e_frente=34)),
    "trovim": replace(FILHOTE, t_andar=.72, quica=1.0, ginga=1.6, nervo=.35, nobre=.5, pulo=.9),
    "cisneve": replace(FILHOTE, t_andar=.74, quica=.9, ginga=1.4, nervo=.4, nobre=.7, pulo=.9),
    "corvino": replace(FILHOTE, tronco=5, queixo=4, nervo=.6),
}
def jeito(id_): return JEITOS.get(id_, Jeito())

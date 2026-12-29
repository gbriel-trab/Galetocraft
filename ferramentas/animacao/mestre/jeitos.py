"""O jeito de cada galeto: os números que fazem o mesmo movimento parecer de gente diferente."""
from dataclasses import dataclass, replace

@dataclass
class Jeito:
    peso: float = .5          # 0 pena, 1 rocha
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

JEITOS = {}
def jeito(id_): return JEITOS.get(id_, Jeito())

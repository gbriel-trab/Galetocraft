package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.casa.Colo;
import br.galetocraft.casa.ColoEMontaria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.rinha.GerenciadorRinhas;
import net.minecraft.client.Options;
import net.minecraft.core.BlockPos;

/** O mesmo galeto no poleiro, no braço, de montaria e na Rinha: ele só pode estar num lugar de cada vez. */
@SuppressWarnings("UnstableApiUsage")
public final class UmGaletoSoCena implements CenaNoJogo {
	private static final BlockPos POLEIRO = new BlockPos(0, -60, -6);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.limpar();
		palco.comando("clear @p");
		palco.comando("fill -16 -60 -16 24 -50 24 air");
		final List<UUID> ids = palco.bando("taturico:12", "cocorvolt:25", "vagalo:9");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			PoleiroCena.por(p, POLEIRO);
			ids.forEach(id -> Moradores.atender(p, new Moradores.Morar(POLEIRO, id, true)));
		});
		try {
			terreiro("os três moram no terreiro", "cocorvolt", "taturico", "vagalo");
			noBraco(ids.get(0));
			montaria(ids.get(1));
			naRinha();
		} finally {
			palco.fazerNoServidor(ColoEMontaria::recolher);
			palco.comando("fill -16 -60 -16 24 -50 24 air");
			palco.limpar();
		}
	}

	/** Espera o terreiro ficar com exatamente estes. */
	private void terreiro(String oQue, String... especies) {
		palco.esperarAte(120, () -> noTerreiro().equals(List.of(especies)));
		palco.conferirIgual(List.of(especies), noTerreiro(), oQue);
		palco.conferirIgual("{}", emDobro(), "e ninguém aparece em dobro");
	}

	private List<String> noTerreiro() {
		return palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.papel() == Papel.MORADOR).map(GaloEntity::especie).sorted().toList());
	}

	/** As espécies que o jogador vê mais de uma vez (o do braço não é uma criatura no mundo, e não conta aqui). */
	private String emDobro() {
		return palco.noCliente(mc -> {
			final Map<String, Integer> quantos = new TreeMap<>();
			mc.level.getEntitiesOfClass(GaloEntity.class, mc.player.getBoundingBox().inflate(100)).forEach(g -> quantos.merge(g.especie(), 1, Integer::sum));
			quantos.values().removeIf(n -> n < 2);
			return quantos.toString();
		});
	}

	private List<Papel> papeis(String especie) {
		return palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.especie().equals(especie)).map(GaloEntity::papel).toList());
	}

	private void noBraco(UUID id) {
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, id));
		terreiro("o Taturico foi para o braço e saiu do terreiro", "cocorvolt", "vagalo");
		palco.comando("tp @p 0.5 -60 1.5 180 14");
		palco.esperar(8);
		palco.foto("no_braco");
		palco.comando("tp @p 0.5 -60 0.5 0 40");
		palco.esperar(8);
		palco.contexto.getInput().pressKey((Options o) -> o.keyUse);
		palco.esperar(30);
		palco.conferirIgual(List.of(Papel.COMPANHIA), papeis("taturico"), "ele desceu para passear, e é um só");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		terreiro("de volta ao Bando, ele reaparece no terreiro", "cocorvolt", "taturico", "vagalo");
	}

	private void montaria(UUID id) {
		palco.conferir(palco.noServidor(p -> {
			ColoEMontaria.pedir(p, EquipeTreinador.de(p).equipe().stream().filter(g -> g.especie().equals("vagalo")).findFirst().orElseThrow().id());
			ColoEMontaria.deixou(p, id);
			return Colo.de(p) != null;
		}), "solto ou trocado um outro, o do braço fica");
		palco.conferir(palco.noServidor(p -> {
			ColoEMontaria.deixou(p, Colo.de(p).galeto());
			return Colo.de(p) == null;
		}), "solto ou trocado o do braço, ele sai do braço na hora");
		palco.fazerNoServidor(p -> ColoEMontaria.pedir(p, id));
		terreiro("o Cocorvolt virou montaria e saiu do terreiro", "taturico", "vagalo");
		palco.conferirIgual(List.of(Papel.MONTARIA), papeis("cocorvolt"), "e é um só");
		palco.fazerNoServidor(ColoEMontaria::recolher);
		terreiro("de volta ao Bando, ele reaparece no terreiro", "cocorvolt", "taturico", "vagalo");
	}

	/** Três lutam, o quarto do Bando assiste do feno e o quinto, do Plantel, continua em casa. */
	private void naRinha() {
		palco.limpar();
		final List<UUID> ids = palco.bando("taturico:40", "cocorvolt:25", "vagalo:9", "axococo:9", "quartzalo:9", "faiscoco:9", "libeloco:9");
		palco.fazerNoServidor(p -> {
			p.setAttached(Moradores.TIPO, Map.of());
			for (int i : new int[] { 0, 3, 6 })
				Moradores.atender(p, new Moradores.Morar(POLEIRO, ids.get(i), true));
		});
		terreiro("mudou quem mora no terreiro", "axococo", "libeloco", "taturico");
		palco.conferir(LutaDeTeste.contraIndomado(palco, "pirococo:3"), "Rinha perto do poleiro");
		palco.esperar(30);
		terreiro("quem está na Rinha não está no terreiro", "libeloco");
		palco.conferirIgual(List.of(Papel.EM_CAMPO), papeis("taturico"), "um luta");
		palco.conferirIgual(List.of(Papel.PLATEIA), papeis("axococo"), "o outro assiste do feno");
		LutaDeTeste.acelerar(palco, true);
		LutaDeTeste.ateOFim(palco, true);
		palco.conferir(palco.esperarAte(40, () -> palco.noServidor(GerenciadorRinhas::emCena)), "a cena do fim toca");
		palco.conferir(palco.noServidor(p -> {
			ColoEMontaria.pedir(p, ids.get(0));
			ColoEMontaria.pedir(p, ids.get(1));
			return ColoEMontaria.quemEstaFora(p) == null;
		}), "enquanto ele está na arena, a tecla e o botão não trazem outro igual");
		palco.esperarAte(400, () -> palco.noServidor(p -> !GerenciadorRinhas.emCena(p)));
		palco.fazerNoCliente(mc -> mc.setScreen(null));
		terreiro("acabou a Rinha: voltam para casa", "axococo", "libeloco", "taturico");
	}
}

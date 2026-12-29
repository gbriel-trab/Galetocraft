package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.galetocraft.GaletocraftMod;
import br.galetocraft.captura.EquipeTreinador;
import br.galetocraft.captura.EquipeTreinador.Guardado;
import br.galetocraft.captura.Familia;
import br.galetocraft.captura.Linhagem;
import br.galetocraft.captura.Memoria;
import br.galetocraft.casa.Moradores;
import br.galetocraft.casa.PoleiroMemoria;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.mestre.Plumas;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** O filhote atrás da mãe: no mato, a primeira forma com a adulta; no poleiro, quem nasceu hoje, em fila com os irmãos. */
public final class FilhoteCena implements CenaNoJogo {
	private static final BlockPos POLEIRO = new BlockPos(0, -60, 8);
	private Palco palco;

	@Override
	public void rodar(Palco palco) {
		this.palco = palco;
		palco.comando("time set 1000");
		palco.comando("gamerule spawn_mobs false");
		noMato();
		noPoleiro();
		palco.comando("setblock 0 -60 8 air");
		palco.limpar();
	}

	// ---------------------------------------------------------------- no mato

	private void noMato() {
		int i = 0;
		for (String[] par : new String[][] { { "pirococo", "cinerim" }, { "cocorrego", "marulino" }, { "cisnevao", "cisneve" } }) {
			final double x = -12 + 12 * i++;
			final UUID[] dois = palco.noServidor(p -> {
				final GaloEntity mae = por(p, par[0], x, 12), filho = por(p, par[1], x + 3, 15);
				mae.entrarNaTurma(mae.getUUID());
				filho.entrarNaTurma(mae.getUUID());
				return new UUID[] { mae.getUUID(), filho.getUUID() };
			});
			passeio(par[1] + " no mato", dois[0], List.of(dois[1]), x);
			palco.fazerNoServidor(p -> {
				for (UUID u : dois)
					RinhaNoPalco.achar(p, u).discard();
			});
		}
	}

	private static GaloEntity por(ServerPlayer p, String especie, double x, double z) {
		final GaloEntity g = (GaloEntity) BuiltInRegistries.ENTITY_TYPE.getValue(GaletocraftMod.id(especie)).create(p.level(), EntitySpawnReason.COMMAND);
		g.snapTo(x, -60, z, 0, 0);
		p.level().addFreshEntity(g);
		return g;
	}

	/** Leva a mãe a passear num quadrado e mede a que distância cada filhote vem. */
	private void passeio(String quem, UUID mae, List<UUID> filhos, double x) {
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f -57 6 0 25", x));
		palco.esperar(40);
		final double[] soma = new double[filhos.size()], pior = new double[filhos.size()];
		int vezes = 0;
		boolean seguiu = false;
		final double[][] volta = { { x + 5, 12 }, { x + 5, 18 }, { x - 5, 18 }, { x - 5, 12 }, { x, 14 } };
		for (int canto = 0; canto < volta.length; canto++) {
			final double[] v = volta[canto];
			palco.fazerNoServidor(p -> {
				final GaloEntity m = RinhaNoPalco.achar(p, mae);
				m.getNavigation().moveTo(v[0], -60, v[1], m.modPasseio());
			});
			for (int i = 0; i < 30; i++) {
				palco.esperar(4);
				final double[] longe = palco.noServidor(p -> filhos.stream().mapToDouble(f -> RinhaNoPalco.achar(p, f).distanceTo(RinhaNoPalco.achar(p, mae))).toArray());
				seguiu |= palco.noServidor(p -> filhos.stream().allMatch(f -> RinhaNoPalco.achar(p, f).objetivos().contains("AtrasDaMaeGoal")));
				if (canto > 0 || i > 14) {
					vezes++;
					for (int k = 0; k < longe.length; k++) {
						soma[k] += longe[k];
						pior[k] = Math.max(pior[k], longe[k]);
					}
				}
				if (i == 12)
					palco.foto(quem.replace(' ', '_') + "_" + canto);
				if (palco.noServidor(p -> RinhaNoPalco.achar(p, mae).getNavigation().isDone()))
					break;
			}
		}
		final List<String> conta = new ArrayList<>();
		for (int k = 0; k < soma.length; k++)
			conta.add(String.format(Locale.ROOT, "%.1f (pior %.1f)", soma[k] / vezes, pior[k]));
		palco.log(quem + ": distância até a mãe, em blocos: " + conta);
		palco.conferir(seguiu, quem + ": foi atrás dela");
		for (int k = 0; k < soma.length; k++)
			palco.conferir(soma[k] / vezes < 4 + 1.5 * k && pior[k] < 8 + 1.5 * k, quem + ": o filhote " + (k + 1) + " não fica para trás: " + conta.get(k));
	}

	// ---------------------------------------------------------------- no poleiro

	private void noPoleiro() {
		palco.bando("cocorrego:30", "marulino:1", "marulino:1", "marulino:1", "taturico:12");
		palco.comando("time set 1000");
		palco.comando("tp @p 0.5 -60 4.5 0 0");
		final List<UUID> ids = palco.noServidor(p -> EquipeTreinador.de(p).equipe().stream().map(Guardado::id).toList());
		palco.conferir(palco.noServidor(p -> {
			p.setAttached(Plumas.TIPO, Plumas.MESTRES);
			EquipeTreinador eq = EquipeTreinador.de(p);
			for (UUID f : ids.subList(1, 4))
				eq = eq.mudar(f, g -> g.comMemoria(Memoria.deHoje(p)).comLinhagem(filhoDe(ids.getFirst(), ids.get(4))));
			EquipeTreinador.gravar(p, eq);
			return PoleiroCena.por(p, POLEIRO);
		}), "poleiro no terreiro");
		palco.fazerNoServidor(p -> EquipeTreinador.de(p).todos().forEach(g -> Moradores.atender(p, new Moradores.Morar(POLEIRO, g.id(), true))));
		palco.conferir(palco.esperarAte(100, () -> palco.noServidor(p -> corpos(p).size() == 5)), "os cinco no terreiro");
		palco.esperar(60);
		palco.conferirIgual(3L, palco.noServidor(p -> corpos(p).stream().filter(g -> g.mae() != null && g.mae().especie().equals("cocorrego")).count()), "os três filhotes de hoje seguem a mãe");
		final UUID mae = palco.noServidor(p -> corpos(p).stream().filter(g -> g.especie().equals("cocorrego")).findFirst().orElseThrow().getUUID());
		final List<UUID> filhos = palco.noServidor(p -> corpos(p).stream().filter(g -> g.especie().equals("marulino")).sorted(java.util.Comparator.comparingInt(GaloEntity::getId)).map(GaloEntity::getUUID).toList());
		passeio("fila no terreiro", mae, filhos, 0);
		final Vec3 onde = palco.noServidor(p -> RinhaNoPalco.achar(p, mae).position());
		palco.comando(String.format(Locale.ROOT, "tp @p %.1f %.1f %.1f facing %.1f %.1f %.1f", onde.x + 4, onde.y + 2.2, onde.z - 3, onde.x, onde.y + 0.5, onde.z));
		palco.esperar(10);
		palco.foto("fila_parada");
		// dois dias depois já andam sozinhos
		palco.comando("time add 48000");
		palco.esperar(30);
		palco.conferirIgual(0L, palco.noServidor(p -> corpos(p).stream().filter(g -> g.mae() != null).count()), "dois dias depois, cada um anda por conta própria");
	}

	private static Linhagem filhoDe(UUID mae, UUID pai) {
		return new Linhagem(List.of(), List.of(mae, pai), "", List.of(), Optional.empty(), "", "", Familia.NENHUMA);
	}

	private static List<GaloEntity> corpos(ServerPlayer p) {
		return p.level().getBlockEntity(POLEIRO) instanceof PoleiroMemoria casa ? Moradores.testeCorpos(casa) : List.of();
	}
}

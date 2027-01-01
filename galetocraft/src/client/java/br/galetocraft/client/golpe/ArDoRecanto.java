package br.galetocraft.client.golpe;

import java.util.List;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

import br.galetocraft.regiao.MarcoMemoria;
import br.galetocraft.regiao.Recanto;

/**
 * O ar de cada recanto: as pétalas do bosque, a neve, os vaga-lumes do brejo, as bolhas do mar... Tudo em cubinhos, solto em volta do
 * marco e mais forte a cada estrela. Quem entra no recanto sente que mudou de lugar.
 */
public final class ArDoRecanto {
	/** Como a coisa anda: cai balançando, sobe, vai com o vento ou fica pairando por ali. */
	private enum Jeito { CAI, SOBE, VENTO, PAIRA }

	private record Ar(String modelo, int cor, double tamanho, Jeito jeito, boolean acesa) {}

	/** De mais longe que isto não se vê. */
	private static final double LONGE = 40;
	/** De cada cem ticks, em quantos nasce alguma coisa, por estrela. */
	private static final int POR_ESTRELA = 25;

	private static Ar cai(String modelo, int cor, double tamanho) {
		return new Ar(modelo, cor, tamanho, Jeito.CAI, false);
	}

	private static Ar sobe(String modelo, int cor, double tamanho) {
		return new Ar(modelo, cor, tamanho, Jeito.SOBE, true);
	}

	private static Ar vento(String modelo, int cor, double tamanho) {
		return new Ar(modelo, cor, tamanho, Jeito.VENTO, false);
	}

	private static Ar paira(String modelo, int cor, double tamanho) {
		return new Ar(modelo, cor, tamanho, Jeito.PAIRA, true);
	}

	private static final Map<String, List<Ar>> DE = Map.ofEntries(
			Map.entry("campina", List.of(vento("petala", 0xFFD94A, 0.07), vento("petala", 0xFFFFFF, 0.06), paira("polen", 0xFFE98A, 0.04))),
			Map.entry("bosque", List.of(cai("petala", 0xF7B4D0, 0.08), cai("petala", 0xFFD9E8, 0.07), cai("folha", 0x8CC152, 0.08))),
			Map.entry("mata_escura", List.of(paira("polen", 0xB07AE0, 0.045), cai("folha", 0x3E5A34, 0.09), paira("polen", 0xFF9A3C, 0.04))),
			Map.entry("brejo", List.of(paira("polen", 0xD8FF5A, 0.05), paira("polen", 0xA8F06A, 0.04), sobe("bolha", 0x9CC8A0, 0.05))),
			Map.entry("taiga", List.of(cai("folha", 0x4E7D57, 0.08), cai("graveto", 0x6E8A4A, 0.05), cai("folha", 0xB9762E, 0.08))),
			Map.entry("neve", List.of(cai("floco", 0xEAF8FF, 0.08), cai("floco", 0xFFFFFF, 0.06))),
			Map.entry("picos", List.of(vento("pluma", 0xFFFFFF, 0.07), vento("risco", 0xDDE8F0, 0.09), paira("faisca", 0xFFF06A, 0.05))),
			Map.entry("savana", List.of(vento("folha", 0xC9A83C, 0.07), vento("areia", 0xE8B45A, 0.04), sobe("brasa", 0xFF8A2E, 0.035))),
			Map.entry("terras_secas", List.of(vento("areia", 0xE0A860, 0.05), vento("areia", 0xC9713F, 0.04))),
			Map.entry("selva", List.of(cai("folha", 0x4FBF3A, 0.1), cai("petala", 0xF0483C, 0.08), paira("polen", 0xBFFF7A, 0.04))),
			Map.entry("mar_quente", List.of(sobe("bolha", 0xB9F4F0, 0.07), sobe("bolha", 0x7FE0E8, 0.05), paira("petala", 0xFF8FB0, 0.05))),
			Map.entry("mar_frio", List.of(sobe("bolha", 0x8FB8E8, 0.07), cai("floco", 0xCFE6FF, 0.05), sobe("bolha", 0x5A8CD0, 0.05))),
			Map.entry("cavernas", List.of(paira("polen", 0x6AF0D0, 0.05), paira("caquinho", 0xC08AF0, 0.05), paira("polen", 0xFFB85A, 0.04))),
			Map.entry("nether", List.of(sobe("brasa", 0xFF6A2A, 0.05), sobe("brasa", 0xFFB03C, 0.035), cai("areia", 0x6A5050, 0.05))),
			Map.entry("fim", List.of(paira("estrelinha", 0xC99AF0, 0.06), sobe("areia", 0xE8E0A0, 0.04), paira("estrelinha", 0xFFFFFF, 0.04))));

	private ArDoRecanto() {}

	public static void registrar() {
		MarcoMemoria.ar = ArDoRecanto::tick;
	}

	private static void tick(MarcoMemoria m) {
		final Minecraft mc = Minecraft.getInstance();
		if (m.estrelas() == 0 || m.regiao() == null || !(m.getLevel() instanceof ClientLevel mundo) || mc.player == null)
			return;
		final ParticleStatus opcao = mc.options.particles().get();
		final RandomSource s = mundo.random;
		final Vec3 meio = Vec3.atBottomCenterOf(m.getBlockPos());
		if (opcao == ParticleStatus.MINIMAL || s.nextInt(100) >= m.estrelas() * POR_ESTRELA * (EfeitosDosGolpes.leves() || opcao == ParticleStatus.DECREASED ? 0.4 : 1)
				|| !mc.gameRenderer.getMainCamera().position().closerThan(meio, LONGE))
			return;
		final List<Ar> l = DE.getOrDefault(m.regiao().id(), List.of());
		if (l.isEmpty())
			return;
		final Ar a = l.get(s.nextInt(l.size()));
		final double alto = switch (a.jeito) {
			case CAI -> 2.5 + s.nextDouble() * 2;
			case SOBE -> 0.1 + s.nextDouble() * 0.6;
			case VENTO -> 0.4 + s.nextDouble() * 2.6;
			case PAIRA -> 0.4 + s.nextDouble() * 2.2;
		};
		final Vec3 p = meio.add((s.nextDouble() * 2 - 1) * Recanto.RAIO, alto, (s.nextDouble() * 2 - 1) * Recanto.RAIO);
		if (!mundo.getBlockState(BlockPos.containing(p)).getCollisionShape(mundo, BlockPos.containing(p)).isEmpty())
			return;
		EfeitosDosGolpes.solta(nascer(mundo, a, p, s));
	}

	private static Peca nascer(ClientLevel mundo, Ar a, Vec3 onde, RandomSource s) {
		final double t = a.tamanho * (0.8 + s.nextDouble() * 0.5), gira = 0.02 + s.nextDouble() * 0.05;
		final Peca p = new Peca(mundo, a.modelo, "neutro", onde).cores(Soltas.tons(a.cor)).tam(t);
		if (!a.acesa)
			p.apagada();
		final Vec3 eixo = new Vec3(s.nextDouble() - 0.5, s.nextDouble() + 0.2, s.nextDouble() - 0.5);
		final double fase = s.nextDouble() * Math.PI * 2;
		return switch (a.jeito) {
			case CAI -> p.vive(90 + s.nextInt(50)).beiras(8, 16).tomba(eixo, fase, gira)
					.anda(new Vec3((s.nextDouble() - 0.5) * 0.03, -0.025 - s.nextDouble() * 0.02, (s.nextDouble() - 0.5) * 0.03)).solida();
			case SOBE -> p.vive(50 + s.nextInt(40)).beiras(8, 12).tomba(eixo, fase, gira).anda(new Vec3((s.nextDouble() - 0.5) * 0.012, 0.018 + s.nextDouble() * 0.02, (s.nextDouble() - 0.5) * 0.012));
			case VENTO -> p.vive(60 + s.nextInt(40)).beiras(10, 14).tomba(eixo, fase, gira * 1.6).anda(new Vec3(0.045 + s.nextDouble() * 0.03, -0.004, 0.02 + (s.nextDouble() - 0.5) * 0.02)).solida();
			case PAIRA -> p.vive(90 + s.nextInt(70)).beiras(16, 20).tomba(eixo, fase, gira).guia((x, idade) -> x.vai(onde.add(Math.sin(fase + idade * 0.045) * 0.55,
					Math.sin(fase * 2 + idade * 0.07) * 0.22, Math.cos(fase * 1.3 + idade * 0.037) * 0.55)));
		};
	}
}

package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Retratos do povo das vilas: cada ofício de frente e de costas, sentado, trabalhando, acenando e no escuro, para ver o que acende. */
public final class RetratosPovoCena implements CenaNoJogo {
	private static final double CHAO = -60;

	private record Quem(Oficio oficio, int corpo) {}

	@Override
	public void rodar(Palco palco) {
		final List<Quem> todos = new ArrayList<>();
		for (Oficio o : Oficio.values())
			for (int i = 0; i < o.corpos; i++)
				todos.add(new Quem(o, i));
		palco.conferirIgual(46, todos.size(), "são quarenta e seis pessoas");
		for (Quem q : todos)
			palco.conferir(getClass().getResource("/assets/galetocraft/gente/povo/" + q.oficio.id() + "_" + q.corpo + ".geo.json") != null, "tem corpo: " + q);
		palco.limpar();
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final int cabem = 6;
		for (int f = 0; f * cabem < todos.size(); f++) {
			final List<Quem> fila = todos.subList(f * cabem, Math.min(todos.size(), (f + 1) * cabem));
			fila(palco, fila, p -> {});
			olhar(palco, 5.0, 0);
			palco.esperar(20);
			palco.foto("povo_" + f + "_frente");
			olhar(palco, 5.0, 180);
			palco.foto("povo_" + f + "_costas");
			olhar(palco, 5.0, 40);
			palco.foto("povo_" + f + "_lado");
			fila(palco, fila, p -> p.sentar(true));
			olhar(palco, 5.0, -30);
			palco.esperar(20);
			palco.foto("povo_" + f + "_sentados");
			fila(palco, fila, p -> p.trabalhar(true));
			olhar(palco, 5.0, 25);
			palco.esperar(20);
			palco.foto("povo_" + f + "_trabalhando");
		}
		palco.comando("time set midnight");
		fila(palco, todos.stream().filter(q -> q.oficio == Oficio.GARIMPO || q.oficio == Oficio.MASCATE).toList(), p -> p.acenar(true));
		olhar(palco, 4.0, 0);
		palco.esperar(30);
		palco.foto("povo_noite");
		palco.comando("time set noon");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.semNinguem();
		palco.limpar();
	}

	/** Uma fila de gente, dois blocos entre uma pessoa e outra. */
	private static void fila(Palco palco, List<Quem> quem, Consumer<PovoEntity> como) {
		palco.semNinguem();
		palco.fazerNoServidor(jogador -> {
			for (int i = 0; i < quem.size(); i++) {
				final ServerLevel mundo = (ServerLevel) jogador.level();
				final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.COMMAND);
				p.definir(quem.get(i).oficio, quem.get(i).corpo, Component.empty());
				p.setNoAi(true);
				p.snapTo((quem.size() - 1) * 0.9 - i * 1.8, CHAO, 9, 180, 0);
				p.setYHeadRot(180);
				p.setYBodyRot(180);
				p.setCustomNameVisible(false);
				mundo.addFreshEntity(p);
				como.accept(p);
			}
		});
	}

	/** Câmera a {@code longe} blocos da fila: 0 = de frente, 180 = de costas. */
	private static void olhar(Palco palco, double longe, double angulo) {
		final Vec3 alvo = new Vec3(0, CHAO + 1.2, 9);
		final double a = Math.toRadians(angulo);
		final Vec3 olho = alvo.add(Math.sin(a) * longe, 0.5, -Math.cos(a) * longe);
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z,
				Math.toDegrees(Math.atan2(-d.x, d.z)), -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(10);
	}
}

package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import br.galetocraft.client.vila.PovoRenderer;
import br.galetocraft.vila.AcessoVilas;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.Pessoa;
import br.galetocraft.vila.PovoDoMundo;
import br.galetocraft.vila.PovoEntity;
import br.galetocraft.vila.Povos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/**
 * Retratos do povo das vilas: cada um de frente e de costas, sentado, trabalhando, acenando e no escuro, para ver o que acende.
 * Os 46 de sempre; com GALETO_POVO=estepe,..., a gente desses povos do mundo ("todos" = a de todos).
 */
public final class RetratosPovoCena implements CenaNoJogo {
	private static final double CHAO = -60;
	private static final int CABEM = 6;

	@Override
	public void rodar(Palco palco) {
		palco.limpar();
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		final List<String> quais = List.of(System.getenv().getOrDefault("GALETO_POVO", "").split(","));
		if (quais.getFirst().isEmpty())
			osDeSempre(palco);
		for (PovoDoMundo povo : Povos.todos())
			if (quais.contains(povo.id()) || quais.contains("todos"))
				retratos(palco, povo.id(), AcessoVilas.gente(povo, Oficio.MORADOR));
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.semNinguem();
		palco.limpar();
	}

	private static void osDeSempre(Palco palco) {
		final List<Pessoa> todos = new ArrayList<>();
		for (Oficio o : Oficio.values())
			for (int i = 0; i < o.corpos; i++)
				todos.add(new Pessoa(o, i, "", Component.empty()));
		palco.conferirIgual(46, todos.size(), "são quarenta e seis pessoas");
		retratos(palco, "povo", todos);
		palco.comando("time set midnight");
		fila(palco, todos.stream().filter(q -> q.oficio() == Oficio.GARIMPO || q.oficio() == Oficio.MASCATE).toList(), p -> p.acenar(true));
		olhar(palco, 4.0, 0);
		palco.esperar(30);
		palco.foto("povo_noite");
		palco.comando("time set noon");
	}

	private static void retratos(Palco palco, String nome, List<Pessoa> todos) {
		palco.conferirIgual(List.of(), palco.noCliente(mc -> todos.stream().map(RetratosPovoCena::desenho).filter(d -> PovoRenderer.modelo(d) == null).toList()), nome + ": cada um tem o corpo dele");
		for (int f = 0; f * CABEM < todos.size(); f++) {
			final List<Pessoa> fila = todos.subList(f * CABEM, Math.min(todos.size(), (f + 1) * CABEM));
			fila(palco, fila, p -> {});
			olhar(palco, 5.0, 0);
			palco.esperar(20);
			palco.foto(nome + "_" + f + "_frente");
			olhar(palco, 5.0, 180);
			palco.foto(nome + "_" + f + "_costas");
			olhar(palco, 5.0, 40);
			palco.foto(nome + "_" + f + "_lado");
			fila(palco, fila, p -> p.sentar(true));
			olhar(palco, 5.0, -30);
			palco.esperar(20);
			palco.foto(nome + "_" + f + "_sentados");
			fila(palco, fila, p -> p.trabalhar(true));
			olhar(palco, 5.0, 25);
			palco.esperar(20);
			palco.foto(nome + "_" + f + "_trabalhando");
		}
	}

	private static String desenho(Pessoa p) {
		return p.cara().isEmpty() ? "povo/" + p.oficio().id() + "_" + p.corpo() : PovoRenderer.doMundo(p.cara());
	}

	/** Uma fila de gente, dois blocos entre uma pessoa e outra. */
	private static void fila(Palco palco, List<Pessoa> quem, Consumer<PovoEntity> como) {
		palco.semNinguem();
		palco.fazerNoServidor(jogador -> {
			for (int i = 0; i < quem.size(); i++) {
				final ServerLevel mundo = (ServerLevel) jogador.level();
				final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.COMMAND);
				p.definir(quem.get(i));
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

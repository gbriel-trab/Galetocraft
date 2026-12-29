package br.galetocraft.teste.cena;

import java.util.List;
import java.util.Locale;

import br.galetocraft.dados.Aprendizado;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.phys.Vec3;

/** Retratos dos nove Mestres: de frente, de costas, sentados, andando, acenando, tocando o berrante e no escuro, para ver o que acende. */
public final class RetratosMestresCena implements CenaNoJogo {
	private static final double CHAO = -60;

	@Override
	public void rodar(Palco palco) {
		final List<String> todos = Aprendizado.get().mestres().stream().map(Aprendizado.Mestre::slug).toList();
		palco.conferirIgual(9, todos.size(), "são nove Mestres");
		palco.limpar();
		palco.comando("gamemode spectator @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		// um por um, grande, de frente e de costas
		for (String slug : todos) {
			palco.semNinguem();
			palco.fazerNoServidor(p -> por((ServerLevel) p.level(), slug, new Vec3(1.05, CHAO, 6), 160, false));
			palco.fazerNoServidor(p -> por((ServerLevel) p.level(), slug, new Vec3(-1.05, CHAO, 6), 10, false));
			olhar(palco, new Vec3(0, CHAO + 1.25, 6), 2.6, 0, 0.25);
			palco.esperar(30);
			palco.foto("um_" + slug);
		}
		// todos em fila
		palco.semNinguem();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < todos.size(); i++)
				por((ServerLevel) p.level(), todos.get(i), new Vec3(6.8 - i * 1.7, CHAO, 9), 180, false);
		});
		olhar(palco, new Vec3(0, CHAO + 1.1, 9), 6.8, 0, 0.5);
		palco.esperar(30);
		palco.foto("fila_dia");
		olhar(palco, new Vec3(0, CHAO + 1.1, 9), 6.8, 180, 0.5);
		palco.foto("fila_costas");
		palco.comando("time set midnight");
		olhar(palco, new Vec3(0, CHAO + 1.1, 9), 6.8, 0, 0.5);
		palco.esperar(30);
		palco.foto("fila_noite");
		palco.comando("time set noon");
		// sentados, acenando
		palco.semNinguem();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < todos.size(); i++)
				por((ServerLevel) p.level(), todos.get(i), new Vec3(6.8 - i * 1.7, CHAO, 9), 160, true);
		});
		olhar(palco, new Vec3(0, CHAO + 0.9, 9), 6.8, 20, 0.6);
		palco.esperar(30);
		palco.foto("fila_sentados");
		for (int i = 1; i <= 2; i++) { // as duas de saia, de perto
			olhar(palco, new Vec3(6.8 - i * 1.7, CHAO + 0.8, 9), 2.4, 45, 0.5);
			palco.foto("sentada_" + todos.get(i));
		}
		palco.semNinguem();
		palco.fazerNoServidor(p -> {
			for (int i = 0; i < todos.size(); i++)
				por((ServerLevel) p.level(), todos.get(i), new Vec3(6.8 - i * 1.7, CHAO, 9), 180, false).acenar(true);
		});
		olhar(palco, new Vec3(0, CHAO + 1.1, 9), 6.8, -25, 0.5);
		palco.esperar(30);
		palco.foto("fila_acenando");
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.semNinguem();
		palco.limpar();
	}

	private static MestreEntity por(ServerLevel mundo, String slug, Vec3 onde, float giro, boolean sentado) {
		final MestreEntity m = ModEntidades.MESTRE.create(mundo, EntitySpawnReason.COMMAND);
		m.definir(slug, 0);
		m.setNoAi(true);
		m.snapTo(onde.x, onde.y, onde.z, giro, 0);
		m.setYHeadRot(giro);
		m.setYBodyRot(giro);
		m.setCustomNameVisible(false);
		mundo.addFreshEntity(m);
		if (sentado)
			m.sentar(true);
		return m;
	}

	/** Câmera a {@code longe} blocos do alvo: 0 = do norte (de frente para quem olha para o norte), 180 = de costas. */
	private static void olhar(Palco palco, Vec3 alvo, double longe, double angulo, double acima) {
		final double a = Math.toRadians(angulo);
		final Vec3 olho = alvo.add(Math.sin(a) * longe, acima, -Math.cos(a) * longe);
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z,
				Math.toDegrees(Math.atan2(-d.x, d.z)), -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(10);
	}
}

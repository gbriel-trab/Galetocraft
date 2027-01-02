package br.galetocraft.teste.cena;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.registro.ModEntidades;
import net.minecraft.world.entity.EntityType;

/** As 24 espécies caem, veem estrelas, levantam e sacodem as penas: seis por vez, do menor ao maior, com fotos de cada momento. */
public final class LevantarCena implements CenaNoJogo {
	private static final int POR_VEZ = 6;
	/** Ticks depois do levantar em que sai uma foto. */
	private static final int[] FOTOS = {2, 12, 22, 32, 40, 48, 64, 76};

	@Override
	public void rodar(Palco palco) {
		final List<EntityType<GaloEntity>> especies = ModEntidades.GALOS.stream().sorted(Comparator.comparingDouble(EntityType::getHeight)).toList();
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (int grupo = 0; grupo * POR_VEZ < especies.size(); grupo++) {
			final List<EntityType<GaloEntity>> fila = especies.subList(grupo * POR_VEZ, Math.min(especies.size(), (grupo + 1) * POR_VEZ));
			final double alto = fila.getLast().getHeight(), vao = 0.95 * alto + 0.7, longe = 0.42 * vao * fila.size() + 0.4;
			palco.semNinguem();
			palco.comando(String.format(Locale.ROOT, "tp @p 0 -60 %.2f 0 %.1f", 6 - longe, Math.toDegrees(Math.atan2(1.62 - 0.42 * alto, longe))));
			for (int i = 0; i < fila.size(); i++)
				palco.comando(String.format(Locale.ROOT, "summon galetocraft:%s %.2f -60 6 {Rotation:[165f,0f],NoAI:1b}", ModEntidades.id(fila.get(i)),
						((fila.size() - 1) / 2.0 - i) * vao));
			palco.esperar(25);
			final String nome = "grupo" + (grupo + 1);
			palco.conferirIgual(fila.size(), palco.noServidor(p -> Palco.galetos(p).size()), nome + ": todos na fila");
			palco.fazerNoServidor(p -> Palco.galetos(p).forEach(g -> g.desmaiar(true)));
			palco.esperar(44);
			palco.foto(nome + "_caido");
			palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().filter(g -> g.levantar() == g.clipes().ticks("levantar") && g.levantar() == 0).count()) == fila.size(), nome + ": levantar dura o que dura o clipe de cada um (64 ticks; 80 no Nidhárok) e só vale para quem caiu");
			int t = 0;
			for (int foto : FOTOS) {
				palco.esperar(foto - t);
				t = foto;
				palco.foto(String.format("%s_t%02d", nome, foto));
			}
			palco.esperar(8);
			palco.conferir(palco.noServidor(p -> Palco.galetos(p).stream().noneMatch(g -> g.isDesmaiado() || g.isLevantando())), nome + ": todos de pé");
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
	}
}

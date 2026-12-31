package br.galetocraft.teste.cena;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** O rosto de perto, de olhos abertos e no meio de uma piscada: duas fotos por galeto (GALETO_ESPECIE = ids separados por vírgula). */
public final class PiscaCena implements CenaNoJogo {
	private static final Vec3 LA = new Vec3(0.5, -60, 40.5);

	@Override
	public void rodar(Palco palco) {
		palco.comando("time set noon");
		palco.comando("gamemode creative @p");
		palco.fazerNoCliente(mc -> mc.options.hideGui = true);
		for (String id : System.getenv().getOrDefault("GALETO_ESPECIE", "vesperon,corveu,cisnevao").split(",")) {
			final Especie e = DadosGaletocraft.get().especie(id);
			final GaloEntity g = palco.noServidor(p -> {
				final GaloEntity x = GaloEntity.criarCopia(p.level(), e.id(), Individuo.novo(e, RandomSource.create(5), 20), Papel.PLATEIA);
				x.setNoAi(true);
				x.snapTo(LA.x, LA.y, LA.z, 180, 0);
				x.setYHeadRot(180);
				x.setYBodyRot(180);
				p.level().addFreshEntity(x);
				return x;
			});
			final double alto = g.getBbHeight();
			palco.fazerNoServidor(p -> {
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
				p.connection.teleport(LA.x, LA.y + alto * 0.82 - 1.62, LA.z - g.getBbWidth() / 2 - alto * 0.75, 0, 0);
				p.setDeltaMovement(Vec3.ZERO);
			});
			palco.esperar(30);
			palco.foto(id + "_aberto");
			for (int vez = 0; vez < 3; vez++) {
				palco.fazerNoServidor(p -> g.triggerAnim("piscar", "piscar"));
				palco.esperar(1 + vez);
				palco.foto(id + "_piscando_" + vez);
				palco.esperar(12);
			}
			palco.fazerNoServidor(p -> g.discard());
			palco.esperar(3);
		}
		palco.fazerNoCliente(mc -> mc.options.hideGui = false);
		palco.conferir(true, "as fotos do piscar saíram");
	}
}

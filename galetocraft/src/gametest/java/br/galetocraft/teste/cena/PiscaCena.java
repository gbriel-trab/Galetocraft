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

	private static void agora(GaloEntity g) {
		try {
			final var hora = GaloEntity.class.getDeclaredField("proximoPiscar");
			hora.setAccessible(true);
			hora.setDouble(g, 0);
		} catch (ReflectiveOperationException erro) {
			throw new IllegalStateException(erro);
		}
	}

	@Override
	public void rodar(Palco palco) {
		palco.comando("time set noon");
		palco.comando("gamemode creative @p");
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(30); // de perto sem ninguém se encostar
		});
		for (String id : System.getenv().getOrDefault("GALETO_ESPECIE", "vesperon,corveu").split(",")) {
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
			// a cara é onde está o bico: cada um tem o seu lugar (o do Nidhárok fica quase quatro blocos à frente do corpo)
			final double alto = g.alturaDoDesenho();
			final double[] bico = br.galetocraft.dados.Efeitos.get().bico(id);
			final Vec3 cara = LA.add(0, (bico[0] + 0.07) * alto, -bico[1] * alto * 0.8);
			for (int vez = 0; vez < 4; vez++) {
				if (vez % 2 == 0) {
					// de frente e depois meio de lado, para quem tem os olhos dos lados da cabeça
					final double volta = vez == 0 ? 0.25 : 1.05, longe = 1.1 + alto * 0.95;
					final Vec3 olho = cara.add(Math.sin(volta) * longe, 0.15, -Math.cos(volta) * longe);
					final float giro = (float) Math.toDegrees(volta);
					palco.fazerNoServidor(p -> {
						p.getAbilities().flying = true;
						p.onUpdateAbilities();
						p.connection.teleport(olho.x, olho.y - 1.62, olho.z, giro, (float) Math.toDegrees(Math.atan2(0.15, longe)));
						p.setDeltaMovement(Vec3.ZERO);
					});
					palco.esperar(30);
				}
				palco.foto(id + "_" + vez + "_aberto");
				// a piscada dele mesmo, só que agora: chamada de fora, a de antes ainda conta como acabada e esta não começa
				palco.fazerNoCliente(mc -> agora((GaloEntity) mc.level.getEntity(g.getId())));
				palco.esperar(1);
				palco.foto(id + "_" + vez + "_piscando");
				palco.esperar(1);
				palco.foto(id + "_" + vez + "_piscando2");
				palco.esperar(17);
			}
			palco.fazerNoServidor(p -> g.discard());
			palco.esperar(3);
		}
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(70);
		});
		palco.conferir(true, "as fotos do piscar saíram");
	}
}

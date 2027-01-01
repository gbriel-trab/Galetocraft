package br.galetocraft.teste.cena;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import br.galetocraft.dados.DadosGaletocraft;
import br.galetocraft.dados.Especie;
import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.galo.Individuo;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Galetos parados lado a lado, com uma pessoa no meio para medir: de frente, de perfil e de costas (GALETO_QUEM = ids, da esquerda para a direita). */
public final class LadoALadoCena implements CenaNoJogo {
	private static final double ENTRE = 2.6, LONGE = 9;
	private static final Vec3 LA = new Vec3(0.5, -60, 40.5);

	@Override
	public void rodar(Palco palco) {
		palco.comando("time set 4000");
		palco.comando("gamemode creative @p");
		palco.contexto.getInput().resizeWindow(1920, 1080);
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = true;
			mc.options.fov().set(30); // de longe e com zoom: quase não há perspectiva, e as alturas se comparam de verdade
		});
		final List<String> quem = List.of(System.getenv().getOrDefault("GALETO_QUEM", "pirococo,renacoco").split(","));
		final double ponta = ENTRE * quem.size() / 2;
		final int[] giros = { 180, 90, 0 };
		for (int vez = 0; vez < giros.length; vez++) {
			final int giro = giros[vez];
			final List<GaloEntity> todos = palco.noServidor(p -> {
				final List<GaloEntity> postos = new ArrayList<>();
				for (int i = 0; i < quem.size(); i++) {
					final Especie e = DadosGaletocraft.get().especie(quem.get(i));
					final GaloEntity x = GaloEntity.criarCopia(p.level(), e.id(), Individuo.novo(e, RandomSource.create(5), 50), Papel.PLATEIA);
					x.setNoAi(true);
					// metade de cada lado da pessoa; quem olha vê da esquerda para a direita na ordem pedida
					final double lado = ponta - ENTRE * i - (2 * i >= quem.size() ? ENTRE : 0);
					x.snapTo(LA.x + lado, LA.y, LA.z, giro, 0);
					x.setYHeadRot(giro);
					x.setYBodyRot(giro);
					p.level().addFreshEntity(x);
					postos.add(x);
				}
				return postos;
			});
			palco.comando(String.format(Locale.ROOT, "summon minecraft:mannequin %.2f %.2f %.2f {Rotation:[%df,0f],immovable:true,hide_description:true,Tags:[\"regua\"]}", LA.x, LA.y, LA.z, giro));
			palco.fazerNoServidor(p -> {
				p.getAbilities().flying = true;
				p.onUpdateAbilities();
				p.connection.teleport(LA.x, LA.y - 0.37, LA.z - LONGE - quem.size(), 0, 0);
				p.setDeltaMovement(Vec3.ZERO);
			});
			palco.esperar(50);
			palco.foto("lado_" + List.of("frente", "perfil", "costas").get(vez));
			if (vez == 0)
				for (GaloEntity g : todos)
					palco.log(String.format(Locale.ROOT, "%s: desenho de %.2f blocos, corpo de %.2f x %.2f", g.especie(), g.alturaDoDesenho(), g.getBbWidth(), g.getBbHeight()));
			palco.fazerNoServidor(p -> {
				todos.forEach(GaloEntity::discard);
				// some sem a nuvem de quem morre, que ficava na foto seguinte
				p.level().getEntitiesOfClass(Entity.class, p.getBoundingBox().inflate(32), x -> x.getTags().contains("regua")).forEach(Entity::discard);
			});
			palco.esperar(5);
		}
		palco.conferirIgual(medida("renacoco"), medida("pirococo"), "o Pirococó tem a altura do Renacocó");
		palco.fazerNoCliente(mc -> {
			mc.options.hideGui = false;
			mc.options.fov().set(70);
		});
		palco.contexto.getInput().resizeWindow(854, 480);
	}

	private static float medida(String id) {
		return br.galetocraft.registro.ModEntidades.alturaDoDesenho(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(br.galetocraft.GaletocraftMod.id(id)));
	}
}

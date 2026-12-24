package br.galetocraft.teste.cena;

import br.galetocraft.entidade.GaloEntity;
import br.galetocraft.entidade.Papel;
import br.galetocraft.mestre.MestreEntity;
import br.galetocraft.registro.ModEntidades;
import br.galetocraft.vila.Oficio;
import br.galetocraft.vila.PovoEntity;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** O que as cenas de fotografia têm em comum: montar o cenário, pôr gente e galeto parados e apontar a câmera. */
final class Vitrines {
	static final int CHAO = -60;

	private Vitrines() {}

	/** Um cenário: a hora do dia e quem o pinta. */
	record Cenario(String hora, Consumer<Pincel> monta) {}

	/** Limpa o canto das fotos e pinta o cenário; {@code null} só devolve o gramado. */
	static void montar(Palco palco, Cenario c) {
		palco.semNinguem();
		palco.fazerNoServidor(j -> {
			final Pincel p = new Pincel((ServerLevel) j.level());
			p.caixa(-18, 0, -5, 18, 13, 24, "air");
			p.caixa(-18, -2, -5, 18, -2, 24, "dirt");
			p.caixa(-18, -1, -5, 18, -1, 24, "grass_block");
			if (c != null)
				c.monta().accept(p);
		});
		if (c != null)
			palco.comando("time set " + c.hora());
		palco.esperar(10);
	}

	static MestreEntity mestre(ServerLevel mundo, String slug, Vec3 onde, float giro) {
		final MestreEntity m = ModEntidades.MESTRE.create(mundo, EntitySpawnReason.COMMAND);
		m.definir(slug, 0);
		return parado(mundo, m, onde, giro);
	}

	static PovoEntity gente(ServerLevel mundo, Oficio oficio, int corpo, Vec3 onde, float giro) {
		final PovoEntity p = PovoEntity.TIPO.create(mundo, EntitySpawnReason.COMMAND);
		p.definir(oficio, corpo, Component.empty());
		return parado(mundo, p, onde, giro);
	}

	static GaloEntity galeto(ServerLevel mundo, String especie, Vec3 onde, float giro, double tamanho) {
		final GaloEntity g = GaloEntity.porCopia(mundo, especie, Palco.galeto(especie + ":20", mundo.getRandom()).individuo(), Papel.MORADOR, onde, giro);
		g.setNoAi(true);
		g.setCustomNameVisible(false);
		g.getAttribute(Attributes.SCALE).setBaseValue(tamanho);
		return g;
	}

	/** O comando que deixa um item parado no ar, de pé: {@code componentes} vai entre chaves, ou vazio. */
	static String mostra(String item, String componentes, double x, double y, double z, double tam, double giro) {
		final double g = Math.toRadians(giro) / 2;
		return String.format(Locale.ROOT, "summon minecraft:item_display %.2f %.2f %.2f {item:{id:\"%s\",count:1%s},billboard:\"fixed\",transformation:{left_rotation:[0f,%.3ff,0f,%.3ff],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[%.2ff,%.2ff,%.2ff]}}",
				x, CHAO + y, z, item, componentes.isEmpty() ? "" : ",components:{" + componentes + "}", Math.sin(g), Math.cos(g), tam, tam, tam);
	}

	private static <T extends Mob> T parado(ServerLevel mundo, T quem, Vec3 onde, float giro) {
		quem.setNoAi(true);
		quem.snapTo(onde.x, onde.y, onde.z, giro, 0);
		quem.setYHeadRot(giro);
		quem.setYBodyRot(giro);
		quem.setCustomNameVisible(false);
		mundo.addFreshEntity(quem);
		return quem;
	}

	/** Câmera a {@code longe} blocos do alvo: ângulo 0 = ao norte dele, 90 = a oeste. */
	static void olhar(Palco palco, Vec3 alvo, double longe, double angulo, double acima) {
		final double a = Math.toRadians(angulo);
		final Vec3 olho = alvo.add(-Math.sin(a) * longe, acima, -Math.cos(a) * longe);
		final Vec3 d = alvo.subtract(olho);
		palco.comando(String.format(Locale.ROOT, "tp @p %.3f %.3f %.3f %.2f %.2f", olho.x, olho.y - 1.62, olho.z, Math.toDegrees(Math.atan2(-d.x, d.z)),
				-Math.toDegrees(Math.atan2(d.y, d.horizontalDistance()))));
		palco.esperar(10);
	}
}

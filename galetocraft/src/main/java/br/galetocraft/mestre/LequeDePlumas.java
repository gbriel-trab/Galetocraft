package br.galetocraft.mestre;

import br.galetocraft.efeito.Miudos;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;

/**
 * O leque de nove plumas que coroa o estandarte verde do jogador na arena da Rinha (ideia 19): cor de palha para o Mestre que
 * falta, pintada e com o símbolo dele para quem já foi vencido. É uma peça de exibição só (o desenho de cada pluma é
 * escolhido por marca em {@code items/plumas.json}, gerado por ferramentas/gerar_plumas.py) e vai embora com a arena.
 */
public final class LequeDePlumas {
	private static final String MARCA = "galetocraft_plumas", TAMANHO = MARCA + "_tam_";
	/** No desenho (80 px de lado), da ponta das plumas ao nó, do nó ao meio e do nó ao símbolo (as medidas do gerador). */
	private static final double LADO = 80 / 40.5, AO_MEIO = 22 / 40.5, AO_SIMBOLO = 0.76, PASSO = Math.toRadians(19);
	/** O leque se deita um pouco para trás: pega a luz de cima, e as cores saem claras de qualquer lado. */
	private static final double DEITA = 22;
	/** Cor da tinta que salta quando a pluma pinta, na ordem de {@link Plumas#MESTRES}. */
	private static final int[] TINTAS = { 0xDB4A2C, 0x3F86D8, 0x52A63F, 0xAC7840, 0xC3E6E7, 0xF2C62E, 0xA3D2F2, 0x5C3D92, 0xF4ECDC };

	private LequeDePlumas() {}

	/**
	 * Arma o leque do jogador com o nó em {@code no}, de frente para quem olha na direção {@code olhar}, com plumas de
	 * {@code tam} blocos. As {@code marcas} são as da arena, que desmonta tudo o que as tem.
	 */
	public static void montar(ServerLevel mundo, Vec3 no, Vec3 olhar, double tam, ServerPlayer jogador, String... marcas) {
		final double giro = Math.toDegrees(Math.atan2(-olhar.x, olhar.z)), lado = LADO * tam;
		final Vec3 meio = no.add(pontoNoLeque(olhar, 0, AO_MEIO * tam));
		comando(mundo, String.format(Locale.ROOT,
				"summon minecraft:item_display %.3f %.3f %.3f {%s,item_display:\"none\",Rotation:[%.2ff,%.1ff],Tags:[\"%s\",\"%s\",\"%s\",%s],"
						+ "brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],"
						+ "translation:[0f,0f,0f],scale:[%.3ff,%.3ff,%.3ff]}}",
				meio.x, meio.y, meio.z, item(Plumas.de(jogador)), giro, DEITA, MARCA, dele(jogador), TAMANHO + Math.round(tam * 100),
				List.of(marcas).stream().map(m -> '"' + m + '"').collect(Collectors.joining(",")), lado, lado, lado * 0.4));
	}

	/** Se o estandarte do jogador está de pé ali perto, a pluma ganha cor na hora, com um estalo de tinta. */
	static void pintar(ServerPlayer jogador, String slug) {
		final ServerLevel mundo = (ServerLevel) jogador.level();
		for (Display.ItemDisplay leque : mundo.getEntitiesOfClass(Display.ItemDisplay.class, jogador.getBoundingBox().inflate(24),
				e -> e.getTags().contains(dele(jogador)))) {
			comando(mundo, "data merge entity " + leque.getStringUUID() + " {" + item(Plumas.de(jogador)) + "}");
			final int i = Plumas.MESTRES.indexOf(slug);
			if (i < 0)
				continue;
			final double tam = leque.getTags().stream().filter(t -> t.startsWith(TAMANHO)).mapToInt(t -> Integer.parseInt(t.substring(TAMANHO.length())))
					.findFirst().orElse(150) / 100.0;
			final double giro = Math.toRadians(leque.getYRot());
			final Vec3 olhar = new Vec3(-Math.sin(giro), 0, Math.cos(giro));
			final Vec3 p = leque.position().subtract(pontoNoLeque(olhar, 0, AO_MEIO * tam)).add(pontoNoLeque(olhar, (i - Plumas.MESTRES.size() / 2) * PASSO, AO_SIMBOLO * tam))
					.subtract(olhar.scale(0.15));
			mundo.sendParticles(new DustParticleOptions(TINTAS[i], 1.4f), p.x, p.y, p.z, 26, 0.22, 0.22, 0.22, 0);
			mundo.sendParticles(Miudos.ESTRELINHA, p.x, p.y, p.z, 10, 0.1, 0.1, 0.1, 0.06);
		}
	}

	/** Do nó ao ponto que fica a {@code longe} blocos dele, {@code angulo} para a direita de quem olha. */
	private static Vec3 pontoNoLeque(Vec3 olhar, double angulo, double longe) {
		final double alto = Math.cos(angulo) * longe, deita = Math.toRadians(DEITA);
		return new Vec3(-olhar.z, 0, olhar.x).scale(Math.sin(angulo) * longe).add(olhar.scale(alto * Math.sin(deita))).add(0, alto * Math.cos(deita), 0);
	}

	private static String dele(ServerPlayer jogador) {
		return MARCA + "_" + jogador.getStringUUID();
	}

	/** A Pena com o desenho do leque: uma marca por pluma, na ordem do estandarte. */
	private static String item(List<String> vencidos) {
		return "item:{id:\"minecraft:feather\",count:1,components:{\"minecraft:item_model\":\"galetocraft:plumas\",\"minecraft:custom_model_data\":{flags:["
				+ Plumas.MESTRES.stream().map(m -> vencidos.contains(m) ? "1b" : "0b").collect(Collectors.joining(",")) + "]}}}";
	}

	private static void comando(ServerLevel mundo, String c) {
		mundo.getServer().getCommands().performPrefixedCommand(mundo.getServer().createCommandSourceStack().withLevel(mundo).withSuppressedOutput(), c);
	}
}

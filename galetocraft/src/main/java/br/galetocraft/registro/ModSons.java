package br.galetocraft.registro;

import br.galetocraft.GaletocraftMod;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/**
 * Sons do mod. Nenhum é gravado: cada um aponta para um som do próprio Minecraft em sounds.json. Existem com nome próprio
 * para o jogador poder baixar ou calar cada grupo (client/Opcoes): "voz.*", "canto_raro.*" e "banda.*".
 */
public final class ModSons {
	/** Cacarejo de um galeto: tocar no tom da espécie ({@link br.galetocraft.entidade.Vozes#tom}). */
	public static final SoundEvent VOZ = registrar("voz.canto");
	/** Apanhou. */
	public static final SoundEvent VOZ_DOR = registrar("voz.dor");
	/** Caiu. */
	public static final SoundEvent VOZ_QUEDA = registrar("voz.queda");

	/** O berrante do Mestre que acabou de chegar (chifre de cabra). */
	public static final SoundEvent BERRANTE = registrar("berrante");

	/** A bandinha da Torcida (quem toca: client/banda/Bandinha). O triângulo abafado é a batida seca, com a mão nele. */
	public static final SoundEvent ZABUMBA = registrar("banda.zabumba"), CAIXA = registrar("banda.caixa"), TRIANGULO = registrar("banda.triangulo"),
			TRIANGULO_ABAFADO = registrar("banda.triangulo.abafado"), PIFANO = registrar("banda.pifano");

	private ModSons() {}

	/** Registra um som; o nome tem de estar em assets/galetocraft/sounds.json. */
	public static SoundEvent registrar(String nome) {
		final Identifier id = GaletocraftMod.id(nome);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	public static void registrar() {}
}
